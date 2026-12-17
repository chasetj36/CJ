@echo off
rem ===========================================================================
rem  Rebuild the demo database: schema.sql (drop and create) + seed.sql.
rem  Use it before a demo when the data has been edited through the UI and
rem  should go back to the state that matches the prototype screenshots.
rem  WARNING: everything in grade_keeper is destroyed and recreated.
rem  ASCII only on purpose (cmd.exe renders UTF-8 comments as garbage).
rem ===========================================================================
setlocal

set MYSQL="D:\APP\mysql\MySQL Server 8.4\bin\mysql.exe"
set ROOT=D:\XueXi\javaweb\CJ

rem Prompt via the MySQL client. Never store a password in this file.

if not exist %MYSQL% (
  echo [ERROR] mysql client not found: %MYSQL%
  exit /b 1
)

echo [1/3] applying schema.sql ...
%MYSQL% -u root -p --default-character-set=utf8mb4 < "%ROOT%\db\schema.sql"
if errorlevel 1 goto fail

echo [2/3] applying seed.sql ...
%MYSQL% -u root -p --default-character-set=utf8mb4 < "%ROOT%\db\seed.sql"
if errorlevel 1 goto fail

echo [3/3] checking account count ...
%MYSQL% -u root -p -N -e "SELECT CONCAT('accounts=', COUNT(*)) FROM grade_keeper.account;"
if errorlevel 1 goto fail
echo Done. See db/seed.sql for demo login instructions.
exit /b 0

:fail
echo [ERROR] reset failed, see the mysql output above.
exit /b 1
