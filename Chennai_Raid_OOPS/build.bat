@echo off
setlocal
if exist out rmdir /s /q out
mkdir out
for /r src %%f in (*.java) do @echo %%f>>sources.txt
javac --release 17 -d out @sources.txt
if %ERRORLEVEL% EQU 0 java -cp out com.ridehailing.app.ChennaiRideApp
del sources.txt
