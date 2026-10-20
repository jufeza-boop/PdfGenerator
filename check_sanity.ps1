# check_sanity.ps1 - Pipeline de verificacion de sanidad local
$ErrorActionPreference = "Stop"
$ScriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location -Path $ScriptDir

# 0. Cargar variables de entorno
$setupEnv = Join-Path $ScriptDir "setup_env.ps1"
if (Test-Path $setupEnv) {
    & $setupEnv
}

Write-Host "`n==========================================================" -ForegroundColor Magenta
Write-Host " [SANITY CHECK] Iniciando Pipeline de Verificacion Local" -ForegroundColor Magenta
Write-Host "==========================================================" -ForegroundColor Magenta

$StartTime = Get-Date

# 1. Analisis Estatico
Write-Host "`n---> [1/3] Analisis Estatico (Android Lint)" -ForegroundColor Yellow
$step1Start = Get-Date
& .\gradlew.bat :composeApp:lintDebug
if ($LASTEXITCODE -ne 0) {
    Write-Host "`n[ERROR] Fallo el Analisis Estatico con codigo: $LASTEXITCODE" -ForegroundColor Red
    exit 1
}
$dur1 = [math]::Round(((Get-Date) - $step1Start).TotalSeconds, 1)
Write-Host "[OK] Analisis Estatico completado en $dur1 s." -ForegroundColor Green

# 2. Compilacion de Verificacion
Write-Host "`n---> [2/3] Compilacion de Verificacion (Desktop y Android Debug)" -ForegroundColor Yellow
$step2Start = Get-Date
& .\gradlew.bat :composeApp:compileKotlinDesktop :composeApp:assembleDebug
if ($LASTEXITCODE -ne 0) {
    Write-Host "`n[ERROR] Fallo la Compilacion con codigo: $LASTEXITCODE" -ForegroundColor Red
    exit 1
}
$dur2 = [math]::Round(((Get-Date) - $step2Start).TotalSeconds, 1)
Write-Host "[OK] Compilacion de Verificacion completada en $dur2 s." -ForegroundColor Green

# 3. Suite de Pruebas Unitarias Locales
Write-Host "`n---> [3/3] Suite de Pruebas Unitarias Locales" -ForegroundColor Yellow
$step3Start = Get-Date
& .\gradlew.bat :composeApp:testDebugUnitTest
if ($LASTEXITCODE -ne 0) {
    Write-Host "`n[ERROR] Fallaron las Pruebas Unitarias con codigo: $LASTEXITCODE" -ForegroundColor Red
    exit 1
}
$dur3 = [math]::Round(((Get-Date) - $step3Start).TotalSeconds, 1)
Write-Host "[OK] Pruebas Unitarias completadas en $dur3 s." -ForegroundColor Green

# Resumen Final
$TotalTime = [math]::Round(((Get-Date) - $StartTime).TotalSeconds, 1)

Write-Host "`n==========================================================" -ForegroundColor Green
Write-Host " [SANITY CHECK PASSED] Todo el pipeline en VERDE!" -ForegroundColor Green
Write-Host " Resumen:" -ForegroundColor Green
Write-Host "   - 1. Linter (lintDebug):              PASO ($dur1 s)" -ForegroundColor Green
Write-Host "   - 2. Build (desktop + androidDebug):  PASO ($dur2 s)" -ForegroundColor Green
Write-Host "   - 3. Pruebas Unitarias:               PASO ($dur3 s)" -ForegroundColor Green
Write-Host " Tiempo total de ejecucion: $TotalTime s" -ForegroundColor Green
Write-Host "==========================================================`n" -ForegroundColor Green

exit 0
