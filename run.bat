@echo off
rem Starts Himagar on Windows. Double-click this file, or type run.bat in a terminal.
rem It compiles every .java file together, then opens the app.
cd /d "%~dp0"
if exist out rmdir /s /q out
mkdir out
dir /s /b src\main\java\*.java > sources.txt
javac -encoding UTF-8 -d out @sources.txt
if errorlevel 1 (del sources.txt & pause & exit /b 1)
del sources.txt
xcopy /e /i /y /q src\main\resources out > nul
java -cp out com.himagar.ui.HimagarApp
