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

rem password via environment variable: passing -p on the command line makes
rem the client print a warning on every call, which hides real errors.
set MYSQL_PWD=123456

if not exist %MYSQL% (
  echo [ERROR] mysql client not found: %MYSQL%
  exit /b 1
)

echo [1/3] applying schema.sql ...
%MYSQL% -u root --default-character-set=utf8mb4 < "%ROOT%\db\schema.sql"
if errorlevel 1 goto fail

echo [2/3] applying seed.sql ...
%MYSQL% -u root --default-character-set=utf8mb4 < "%ROOT%\db\seed.sql"
if errorlevel 1 goto fail

echo [3/3] applying student extension baseline ...
%MYSQL% -u root --default-character-set=utf8mb4 --execute="source D:/XueXi/javaweb/CJ/db/migrations/003_student_extensions.sql"
if errorlevel 1 goto fail

%MYSQL% -u root -N -e "SELECT CONCAT('accounts=', COUNT(*)) FROM grade_keeper.account;"
echo Done. Initial password is 123456 for every account.
exit /b 0

:fail
echo [ERROR] reset failed, see the mysql output above.
exit /b 1
