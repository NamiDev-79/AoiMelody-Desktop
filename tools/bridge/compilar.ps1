# Compila el puente nativo y lo deja en los recursos de la app. Requiere el SDK de Windows 10/11 (solo para compilar).
$fw = "$env:WINDIR\Microsoft.NET\Framework64\v4.0.30319"
$winmd = Get-ChildItem "${env:ProgramFiles(x86)}\Windows Kits\10\UnionMetadata\10.*\Windows.winmd" | Sort-Object FullName | Select-Object -Last 1
$facades = Get-ChildItem "${env:ProgramFiles(x86)}\Reference Assemblies\Microsoft\Framework\.NETFramework\v4.*\Facades" -ErrorAction SilentlyContinue | Sort-Object FullName | Select-Object -Last 1
$rt = if ($facades) { "$($facades.FullName)\System.Runtime.dll" } else { (Get-ChildItem "$env:WINDIR\Microsoft.NET\assembly\GAC_MSIL\System.Runtime\*\System.Runtime.dll")[0].FullName }
$interop = if ($facades) { "$($facades.FullName)\System.Runtime.InteropServices.WindowsRuntime.dll" } else { (Get-ChildItem "$env:WINDIR\Microsoft.NET\assembly\GAC_MSIL\System.Runtime.InteropServices.WindowsRuntime\*\*.dll")[0].FullName }
$root = Resolve-Path "$PSScriptRoot\..\.."
$out = "$root\composeApp\src\desktopMain\resources\native\aoi_bridge.exe"
& "$fw\csc.exe" /nologo /optimize+ /platform:x64 /target:winexe "/out:$out" "/win32icon:$root\composeApp\icons\aoimelody.ico" "/r:$($winmd.FullName)" "/r:$fw\System.Runtime.WindowsRuntime.dll" "/r:$rt" "/r:$interop" "$PSScriptRoot\AoiBridge.cs"
if ($LASTEXITCODE -eq 0) { Get-Item $out | Select-Object Name, Length }
