@echo off
setlocal
where mvn >nul 2>nul
if %ERRORLEVEL% equ 0 (
    mvn %*
    exit /b %ERRORLEVEL%
)
echo Error: Maven (mvn) is not on PATH. Install Apache Maven 3.9+ and Java 21, or run mvn wrapper:wrapper.
exit /b 1
