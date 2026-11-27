@echo off
REM Launches the Swing desktop app. Use "run.bat --demo" for console tests, "run.bat --server" for the report server.
if not exist out call build.bat
java -ea -cp out rlsms.Main %*
