package org.radiochat.android.nucleo;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.PlanarYUVLuminanceSource;
import com.google.zxing.ReaderException;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import java.util.Collections;

/** Busca un código QR en una imagen en grises (el principio de un cuadro NV21 de la cámara). El lector es de ZXing. */
public final class LectorQR {
    public static String lee(byte[] d, int ancho, int alto) {
        try {
            return new QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(new PlanarYUVLuminanceSource(d, ancho, alto, 0, 0, ancho, alto, false))),
                    Collections.singletonMap(DecodeHintType.TRY_HARDER, true)).getText();
        } catch (ReaderException | IllegalArgumentException | ArrayIndexOutOfBoundsException e) {
            return null;
        }
    }

    private LectorQR() { }
}
