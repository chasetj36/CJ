@echo off
rem ===========================================================================
rem Fix for garbled Chinese on Tomcat 9 + JDK 17
rem
rem HOW TO USE
rem   Copy this file into Tomcat's bin\ directory, next to catalina.bat,
rem   keeping the name setenv.bat. catalina.bat loads it automatically on
rem   startup. No other script needs to be edited.
rem
rem SYMPTOM
rem   Chinese text renders as mojibake. DevTools shows the response header
rem   Content-Type: text/html;charset=UTF-8, yet the bytes are wrong.
rem
rem CAUSE
rem   Tomcat's DefaultServlet reads static resources using the JVM property
rem   file.encoding. On Chinese Windows with JDK 17 that defaults to GBK, so
rem   UTF-8 encoded HTML is decoded as GBK into garbage characters, then
rem   written back as UTF-8. One read and one write using two different
rem   charsets corrupts the text twice. JDK 18+ defaults to UTF-8 and does
rem   not have this problem.
rem
rem KEEP THIS FILE PURE ASCII
rem   cmd.exe parses .bat files using the system code page. Non-ASCII
rem   characters in comments can break parsing on some machines.
rem ===========================================================================

set "CATALINA_OPTS=%CATALINA_OPTS% -Dfile.encoding=UTF-8 -Dsun.jnu.encoding=UTF-8"
