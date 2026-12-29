package com.karime.voces;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;

// Efectos creados para Voces Famosas: se generan aquí, sin archivos de terceros
final class Efectos {
    static final int ACIERTO = 0, FALLO = 1, VICTORIA = 2;
    private static final int HZ = 22050;
    private static final double[][] NOTAS = {
            {660, 880, 1320},
            {330, 247},
            {523, 659, 784, 1047, 784, 1047}
    };
    private AudioTrack pista;

    void tocar(int efecto) {
        liberar();
        double[] notas = NOTAS[efecto];
        int largo = HZ * (efecto == FALLO ? 250 : 140) / 1000;
        short[] muestras = new short[largo * notas.length];
        for (int n = 0; n < notas.length; n++) {
            for (int i = 0; i < largo; i++) {
                // Subida y bajada suaves para que no truene
                double volumen = Math.sin(Math.PI * i / largo);
                muestras[n * largo + i] = (short) (12000 * volumen
                        * Math.sin(2 * Math.PI * notas[n] * i / HZ));
            }
        }
        try {
            pista = new AudioTrack.Builder()
                    .setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build())
                    .setAudioFormat(new AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(HZ)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build())
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(muestras.length * 2)
                    .build();
            pista.write(muestras, 0, muestras.length);
            pista.play();
        } catch (RuntimeException e) {
            liberar();
        }
    }

    void liberar() {
        if (pista != null) pista.release();
        pista = null;
    }
}
