// Puente entre Java y el módem de Rattlegram, de Ahmet Inan <inan@aicodix.de> (licencia en rattlegram/LICENSE).
// Las cabeceras de rattlegram/ son las suyas, sin cambios: https://github.com/aicodix/rattlegram
#include <jni.h>
#include <cmath>
#include <cstdint>
#include <cstring>
#include <algorithm>
#define assert(expr) do {} while (0)
#include "rattlegram/encoder.hh"
#include "rattlegram/decoder.hh"

#define JAVA(tipo, nombre) extern "C" JNIEXPORT tipo JNICALL Java_org_radiochat_android_nucleo_Modem_##nombre

static const int RX = 12000, TX = 48000;

struct Receptor {
	Decoder<RX> d;
	int32_t modo = 0, errores = 0;
	float hz = 0;
	uint8_t nombre[12] = {0}, mensaje[172] = {0};
};

JAVA(jlong, crea)(JNIEnv *, jclass) { return reinterpret_cast<jlong>(new Receptor()); }
JAVA(void, borra)(JNIEnv *, jclass, jlong r) { delete reinterpret_cast<Receptor *>(r); }

// 1: empieza una ráfaga; 2: mensaje completo; 3: ilegible; 0: nada
JAVA(jint, oye)(JNIEnv *env, jclass, jlong p, jshortArray x, jint n) {
	Receptor *r = reinterpret_cast<Receptor *>(p);
	static thread_local int16_t trozo[1440 * RX / 8000 / 8];
	if (n > (jint)(sizeof(trozo) / 2) || env->GetArrayLength(x) < n)
		return 0;
	env->GetShortArrayRegion(x, 0, n, trozo);
	if (!r->d.feed(trozo, n, 0))
		return 0;
	int s = r->d.process();
	if (s == STATUS_SYNC || s == STATUS_PING) {
		r->d.staged(&r->hz, &r->modo, r->nombre);
		return 1;
	}
	if (s == STATUS_DONE) {
		r->errores = r->d.fetch(r->mensaje);
		return r->errores >= 0 ? 2 : 3;
	}
	return 0;
}

static jbyteArray bytes(JNIEnv *env, const uint8_t *b, int tope) {
	int n = 0;
	while (n < tope && b[n]) ++n;
	jbyteArray a = env->NewByteArray(n);
	if (a) env->SetByteArrayRegion(a, 0, n, reinterpret_cast<const jbyte *>(b));
	return a;
}
JAVA(jbyteArray, nombre)(JNIEnv *env, jclass, jlong p) { return bytes(env, reinterpret_cast<Receptor *>(p)->nombre, 9); }
JAVA(jbyteArray, mensaje)(JNIEnv *env, jclass, jlong p) { return bytes(env, reinterpret_cast<Receptor *>(p)->mensaje, 170); }
JAVA(jint, modo)(JNIEnv *, jclass, jlong p) { return reinterpret_cast<Receptor *>(p)->modo; }
JAVA(jint, errores)(JNIEnv *, jclass, jlong p) { return reinterpret_cast<Receptor *>(p)->errores; }
JAVA(jfloat, hz)(JNIEnv *, jclass, jlong p) { return reinterpret_cast<Receptor *>(p)->hz; }

// Hasta 170 bytes -> audio a 48 kHz
JAVA(jshortArray, emite)(JNIEnv *env, jclass, jbyteArray mensaje, jbyteArray nombre, jint hz) {
	uint8_t carga[170] = {0};
	int8_t quien[12] = {0};
	env->GetByteArrayRegion(mensaje, 0, std::min<jint>(170, env->GetArrayLength(mensaje)), reinterpret_cast<jbyte *>(carga));
	env->GetByteArrayRegion(nombre, 0, std::min<jint>(9, env->GetArrayLength(nombre)), quien);
	Encoder<TX> *e = new Encoder<TX>();
	e->configure(carga, quien, hz, 0, false);
	const int largo = 1440 * (TX / 1000) / 8, tope = TX * 3;
	int16_t *x = new int16_t[tope];
	int n = 0;
	bool sigue = true;
	while (sigue && n + largo <= tope) {
		sigue = e->produce(x + n, 0);
		n += largo;
	}
	delete e;
	jshortArray a = env->NewShortArray(n);
	if (a) env->SetShortArrayRegion(a, 0, n, x);
	delete[] x;
	return a;
}
