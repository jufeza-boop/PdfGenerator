#!/usr/bin/env bash
# check_sanity.sh - Script unificado de verificación de sanidad para entornos Bash
set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

echo "=========================================================="
echo " [SANITY CHECK] Iniciando Pipeline de Verificación (Bash)"
echo "=========================================================="

START_TIME=$(date +%s)

echo -e "\n---> [1/3] Análisis Estático (Android Lint)"
./gradlew :composeApp:lintDebug

echo -e "\n---> [2/3] Compilación de Verificación (Desktop Main & Android Debug)"
./gradlew :composeApp:compileKotlinDesktop :composeApp:assembleDebug

echo -e "\n---> [3/3] Suite de Pruebas Unitarias Locales"
./gradlew :composeApp:testDebugUnitTest

END_TIME=$(date +%s)
DURATION=$((END_TIME - START_TIME))

echo -e "\n=========================================================="
echo " [SANITY CHECK PASSED] ¡Todo el pipeline en VERDE!"
echo " Tiempo total: ${DURATION}s"
echo "=========================================================="
exit 0
