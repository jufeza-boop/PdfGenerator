# setup_env.ps1 - Configuración de Variables de Entorno para Android y Desktop KMP
[CmdletBinding()]
param()

$ScriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path

Write-Host "==========================================================" -ForegroundColor Cyan
Write-Host " [Harness] Configurando Entorno de Desarrollo (DevOps)    " -ForegroundColor Cyan
Write-Host "==========================================================" -ForegroundColor Cyan

# 1. Resolver Android SDK
$SdkPath = $null
$localProperties = Join-Path $ScriptDir "local.properties"
if (Test-Path $localProperties) {
    $line = Get-Content $localProperties | Where-Object { $_ -match "^sdk\.dir\s*=\s*(.+)$" } | Select-Object -First 1
    if ($line -match "^sdk\.dir\s*=\s*(.+)$") {
        $rawPath = $matches[1].Trim().Replace("\\", "\").Replace("\:", ":")
        if (Test-Path $rawPath) {
            $SdkPath = $rawPath
        }
    }
}

if (-not $SdkPath) {
    $fallbackPaths = @(
        "$env:LOCALAPPDATA\Android\Sdk",
        "C:\Users\$env:USERNAME\AppData\Local\Android\Sdk",
        "C:\Android\Sdk"
    )
    foreach ($p in $fallbackPaths) {
        if (Test-Path $p) {
            $SdkPath = $p
            break
        }
    }
}

if ($SdkPath) {
    $env:ANDROID_HOME = $SdkPath
    $env:ANDROID_SDK_ROOT = $SdkPath
    Write-Host "[OK] ANDROID_HOME establecido en: $env:ANDROID_HOME" -ForegroundColor Green

    # Agregar subdirectorios críticos a PATH
    $subDirs = @(
        (Join-Path $SdkPath "platform-tools"),
        (Join-Path $SdkPath "emulator"),
        (Join-Path $SdkPath "cmdline-tools\latest\bin")
    )
    foreach ($dir in $subDirs) {
        if (Test-Path $dir) {
            if (-not ($env:PATH.Split(";") -contains $dir)) {
                $env:PATH = "$dir;" + $env:PATH
            }
        }
    }
} else {
    Write-Warning "[WARN] No se encontró la ruta del Android SDK."
}

# 2. Verificar JDK / JAVA_HOME
if (-not $env:JAVA_HOME) {
    $javaCmd = Get-Command java -ErrorAction SilentlyContinue
    if ($javaCmd) {
        Write-Host "[OK] Java disponible en PATH: $($javaCmd.Source)" -ForegroundColor Green
    } else {
        Write-Warning "[WARN] Ni JAVA_HOME ni 'java' en PATH fueron detectados."
    }
} else {
    Write-Host "[OK] JAVA_HOME: $env:JAVA_HOME" -ForegroundColor Green
}

# 3. Validar Gradle Wrapper
$gradlewBat = Join-Path $ScriptDir "gradlew.bat"
if (Test-Path $gradlewBat) {
    Write-Host "[OK] Gradle Wrapper encontrado en: $gradlewBat" -ForegroundColor Green
} else {
    Write-Error "[FAIL] No se encontró gradlew.bat en la raíz."
}

# 4. Validar herramientas de Android en PATH
$adbCmd = Get-Command adb -ErrorAction SilentlyContinue
if ($adbCmd) {
    Write-Host "[OK] ADB disponible en: $($adbCmd.Source)" -ForegroundColor Green
} else {
    Write-Warning "[WARN] ADB no localizado en PATH."
}

$emuCmd = Get-Command emulator -ErrorAction SilentlyContinue
if ($emuCmd) {
    Write-Host "[OK] Emulator disponible en: $($emuCmd.Source)" -ForegroundColor Green
} else {
    Write-Warning "[WARN] Emulator no localizado en PATH."
}

Write-Host "==========================================================" -ForegroundColor Cyan
Write-Host " [Harness] Entorno configurado correctamente             " -ForegroundColor Cyan
Write-Host "==========================================================" -ForegroundColor Cyan
