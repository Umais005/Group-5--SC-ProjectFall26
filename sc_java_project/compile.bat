@echo off
if not exist bin mkdir bin
javac -d bin -cp "lib\mysql-connector-j-9.0.0.jar;." src\*.java
if errorlevel 1 (
    echo Compilation failed. Check the errors above.
) else (
    echo Compilation successful.
)
pause
