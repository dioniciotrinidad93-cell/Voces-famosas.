package com.karime.voces;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;

// Efectos creados para Voces Famosas: se generan aquí, sin archivos de terceros
final class Efectos {
    static final int ACIERTO = 0, FALLO = 1, VICTORIA = 2, RULETA = 3, APLAUSO = 4, INICIO = 5, TIEMPO = 6;
    private static final int HZ = 22050;
    private static final double[][] NOTAS = {
            {660, 880, 1320},
            {330, 247},
            {523, 659, 784, 1047, 784, 1047},
            {}, {}, // ruleta y aplauso se generan aparte
            {392, 523, 659, 784},
            {988, 0, 988, 0, 988}
    };
    private AudioTrack pista;

    void tocar(int efecto) {
        liberar();
        short[] muestras = efecto == RULETA ? ruleta()
                : efecto == APLAUSO ? aplauso() : melodia(efecto);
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

    private short[] melodia(int efecto) {
        double[] notas = NOTAS[efecto];
        int largo = HZ * (efecto == FALLO ? 250 : 140) / 1000;
        short[] m = new short[largo * notas.length];
        for (int n = 0; n < notas.length; n++) {
            for (int i = 0; i < largo; i++) {
                double volumen = Math.sin(Math.PI * i / largo);
                m[n * largo + i] = (short) (12000 * volumen * Math.sin(2 * Math.PI * notas[n] * i / HZ));
            }
        }
        return m;
    }

    // Clics que se van frenando, como una ruleta
    private short[] ruleta() {
        short[] m = new short[HZ * 23 / 10];
        int inicio = 0;
        for (int paso = HZ / 25; inicio + 400 < m.length; inicio += paso, paso += paso / 9) {
            for (int i = 0; i < 400; i++) {
                m[inicio + i] = (short) (11000 * (1 - i / 400.0) * Math.sin(2 * Math.PI * 1500 * i / HZ));
            }
        }
        return m;
    }

    private short[] aplauso() {
        short[] m = new short[HZ * 2];
        java.util.Random azar = new java.util.Random();
        for (int palmada = 0; palmada < 140; palmada++) {
            int inicio = azar.nextInt(m.length - 500);
            for (int i = 0; i < 500; i++) {
                int v = m[inicio + i] + (int) ((azar.nextInt(16000) - 8000) * Math.exp(-i / 90.0));
                m[inicio + i] = (short) Math.max(-32000, Math.min(32000, v));
            }
        }
        return m;
    }

    void liberar() {
        if (pista != null) pista.release();
        pista = null;
    }
}
