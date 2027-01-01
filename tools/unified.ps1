param([ValidateSet('start','windows','stop','restore','init','capture')]$Action='start',[switch]$NoOpen,[switch]$QA)
$ErrorActionPreference='Stop'
$env:PSModulePath="$PSHOME\Modules;$env:PSModulePath"
Set-Location (Split-Path $PSScriptRoot)
$root=$pwd.Path
$homeDir=$HOME
if($QA){$homeDir=$env:CJ_QA_HOME}
$cfg=Get-Content "$homeDir/.gradekeeper/cj.json" -Encoding utf8 -Raw|ConvertFrom-Json
$dir=$cfg.local
$tom=$cfg.tomcat
$base=$tom
$port=8080
$j=@('-Dfile.encoding=UTF-8')
if($QA){$base=$homeDir;$port=18498;$j+=@("-Duser.home=$base",'-Ddemo.qa=true')}
$url="http://127.0.0.1:$port/grade-keeper/index.html"
$xml="$base/conf/Catalina/localhost/grade-keeper.xml"
$hold="$base/conf/grade-keeper.off"
$stamp=Get-Date -Format yyyyMMdd-HHmmssfff
$backup="$dir/before-$stamp.json"
$file="$dir/base.json"
function DataTask($mode,$source){
 & java @j -cp 'target/grade-keeper/WEB-INF/classes;target/grade-keeper/WEB-INF/lib/*' tools/DemoData.java $mode $cfg.uuid $source $backup
 if($LASTEXITCODE){throw "数据库操作失败。保留备份 $backup，检查身份和结构后再试。"}
}
function WebStatus{
 try{return [int](Invoke-WebRequest $url -UseBasicParsing -TimeoutSec 3).StatusCode}
 catch{if($_.Exception.Response){return [int]$_.Exception.Response.StatusCode};return 0}
}
function WaitWeb($code){
 for($n=0;$n -lt 60;$n++){if((WebStatus) -eq $code){return};Start-Sleep 1}
 throw "等待 HTTP $code 超时，请检查 Tomcat 日志。"
}
function Owner{
 $pidWeb=Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue|Select-Object -First 1 -ExpandProperty OwningProcess
 if(!$pidWeb){return}
 $proc=Get-CimInstance Win32_Process -Filter "ProcessId=$pidWeb"
 $cmd=$proc.CommandLine.Replace('\','/').Replace('"','')
 if(!$cmd.Contains('org.apache.catalina.startup.Bootstrap') -or !$cmd.Contains("-Dcatalina.base=$($base.Replace('\','/')) ")){throw '端口被其他进程占用或无法确认 Tomcat 归属。'}
 return "$pidWeb-$($proc.CreationDate.Ticks)"
}
function UnloadApp{
 if(Test-Path $hold){throw '已有挂起的 Context，请先检查。'}
 Move-Item -LiteralPath $xml -Destination $hold
 try{
  WaitWeb 404
  $sessions="$base/work/Catalina/localhost/grade-keeper/SESSIONS.ser"
  if(Test-Path $sessions){Move-Item -LiteralPath $sessions -Destination "$dir/expired-$stamp.ser"}
 }catch{Move-Item -LiteralPath $hold -Destination $xml;throw}
}
function ResumeApp{
 if((Test-Path $hold) -and !(Test-Path $xml)){Move-Item -LiteralPath $hold -Destination $xml}
 WaitWeb 200
}
if(!(Test-Path "$tom/bin/bootstrap.jar")){throw '检查 Tomcat 路径'}
New-Item -ItemType Directory -Force $dir|Out-Null
$lock=[IO.File]::Open("$dir/lock",'OpenOrCreate','ReadWrite','None')
try{
 $desc=if(Test-Path $xml){$xml}else{$hold}
 $app=([xml](Get-Content $desc -Raw -Encoding utf8)).Context.docBase
 if([IO.Path]::GetFullPath($app) -ne [IO.Path]::GetFullPath("$root/target/grade-keeper")){throw 'Context 未指向本项目'}
 $owner=Owner
 if($Action -eq 'stop'){
  if($owner -and (Test-Path "$dir/owned") -and $owner -eq (Get-Content "$dir/owned") -and (Test-Path $xml)){
   UnloadApp
   Write-Host '绩枢应用已下线，01 可重新挂载。'
  }else{Write-Host '非本脚本启动或已停止，未执行下线。'}
  Write-Host '共享 Tomcat 和 MySQL 服务保留。';return
 }
 if($Action -eq 'restore'){
  Write-Host "即将替换本机 grade_keeper 的所有业务数据，演示更新将被覆盖。端口 $(if($QA){33503}else{3306})"
  if((Read-Host '输入 YES 确认') -cne 'YES'){Write-Host '已取消';return}
  if((Get-FileHash $file).Hash -ne (Get-Content "$file.sha256")){throw '基准损坏，已拦截'}
 }
 if(!$QA -and (Get-Service $cfg.service).Status -eq 'Stopped'){Start-Service $cfg.service;Start-Sleep 3}
 DataTask check $file
 if($Action -eq 'init'){
  if($owner){throw '首次初始化前请保持应用下线'}
  DataTask init 'db/demo.json'
 }
 if($Action -in 'init','capture'){
  DataTask capture $file
  Copy-Item $file "$dir/reserve.json" -ErrorAction Stop
  (Get-FileHash $file).Hash|Set-Content "$file.sha256" -Encoding ascii
  return
 }
 if(!$owner){
  if($QA){throw 'QA offline'}
  $argsWeb="-Dfile.encoding=UTF-8 -Dcatalina.home=`"$tom`" -Dcatalina.base=`"$base`" -Djava.io.tmpdir=`"$base/temp`" -cp `"$tom/bin/bootstrap.jar;$tom/bin/tomcat-juli.jar`" org.apache.catalina.startup.Bootstrap start"
  $proc=Start-Process java.exe -ArgumentList $argsWeb -PassThru -WindowStyle Hidden -RedirectStandardError "$dir/web-$stamp.log" -RedirectStandardOutput "$dir/out-$stamp.log"
  for($n=0;$n -lt 35 -and !$owner;$n++){Start-Sleep 1;$owner=Owner}
  if(!$owner -or !$owner.StartsWith("$($proc.Id)-")){throw '未能启动指定 Tomcat'}
  $owner|Set-Content "$dir/owned"
 }
 ResumeApp
 if($Action -eq 'restore'){
  UnloadApp
  try{DataTask restore $file;Write-Host "恢复校验通过。回退文件 $backup"}
  finally{ResumeApp}
 }
 Write-Host "绩枢已就绪 $url"
 if($Action -eq 'windows'){
  $edge=@("${env:ProgramFiles(x86)}/Microsoft/Edge/Application/msedge.exe","$env:ProgramFiles/Microsoft/Edge/Application/msedge.exe")|Where-Object {Test-Path $_}|Select-Object -First 1
  if(!$edge){throw '未找到 Edge'}
  foreach($role in 'Student','Teacher','Registrar'){
   Start-Process $edge -ArgumentList "--user-data-dir=`"$dir/profiles/$role`" --no-first-run --no-default-browser-check --new-window $url"
  }
 }elseif(!$NoOpen -and $Action -eq 'start'){Start-Process $url}
}finally{$lock.Dispose()}
