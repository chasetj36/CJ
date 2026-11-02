@echo off
rem ===========================================================================
rem  Sync static files (html / css / js) from source to the deployed webapp.
rem  Use it after editing a page: no repackage, no Tomcat restart, session kept.
rem  Java changes still need:  mvn -o package -DskipTests  then copy the war.
rem  ASCII only on purpose (cmd.exe renders UTF-8 comments as garbage).
rem ===========================================================================
setlocal

set SRC=D:\XueXi\javaweb\CJ\src\main\webapp
set DST=D:\APP\tomcat9\webapps\grade-keeper

if not exist "%DST%" (
  echo [ERROR] deployed app not found: %DST%
  echo Start Tomcat once so the war is exploded, then retry.
  exit /b 1
)

robocopy "%SRC%\assets" "%DST%\assets" /E /NFL /NDL /NJH /NJS /NP >nul
robocopy "%SRC%" "%DST%" *.html /LEV:1 /NFL /NDL /NJH /NJS /NP >nul

if errorlevel 8 (
  echo [ERROR] robocopy failed, check source and target paths.
  exit /b 1
)

echo Static files synced to %DST%
echo Reload the page in the browser; assets are served with no-cache.
endlocal
