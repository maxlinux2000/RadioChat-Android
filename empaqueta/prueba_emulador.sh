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
adb shell input keyevent 4 && sleep 1
adb shell am start -n $app/.MainActivity -a android.intent.action.VIEW -d radiochat://mando/30RPT1/ABCDEFGH23456789
sleep 4
adb exec-out screencap -p > salida/pantalla-5.png || true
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
# Cerrar la ventana en recientes apaga la radio. Solo avisa: el gesto depende de la pantalla del emulador
read -r an al <<< "$(adb shell wm size | tr -d '\r' | grep -oE '[0-9]+x[0-9]+' | tail -1 | tr x ' ')"
adb shell input keyevent 187; sleep 3
adb shell input swipe $((an / 2)) $((al / 2)) $((an / 2)) 10 150; sleep 3
if adb logcat -d | grep -q "ventana cerrada: se apaga la radio" && ! adb shell dumpsys activity services $app | grep -q "isForeground=true"
then echo "OK   al cerrar la ventana se apaga"; else echo "::warning::No se ha podido comprobar que se apague al cerrar la ventana"; fi
# Arrancar con el móvil: se activa a mano en la base de datos y se reinicia. Si falla solo avisa: depende mucho del emulador
arranque() {
    adb root && sleep 5 && timeout 60 adb wait-for-device || return 1
    adb shell appops set $app SYSTEM_ALERT_WINDOW allow
    adb shell am force-stop $app
    bd=$(adb shell "ls /data/data/$app/databases/" | tr -d '\r' | grep -v -- - | head -1)
    adb shell "sqlite3 /data/data/$app/databases/$bd \"insert or replace into ajustes values('arranque','1')\"" || return 1
    adb shell am start -W -n $app/.MainActivity && sleep 5         # tras un cierre forzado, Android no avisa del arranque hasta que se abre
    adb shell sync
    adb reboot && sleep 10 && timeout 150 adb wait-for-device || return 1
    for i in $(seq 40); do [ "$(adb shell getprop sys.boot_completed | tr -d '\r')" = 1 ] && break; sleep 3; done
    sleep 40
    adb logcat -d > salida/registro-arranque.txt
    adb exec-out screencap -p > salida/pantalla-6.png
    adb shell dumpsys activity services $app | grep -q "isForeground=true"
}
if arranque; then echo "OK   arranca con el móvil"; else echo "::warning::No se ha podido comprobar que arranque con el móvil"; fi
exit $mal
