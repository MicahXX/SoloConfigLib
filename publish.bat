@echo off
rem publish                        test run, builds everything and uploads nothing
rem publish upload                 uploads to CurseForge and Modrinth
rem publish upload modrinth        only one site
rem publish upload modrinth 26.3   only one version, "both" instead of a site works too
rem
rem The tokens go into .gradle\gradle.properties in your user folder:
rem curseforge_token=...
rem modrinth_token=...
setlocal EnableExtensions EnableDelayedExpansion
cd /d "%~dp0"

set "task=publishMods"
if /i "%~2"=="curseforge" set "task=publishCurseforge"
if /i "%~2"=="modrinth" set "task=publishModrinth"
if not "%~1"=="" if /i not "%~1"=="upload" goto usage
if not "%~2"=="" if /i not "%~2"=="both" if "%task%"=="publishMods" goto usage

set "tasks=%task%"
if not "%~3"=="" (
    if not exist "versions\%~3-fabric" (echo There is no version %~3 & exit /b 1)
    set "tasks=:%~3-neoforge:%task% :%~3-fabric:%task%"
)

rem everything has to build before the first upload
call .\gradlew.bat --console=plain -q %tasks% || exit /b 1

if "%~1"=="" (
    echo.
    echo Everything built, nothing was uploaded. Run "publish upload" to upload it.
    exit /b 0
)

set "props=%USERPROFILE%\.gradle\gradle.properties"
if not "%task%"=="publishModrinth" findstr /r /b /c:"curseforge_token=." "%props%" >nul 2>&1 || (echo curseforge_token is missing in %props% & exit /b 1)
if not "%task%"=="publishCurseforge" findstr /r /b /c:"modrinth_token=." "%props%" >nul 2>&1 || (echo modrinth_token is missing in %props% & exit /b 1)
if not "%task%"=="publishCurseforge" findstr /r /c:"mod.modrinth_id = \"........\"" stonecutter.properties.toml >nul || (echo mod.modrinth_id is missing in stonecutter.properties.toml & exit /b 1)
set "what=SCL"
if not "%~3"=="" set "what=SCL %~3"

echo.
type CHANGELOG.md
echo.
set "answer="
set /p "answer=Upload %what%? Only the newest Fabric file gets this changelog. Type yes: "
if /i not "!answer!"=="yes" (echo Nothing was uploaded. & exit /b 1)

call .\gradlew.bat --console=plain -q %tasks% -Pupload || (echo The upload stopped. All files listed as Uploaded are already online, add the missing ones by hand. & exit /b 1)
echo.
echo Done, everything is uploaded.
exit /b 0

:usage
echo Use: publish, publish upload, publish upload modrinth or publish upload modrinth 26.3
exit /b 1
