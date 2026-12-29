package com.karime.voces;

import android.app.Activity;
import android.content.Intent;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.ToneGenerator;
import android.net.Uri;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

// Voces Famosas, aplicación de Karime. Compilación y firma de Café Tecnológico.
public class MainActivity extends Activity {

    // Repositorio donde se publican las versiones en Releases
    private static final String REPO = "dioniciotrinidad93-cell/Voces-famosas.";

    private LinearLayout pantalla;
    private ToneGenerator tonos;
    private int cantante, nivel, puntos;
    private MediaPlayer melodia;
    private boolean conMusica = true;
    private int segundos = 45; // 0 significa sin límite
    private CountDownTimer reloj;
    private boolean enPregunta;

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        try {
            tonos = new ToneGenerator(AudioManager.STREAM_MUSIC, 100);
        } catch (RuntimeException e) {
            tonos = null;
        }
        melodia = prepararMusica();
        inicio();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (conMusica && melodia != null && !melodia.isPlaying()) melodia.start();
        if (enPregunta) pregunta();
    }

    @Override
    protected void onPause() {
        detenerReloj();
        if (melodia != null && melodia.isPlaying()) melodia.pause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (tonos != null) tonos.release();
        if (melodia != null) melodia.release();
        super.onDestroy();
    }

    private void inicio() {
        nuevaPantalla("Voces Famosas. Elige un artista.");
        boton(conMusica ? "Música: activada" : "Música: desactivada", v -> {
            conMusica = !conMusica;
            if (melodia != null) {
                if (conMusica) melodia.start();
                else if (melodia.isPlaying()) melodia.pause();
            }
            inicio();
        });
        boton(segundos == 0 ? "Tiempo: sin límite" : "Tiempo: " + segundos + " segundos", v -> {
            segundos = segundos == 45 ? 60 : segundos == 60 ? 0 : 45;
            inicio();
        });
        for (int i = 0; i < Preguntas.NOMBRES.length; i++) {
            final int elegido = i;
            boton(Preguntas.NOMBRES[i], v -> {
                cantante = elegido;
                nivel = 0;
                puntos = 0;
                pregunta();
            });
        }
        boton("Buscar actualizaciones", v -> buscarActualizacion());
    }

    private void pregunta() {
        final String[] n = Preguntas.NIVELES[cantante][nivel];
        nuevaPantalla("Nivel " + (nivel + 1) + " de 3. " + n[0]);
        List<String> opciones = new ArrayList<>(Arrays.asList(n[1], n[2], n[3]));
        Collections.shuffle(opciones);
        for (String opcion : opciones) {
            boton(opcion, v -> {
                if (opcion.equals(n[1])) acierto(n[4]);
                else fallo();
            });
        }
        boton("Volver al inicio", v -> inicio());
        enPregunta = true;
        iniciarReloj();
    }

    private void iniciarReloj() {
        if (segundos == 0) return;
        final TextView tiempo = new TextView(this);
        tiempo.setTextSize(24);
        tiempo.setText("Tienes " + segundos + " segundos.");
        pantalla.addView(tiempo, 1);
        reloj = new CountDownTimer(segundos * 1000L, 1000) {
            private boolean avisado;

            @Override
            public void onTick(long falta) {
                int s = (int) Math.ceil(falta / 1000.0);
                tiempo.setText("Quedan " + s + " segundos.");
                if (s <= 10 && !avisado) {
                    avisado = true;
                    sonar(ToneGenerator.TONE_PROP_BEEP2, 300);
                    tiempo.announceForAccessibility("Quedan 10 segundos");
                }
            }

            @Override
            public void onFinish() {
                sonar(ToneGenerator.TONE_PROP_NACK, 500);
                nuevaPantalla("Se acabó el tiempo.");
                boton("Intentar otra vez", v -> pregunta());
                boton("Volver al inicio", v -> inicio());
            }
        }.start();
    }

    private void detenerReloj() {
        if (reloj != null) reloj.cancel();
        reloj = null;
    }

    // Pista de fondo de Google Flow Music, elegida por Dionisio para la app
    // de Karime. Va dentro del APK (assets/musica.m4a), en loop y bajita
    // para no tapar la voz del lector de pantalla.
    private MediaPlayer prepararMusica() {
        try {
            File archivo = new File(getCacheDir(), "musica.m4a");
            if (!archivo.exists() || archivo.length() == 0) {
                try (InputStream entrada = getAssets().open("musica.m4a");
                     FileOutputStream salida = new FileOutputStream(archivo)) {
                    byte[] bufer = new byte[8192];
                    int leidos;
                    while ((leidos = entrada.read(bufer)) != -1) {
                        salida.write(bufer, 0, leidos);
                    }
                }
            }
            MediaPlayer reproductor = new MediaPlayer();
            reproductor.setDataSource(archivo.getAbsolutePath());
            reproductor.setLooping(true);
            reproductor.setVolume(0.18f, 0.18f);
            reproductor.prepare();
            return reproductor;
        } catch (Exception e) {
            return null;
        }
    }

    private void acierto(String sorpresa) {
        puntos++;
        sonar(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 900);
        nuevaPantalla("¡Correcto! Tu sorpresa: " + sorpresa);
        boton("Continuar", v -> {
            nivel++;
            if (nivel < 3) pregunta();
            else fin();
        });
    }

    private void fallo() {
        sonar(ToneGenerator.TONE_PROP_NACK, 500);
        nuevaPantalla("Casi. Inténtalo otra vez.");
        boton("Volver a la pregunta", v -> pregunta());
    }

    private void fin() {
        nuevaPantalla("¡Terminaste! Descubriste " + puntos + " sorpresas de " + Preguntas.NOMBRES[cantante] + ".");
        boton("Jugar otra vez", v -> inicio());
    }

    // Consulta la última versión publicada en Releases y, si es más nueva
    // que la instalada, ofrece descargarla. Sin internet avisa y regresa.
    private void buscarActualizacion() {
        nuevaPantalla("Buscando actualizaciones. Espera un momento.");
        new Thread(() -> {
            String mensaje;
            String enlaceDescarga = null;
            try {
                String actual = getPackageManager()
                        .getPackageInfo(getPackageName(), 0).versionName;
                HttpURLConnection conexion = (HttpURLConnection) new URL(
                        "https://api.github.com/repos/" + REPO + "/releases/latest")
                        .openConnection();
                conexion.setConnectTimeout(15000);
                conexion.setReadTimeout(15000);
                conexion.setRequestProperty("Accept", "application/vnd.github+json");
                StringBuilder cuerpo = new StringBuilder();
                try (BufferedReader lector = new BufferedReader(new InputStreamReader(
                        conexion.getInputStream(), StandardCharsets.UTF_8))) {
                    String linea;
                    while ((linea = lector.readLine()) != null) cuerpo.append(linea);
                }
                JSONObject publicacion = new JSONObject(cuerpo.toString());
                String ultima = publicacion.optString("tag_name", "").replaceFirst("^v", "");
                if (ultima.isEmpty() || compararVersiones(ultima, actual) <= 0) {
                    mensaje = "Ya tienes la última versión, la " + actual + ".";
                } else {
                    mensaje = "Hay una versión nueva, la " + ultima
                            + ". La tuya es la " + actual + ".";
                    JSONArray archivos = publicacion.optJSONArray("assets");
                    if (archivos != null) {
                        for (int i = 0; i < archivos.length(); i++) {
                            JSONObject archivo = archivos.getJSONObject(i);
                            if (archivo.optString("name").endsWith(".apk")) {
                                enlaceDescarga = archivo.optString("browser_download_url");
                                break;
                            }
                        }
                    }
                    if (enlaceDescarga == null || enlaceDescarga.isEmpty()) {
                        enlaceDescarga = publicacion.optString("html_url");
                    }
                }
            } catch (Exception e) {
                mensaje = "No se pudo buscar. Revisa tu conexión a internet e inténtalo otra vez.";
            }
            final String textoFinal = mensaje;
            final String enlaceFinal = enlaceDescarga;
            runOnUiThread(() -> {
                nuevaPantalla(textoFinal);
                if (enlaceFinal != null && !enlaceFinal.isEmpty()) {
                    boton("Descargar la actualización", v -> startActivity(
                            new Intent(Intent.ACTION_VIEW, Uri.parse(enlaceFinal))));
                }
                boton("Volver al inicio", v -> inicio());
            });
        }).start();
    }

    // Compara versiones como 1.10 contra 1.9, número por número
    private int compararVersiones(String a, String b) {
        String[] pa = a.split("\\.");
        String[] pb = b.split("\\.");
        for (int i = 0; i < Math.max(pa.length, pb.length); i++) {
            int na = i < pa.length ? soloNumero(pa[i]) : 0;
            int nb = i < pb.length ? soloNumero(pb[i]) : 0;
            if (na != nb) return Integer.compare(na, nb);
        }
        return 0;
    }

    private int soloNumero(String parte) {
        String digitos = parte.replaceAll("[^0-9]", "");
        return digitos.isEmpty() ? 0 : Integer.parseInt(digitos);
    }


    private void sonar(int tono, int milisegundos) {
        if (tonos != null) tonos.startTone(tono, milisegundos);
    }

    private void nuevaPantalla(String titulo) {
        detenerReloj();
        enPregunta = false;
        ScrollView desplazamiento = new ScrollView(this);
        desplazamiento.setFitsSystemWindows(true);
        pantalla = new LinearLayout(this);
        pantalla.setOrientation(LinearLayout.VERTICAL);
        pantalla.setPadding(48, 48, 48, 48);
        desplazamiento.addView(pantalla);

        TextView texto = new TextView(this);
        texto.setText(titulo);
        texto.setTextSize(28);
        texto.setFocusable(true);
        texto.setAccessibilityHeading(true);
        pantalla.addView(texto);
        setContentView(desplazamiento);

        // Lleva el foco del lector de pantalla al mensaje nuevo
        texto.postDelayed(() -> texto.performAccessibilityAction(
                AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS, null), 300);
    }

    private void boton(String texto, View.OnClickListener accion) {
        Button b = new Button(this);
        b.setText(texto);
        b.setTextSize(24);
        b.setAllCaps(false);
        b.setMinHeight(180);
        b.setOnClickListener(accion);
        pantalla.addView(b);
    }
}
