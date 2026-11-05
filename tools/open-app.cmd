@echo off
rem ===========================================================================
rem  Open the app in the browser at the right address.
rem
rem  Why: double-clicking index.html opens it as file://, where the browser
rem  blocks every fetch() call to the API. That looks exactly like "service
rem  down" and wastes a debugging round. Always go through http://.
rem
rem  Behaviour: if the server is not up, start Tomcat, wait for it, then open.
rem  ASCII only on purpose (cmd.exe renders UTF-8 comments as garbage).
rem ===========================================================================
setlocal

set URL=http://127.0.0.1:8080/grade-keeper/
set TOMCAT=D:\APP\tomcat9

curl -s -o nul --noproxy "*" -m 2 "%URL%"
if not errorlevel 1 goto open

echo [INFO] Tomcat is not running, starting it...

rem Start Tomcat in its own minimized window. Do NOT use "start /b": that keeps
rem the process inside this console, so closing it takes Tomcat down as well.
rem Never launch Tomcat from a build/agent shell either -- that shell's process
rem tree gets killed when the command returns, and the server dies silently.
if not defined JAVA_HOME set JAVA_HOME=D:\JDK17
start "Tomcat" /min "%TOMCAT%\bin\startup.bat"

for /l %%i in (1,1,25) do (
    timeout /t 1 >nul
    curl -s -o nul --noproxy "*" -m 2 "%URL%"
    if not errorlevel 1 goto open
)

echo [ERROR] Tomcat did not come up within 25 seconds.
echo Check the log: %TOMCAT%\logs\catalina.log
pause
exit /b 1

:open
echo Opening %URL%
start "" "%URL%"
endlocal
