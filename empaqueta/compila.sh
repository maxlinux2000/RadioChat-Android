#!/bin/bash
# Hace el APK en salida/. Necesita un JDK 17 o posterior y el SDK de Android (ANDROID_HOME); lo demás lo descarga Gradle.
# Se firma con FIRMA (archivo) y FIRMA_CLAVE. Sin ellas crea una firma de pruebas: sirve para instalarlo, pero una
# versión firmada con otra no se instala encima. Para tener la tuya: bash empaqueta/crea_firma.sh
set -e
cd "$(dirname "$0")/.."
version="$(sed -n "s/.*versionName '\(.*\)'.*/\1/p" app/build.gradle)"
sufijo=""
if [ -z "$FIRMA" ]; then
    mkdir -p construye
    export FIRMA="$PWD/construye/pruebas.jks" FIRMA_CLAVE=radiochat
    [ -f "$FIRMA" ] || keytool -genkeypair -keystore "$FIRMA" -storepass "$FIRMA_CLAVE" -keypass "$FIRMA_CLAVE" -alias radiochat \
        -keyalg RSA -keysize 3072 -validity 10000 -dname "CN=RadioChat pruebas" 2>/dev/null
    sufijo="-pruebas"
fi
sh ./gradlew --no-daemon --console=plain assembleRelease
mkdir -p salida
cp app/build/outputs/apk/release/app-release.apk "salida/RadioChat-Android-$version$sufijo.apk"
ls -la salida
