$ErrorActionPreference = "Stop"

$RootDir = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location -Path $RootDir

$setupEnv = Join-Path $RootDir "setup_env.ps1"
if (Test-Path $setupEnv) {
    & $setupEnv
}

Write-Host "==> Directorio de trabajo: $PWD"
Write-Host "==> Verificando dependencias y compilando el proyecto..."
# Ejecuta assembleDebug para verificar que el código compila
.\gradlew.bat :composeApp:assembleDebug

if ($LASTEXITCODE -ne 0) {
    Write-Host "==> Error en la verificación base. Por favor, corrige esto antes de comenzar trabajo nuevo."
    exit $LASTEXITCODE
}

Write-Host "==> Verificación base completada con éxito."
Write-Host "==> Comandos útiles:"
Write-Host "    Pipeline de sanidad (Linter+Build+Tests): .\check_sanity.ps1"
Write-Host "    Para ejecutar en Windows:                .\gradlew.bat :composeApp:run"
Write-Host "    Para empaquetar MSI:                     .\gradlew.bat :composeApp:packageMsi"
