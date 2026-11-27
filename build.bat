@echo off
REM Compiles the project into the "out" folder (needs JDK 17+ on PATH)
if not exist out mkdir out
dir /s /b src\*.java > sources.txt
javac -d out @sources.txt
if errorlevel 1 (echo BUILD FAILED & exit /b 1)
del sources.txt
echo BUILD OK
