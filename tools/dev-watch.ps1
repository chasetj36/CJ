# ===========================================================================
#  dev-watch.ps1 - auto sync html / css / js to the deployed webapp.
#
#  Why: editing a page used to require a full repackage and war deploy, which
#  restarts the Tomcat context and drops every login session. With this running
#  a saved page is live in about a second, session intact.
#
#  Usage: keep this in its own window while working on the UI
#      powershell -ExecutionPolicy Bypass -File tools\dev-watch.ps1
#  Stop with Ctrl+C.
#
#  Java changes are NOT covered: rebuild and copy the war as usual.
#  ASCII only on purpose.
# ===========================================================================

$global:src = Join-Path (Split-Path -Parent $PSScriptRoot) 'src\main\webapp'
$global:dst = Join-Path (Split-Path -Parent $PSScriptRoot) 'target\grade-keeper'

if (-not (Test-Path $global:dst)) {
    Write-Host "[ERROR] build output not found: $($global:dst)" -ForegroundColor Red
    Write-Host "Run:  mvn -o package -DskipTests"
    exit 1
}

function Sync-One([string]$path) {
    if ($path -notmatch '\.(html|css|js)$') { return }
    $rel = $path.Substring($global:src.Length).TrimStart('\')
    $target = Join-Path $global:dst $rel
    $dir = Split-Path $target -Parent
    if (-not (Test-Path $dir)) { New-Item -ItemType Directory -Path $dir -Force | Out-Null }
    try {
        Copy-Item -LiteralPath $path -Destination $target -Force
        Write-Host ("  synced " + $rel) -ForegroundColor DarkGray
    } catch {
        Write-Host ("  [warn] " + $rel + " : " + $_.Exception.Message) -ForegroundColor Yellow
    }
}

# initial full pass so the deployed copy matches the source before watching
Get-ChildItem -Path $global:src -Recurse -Include *.html, *.css, *.js -File |
    Where-Object { $_.FullName -notmatch '\\WEB-INF\\' } |
    ForEach-Object { Sync-One $_.FullName }

Write-Host "Watching $($global:src)" -ForegroundColor Cyan
Write-Host "Syncing to $($global:dst)   (Ctrl+C to stop)" -ForegroundColor Cyan

$action = {
    $path = $Event.SourceEventArgs.FullPath
    if ($path -notmatch '\.(html|css|js)$') { return }
    if ($path -match '\\WEB-INF\\') { return }
    $rel = $path.Substring($global:src.Length).TrimStart('\')
    $target = Join-Path $global:dst $rel
    $dir = Split-Path $target -Parent
    if (-not (Test-Path $dir)) { New-Item -ItemType Directory -Path $dir -Force | Out-Null }
    try {
        Copy-Item -LiteralPath $path -Destination $target -Force
        Write-Host ("  synced " + $rel) -ForegroundColor DarkGray
    } catch {
        Write-Host ("  [warn] " + $rel + " : " + $_.Exception.Message) -ForegroundColor Yellow
    }
}

$watcher = New-Object System.IO.FileSystemWatcher $global:src
$watcher.IncludeSubdirectories = $true
$watcher.NotifyFilter = [System.IO.NotifyFilters]'LastWrite, FileName, CreationTime'

Register-ObjectEvent $watcher Changed -Action $action | Out-Null
Register-ObjectEvent $watcher Created -Action $action | Out-Null

# Register-ObjectEvent only wires the handler; the watcher itself stays idle
# until EnableRaisingEvents is set. Forgetting this line looks like "it ran but
# nothing happens", which is exactly what happens.
$watcher.EnableRaisingEvents = $true

try {
    # Keep the runspace busy with a SHORT sleep on purpose: PowerShell only runs
    # queued event handlers between pipeline steps. A long Start-Sleep (say, one
    # hour) blocks that boundary and file events pile up unseen until it returns.
    while ($true) { Start-Sleep -Milliseconds 250 }
} finally {
    $watcher.EnableRaisingEvents = $false
    $watcher.Dispose()
    Get-EventSubscriber | Unregister-Event
    Write-Host "Watcher stopped."
}
