@echo off
rem Lanza AoiMelody desde el código fuente.
rem JAVA_TOOL_OPTIONS evita el error "Unable to establish loopback connection" del daemon de Gradle en este equipo.
if not exist C:\Temp\aoi mkdir C:\Temp\aoi
set JAVA_TOOL_OPTIONS=-Djdk.net.unixdomain.tmpdir=C:/Temp/aoi
cd /d "%~dp0"
call gradlew.bat :composeApp:run %*
