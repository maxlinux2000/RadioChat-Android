#!/bin/bash
# Instala el APK en un emulador y comprueba que arranca, que el módem funciona y que sigue escuchando en segundo plano.
set -e
app=org.radiochat.android
adb install -r "$(ls salida/*.apk | head -1)"
adb shell pm grant $app android.permission.RECORD_AUDIO
adb shell pm grant $app android.permission.POST_NOTIFICATIONS || true
adb logcat -c
adb shell am start -W -n $app/.MainActivity
sleep 12
adb exec-out screencap -p > salida/pantalla-1.png || true
adb shell input text 30XYZ123 && sleep 1 && adb shell input keyevent 66
sleep 6
adb exec-out screencap -p > salida/pantalla-2.png || true
adb shell am start -n $app/.MainActivity --es ver mapa
sleep 15
adb exec-out screencap -p > salida/pantalla-3.png || true
adb shell input keyevent 4 && sleep 1
adb shell am start -n $app/.MainActivity --es ver guia
sleep 4
adb exec-out screencap -p > salida/pantalla-4.png || true
adb shell input keyevent 3
sleep 8
adb logcat -d > salida/registro.txt
adb shell dumpsys activity services $app > salida/servicio.txt
mal=0
if grep -A12 "FATAL EXCEPTION" salida/registro.txt; then echo "MAL  se ha cerrado sola"; mal=1; else echo "OK   no se cierra"; fi
if grep -q "RadioChat.*módem correcto" salida/registro.txt; then echo "OK   módem"; else echo "MAL  el módem no contesta"; grep RadioChat salida/registro.txt || true; mal=1; fi
if grep -q "mapa listo, lugares: [1-9]" salida/registro.txt; then echo "OK   mapa"; else echo "MAL  el mapa no carga"; grep "RadioChat.*página" salida/registro.txt || true; mal=1; fi
if grep "página: Uncaught" salida/registro.txt; then echo "MAL  hay un error en la página"; mal=1; else echo "OK   página sin errores"; fi
if grep -q "isForeground=true" salida/servicio.txt; then echo "OK   escucha en segundo plano"; else echo "::warning::En el emulador no se ha visto el servicio en segundo plano"; fi
exit $mal
