@echo off
set GRADLE_VERSION=8.2.1
if not exist "%USERPROFILE%\.gradle\manual-dists\gradle-%GRADLE_VERSION%\bin\gradle.bat" (
  powershell -NoProfile -Command "Invoke-WebRequest https://services.gradle.org/distributions/gradle-%GRADLE_VERSION%-bin.zip -OutFile $env:TEMP\gradle.zip; Expand-Archive -Force $env:TEMP\gradle.zip %USERPROFILE%\.gradle\manual-dists"
)
call "%USERPROFILE%\.gradle\manual-dists\gradle-%GRADLE_VERSION%\bin\gradle.bat" -p "%~dp0" %*
