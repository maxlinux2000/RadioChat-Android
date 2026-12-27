#!/bin/bash
# Compila el núcleo y el módem en este ordenador y los prueba. Necesita un JDK y g++; no hace falta Android.
set -e
cd "$(dirname "$0")/.."
export LC_ALL=C.UTF-8
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
java="$(dirname "$(dirname "$(readlink -f "$(command -v javac)")")")"
mkdir -p construye/pc
[ construye/libradiochat.so -nt app/src/main/cpp/radiochat.cpp ] || g++ -O2 -std=c++17 -fPIC -shared -w -include cstdint \
    -I"$java/include" -I"$java/include/linux" app/src/main/cpp/radiochat.cpp -o construye/libradiochat.so
javac -encoding UTF-8 -Xlint:-options -d construye/pc $(find app/src/main/java/org/radiochat/android/nucleo app/src/main/java/com pc -name '*.java')
exec java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Djava.library.path=construye -cp construye/pc "org.radiochat.android.nucleo.${1:-PruebaRed}" "${@:2}"
