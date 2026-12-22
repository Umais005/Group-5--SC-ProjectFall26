@echo off
if not exist bin mkdir bin
javac -d bin -cp "lib\*" -sourcepath src src\*.java
if errorlevel 1 (
    echo Compilation failed. Check the errors above.
) else (
    echo Compilation successful.
)
pause
