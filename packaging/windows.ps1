<#
  Constrói o Cronómetro de Cubos para Windows com o jpackage (JDK 25 ou mais recente).

  Tipos:
    app-image  pasta com o .exe, pronta a usar, e um .zip "portátil" (não precisa de mais nada)
    exe        instalador .exe (precisa do WiX Toolset 3, 4 ou 5)
    msi        instalador .msi (precisa do WiX Toolset)

  Exemplos:
    powershell -File packaging\windows.ps1                       (versão portátil)
    powershell -File packaging\windows.ps1 -Type exe
    powershell -File packaging\windows.ps1 -Jdk "C:\Program Files\Zulu\zulu-25"

  O resultado fica em target\instaladores.
#>
param(
    [ValidateSet('app-image', 'exe', 'msi')] [string] $Type = 'app-image',
    [string] $Jdk = $env:JAVA_HOME,
    [switch] $SkipBuild
)
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

$version = ([xml](Get-Content "$root\pom.xml" -Raw)).project.version
$name = 'Cronómetro de Cubos'
$jar = "cronometro-cubos-$version.jar"
$bin = Join-Path $Jdk 'bin'
if (-not (Test-Path "$bin\jpackage.exe")) { throw "Não encontrei o jpackage em $bin (indique o JDK com -Jdk)." }

if (-not $SkipBuild) {
    & mvn -q -B package -DskipTests
    if ($LASTEXITCODE -ne 0) { throw 'O mvn package falhou.' }
}
Copy-Item "target\$jar" 'target\jpackage-input\' -Force

# Java reduzido ao que a app usa (o utilizador não precisa de ter Java instalado).
$runtime = 'target\runtime'
if (Test-Path $runtime) { Remove-Item $runtime -Recurse -Force }
& "$bin\jlink.exe" --add-modules 'java.base,java.desktop,java.prefs,java.logging,jdk.jfr,jdk.unsupported,jdk.localedata' `
    --include-locales 'pt,en' --strip-debug --no-header-files --no-man-pages --output $runtime
if ($LASTEXITCODE -ne 0) { throw 'O jlink falhou.' }

$dest = 'target\instaladores'
New-Item -ItemType Directory -Force $dest | Out-Null
$common = @(
    '--type', $Type,
    '--name', $name,
    '--app-version', $version,
    '--vendor', 'LPF',
    '--copyright', 'Copyright (c) 2026 LPF',
    '--description', 'Cronómetro de cubos para as modalidades oficiais da WCA',
    '--icon', 'packaging\icon.ico',
    '--input', 'target\jpackage-input',
    '--main-jar', $jar,
    '--main-class', 'pt.cubos.cronometro.Launcher',
    '--runtime-image', $runtime,
    '--java-options', '--enable-native-access=ALL-UNNAMED',
    '--dest', $dest
)
if ($Type -ne 'app-image') {
    $common += @(
        '--license-file', 'LICENSE',
        '--win-dir-chooser',
        '--win-menu', '--win-menu-group', 'Cubing LPF',
        '--win-shortcut', '--win-shortcut-prompt',
        '--win-per-user-install',
        # Mantém-se igual em todas as versões, para o instalador novo substituir o antigo.
        '--win-upgrade-uuid', '6f1c2a7e-3b4d-4c55-9a1e-2d7b8c9e0f13'
    )
}
$target = Join-Path $dest $name
if ($Type -eq 'app-image' -and (Test-Path $target)) { Remove-Item $target -Recurse -Force }
& "$bin\jpackage.exe" @common
if ($LASTEXITCODE -ne 0) { throw 'O jpackage falhou.' }

if ($Type -eq 'app-image') {
    $zip = Join-Path $dest "CronometroCubos-$version-windows-portatil.zip"
    if (Test-Path $zip) { Remove-Item $zip -Force }
    Compress-Archive -Path $target -DestinationPath $zip
    Write-Host "Versão portátil: $zip"
} else {
    Get-ChildItem $dest -Filter "*.$Type" | ForEach-Object { Write-Host "Instalador: $($_.FullName)" }
}
