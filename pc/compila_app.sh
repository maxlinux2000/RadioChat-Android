#!/bin/bash
# Repasa el Java y los recursos de la app sin el SDK de Android: compila contra un android.jar (API 35 o posterior), pero no hace un APK.
# RECURSOS_JAR: otro android.jar para los recursos, si el aapt2 que tienes es antiguo.
# Uso: ANDROID_JAR=/ruta/android.jar bash pc/compila_app.sh      Necesita javac y aapt2.
set -e
cd "$(dirname "$0")/.."
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
rm -rf construye/app && mkdir -p construye/app/{gen,clases}
aapt2 compile --dir app/src/main/res -o construye/app/res.zip
sed 's/<manifest /<manifest package="org.radiochat.android" /' app/src/main/AndroidManifest.xml > construye/app/AndroidManifest.xml
aapt2 link -I "${RECURSOS_JAR:-$ANDROID_JAR}" --manifest construye/app/AndroidManifest.xml --min-sdk-version 23 --target-sdk-version 35 \
    -A app/src/main/assets --java construye/app/gen -o construye/app/sin_codigo.apk construye/app/res.zip
mkdir -p construye/app/gen/org/radiochat/android
echo 'package org.radiochat.android; final class BuildConfig { static final String VERSION_NAME = "prueba"; }' > construye/app/gen/org/radiochat/android/BuildConfig.java
javac -Xlint:all,-options,-serial,-classfile -encoding UTF-8 --release 8 -cp "$ANDROID_JAR" -d construye/app/clases \
    $(find app/src/main/java construye/app/gen -name '*.java')
echo "la app compila"
