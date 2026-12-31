package com.karime.voces;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.ToneGenerator;
import android.net.Uri;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;
import android.widget.EditText;
import android.graphics.Color;
import android.speech.tts.TextToSpeech;
import java.util.HashSet;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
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
    private String categoria;
    private MediaPlayer melodia;
    private boolean conMusica = true;
    private int segundos = 45; // 0 significa sin límite
    private CountDownTimer reloj;
    private boolean enPregunta;
    private boolean conEfectos = true, conVibracion = true;
    private int racha, mejorRacha;
    private boolean comodin = true; // uno por partida
    private SharedPreferences ajustes;
    private final Efectos efectos = new Efectos();
    private String[][] ronda;
    private String titulo;
    private int dificultad = 1;
    private boolean dos, letraGrande, contraste, pistaLibre = true, cambioLibre = true;
    private final int[] marcador = new int[2];
    private float volumen = 0.18f;
    private TextToSpeech voz;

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
        ajustes = getSharedPreferences("voces", MODE_PRIVATE);
        mejorRacha = ajustes.getInt("mejorRacha", 0);
        voz = new TextToSpeech(this, estadoVoz -> {
            if (estadoVoz == TextToSpeech.SUCCESS) voz.setLanguage(new Locale("es", "MX"));
        });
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
        efectos.liberar();
        if (voz != null) voz.shutdown();
        if (melodia != null) melodia.release();
        super.onDestroy();
    }

    private void inicio() {
        nuevaPantalla("Voces Famosas. Tu mejor racha es de " + mejorRacha + ".");
        anfitrion("¡Hola! Soy Rulo, tu anfitrión.");
        boton("Jugar", v -> categorias());
        if (ajustes.contains("artista")) boton("Continuar partida", v -> {
            int guardadoNivel = ajustes.getInt("nivel", 0);
            int guardadoPuntos = ajustes.getInt("puntos", 0);
            preparar(ajustes.getInt("artista", 0));
            nivel = Math.min(guardadoNivel, ronda.length - 1);
            puntos = guardadoPuntos;
            dos = false;
            pregunta();
        });
        boton("Reto del día", v -> reto());
        boton("Dificultad: " + new String[]{"fácil", "normal", "difícil"}[dificultad], v -> {
            dificultad = (dificultad + 1) % 3;
            inicio();
        });
        boton(dos ? "Jugadores: dos, por turnos" : "Jugadores: uno", v -> {
            dos = !dos;
            inicio();
        });
        boton("Álbum de sorpresas y récords", v -> album());
        boton("Mis preguntas", v -> propias());
        boton("Cómo jugar", v -> tutorial());
        boton("Volumen de la música: " + (volumen < 0.1f ? "bajo" : volumen < 0.3f ? "medio" : "alto"), v -> {
            volumen = volumen < 0.1f ? 0.18f : volumen < 0.3f ? 0.35f : 0.08f;
            if (melodia != null) melodia.setVolume(volumen, volumen);
            inicio();
        });
        boton(letraGrande ? "Letra extra grande: sí" : "Letra extra grande: no", v -> {
            letraGrande = !letraGrande;
            inicio();
        });
        boton(contraste ? "Alto contraste: sí" : "Alto contraste: no", v -> {
            contraste = !contraste;
            inicio();
        });
        boton(conEfectos ? "Efectos de sonido: activados" : "Efectos de sonido: desactivados", v -> {
            conEfectos = !conEfectos;
            inicio();
        });
        boton(conVibracion ? "Vibración: activada" : "Vibración: desactivada", v -> {
            conVibracion = !conVibracion;
            inicio();
        });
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
        boton("Buscar actualizaciones", v -> buscarActualizacion());
        botonSalir(this::inicio);
    }

    private void categorias() {
        nuevaPantalla("Elige una categoría.");
        for (String c : new String[]{"Cantantes", "Actores y actrices", "Grupos", "Series", "Películas", "Más temas"}) {
            boton(c, v -> {
                categoria = c;
                lista();
            });
        }
        boton("Girar la ruleta: todas las categorías", v -> ruleta(null));
        boton("Volver al inicio", v -> inicio());
        botonSalir(this::categorias);
    }

    private void lista() {
        nuevaPantalla(categoria + ". Elige uno.");
        boton("Girar la ruleta de esta categoría", v -> ruleta(categoria));
        for (int i = 0; i < Preguntas.NOMBRES.length; i++) {
            if (!Preguntas.CATEGORIAS[i].equals(categoria)) continue;
            final int elegido = i;
            boton(Preguntas.NOMBRES[i], v -> empezar(elegido));
        }
        boton("Volver a las categorías", v -> categorias());
        botonSalir(this::lista);
    }

    private void ruleta(String soloCategoria) {
        List<Integer> posibles = new ArrayList<>();
        for (int i = 0; i < Preguntas.NOMBRES.length; i++) {
            if (soloCategoria == null || Preguntas.CATEGORIAS[i].equals(soloCategoria)) posibles.add(i);
        }
        Collections.shuffle(posibles);
        final int elegido = posibles.get(0);
        nuevaPantalla("Girando la ruleta.");
        if (conEfectos) efectos.tocar(Efectos.RULETA);
        final LinearLayout estaPantalla = pantalla;
        estaPantalla.postDelayed(() -> {
            if (pantalla != estaPantalla) return; // ya cambió de pantalla
            categoria = Preguntas.CATEGORIAS[elegido];
            nuevaPantalla("La ruleta eligió: " + Preguntas.NOMBRES[elegido] + ", de " + categoria + ".");
            boton("Jugar", v -> empezar(elegido));
            boton("Girar otra vez", v -> ruleta(soloCategoria));
            boton("Elegir yo", v -> categorias());
        }, 2500);
    }

    private void empezar(int elegido) {
        preparar(elegido);
        pregunta();
    }

    private void preparar(int elegido) {
        comodin = pistaLibre = cambioLibre = true;
        marcador[0] = marcador[1] = 0;
        ronda = Preguntas.NIVELES[elegido].clone();
        titulo = Preguntas.NOMBRES[elegido];
        if (conEfectos) efectos.tocar(Efectos.INICIO);
        cantante = elegido;
        nivel = 0;
        puntos = 0;
    }

    private void jugarLista(String nombre, List<String[]> lista) {
        preparar(0);
        cantante = -1;
        titulo = nombre;
        ronda = lista.toArray(new String[0][]);
        pregunta();
    }

    private void reto() {
        List<String[]> todas = new ArrayList<>();
        for (String[][] grupo : Preguntas.NIVELES) todas.addAll(Arrays.asList(grupo));
        Collections.shuffle(todas, new Random(System.currentTimeMillis() / 86400000L));
        jugarLista("el reto del día", todas.subList(0, 5));
    }

    private void album() {
        Set<String> guardadas = ajustes.getStringSet("album", new HashSet<>());
        nuevaPantalla("Tu mejor racha: " + mejorRacha + ". Rondas terminadas: "
                + ajustes.getInt("rondas", 0) + ". Sorpresas guardadas: " + guardadas.size() + ".");
        boton("Volver al inicio", v -> inicio());
        for (String g : guardadas) texto(g);
    }

    private void tutorial() {
        nuevaPantalla("Cómo jugar.");
        texto("Elige una categoría y un artista, o gira la ruleta. Escucha la pregunta y toca dos veces la respuesta. "
                + "Cada acierto te da una sorpresa. Tienes comodines para quitar una respuesta, pedir pista o cambiar la pregunta. "
                + "En dos jugadores se turnan el mismo teléfono.");
        boton("Volver al inicio", v -> inicio());
    }

    private void propias() {
        nuevaPantalla("Mis preguntas.");
        final EditText[] campos = new EditText[4];
        String[] pistas = {"Escribe la pregunta", "Respuesta correcta", "Respuesta incorrecta uno", "Respuesta incorrecta dos"};
        for (int i = 0; i < 4; i++) {
            campos[i] = new EditText(this);
            campos[i].setHint(pistas[i]);
            if (contraste) {
                campos[i].setTextColor(Color.YELLOW);
                campos[i].setHintTextColor(Color.WHITE);
            }
            pantalla.addView(campos[i]);
        }
        boton("Guardar pregunta", v -> {
            JSONArray nueva = new JSONArray();
            for (EditText c : campos) {
                String t = c.getText().toString().trim();
                if (t.isEmpty()) {
                    c.announceForAccessibility("Faltan campos por llenar.");
                    return;
                }
                nueva.put(t);
            }
            JSONArray todas = guardadas();
            todas.put(nueva);
            ajustes.edit().putString("propias", todas.toString()).apply();
            propias();
            pantalla.announceForAccessibility("Pregunta guardada.");
        });
        boton("Jugar mis preguntas", v -> {
            List<String[]> lista = new ArrayList<>();
            JSONArray todas = guardadas();
            for (int i = 0; i < todas.length(); i++) {
                JSONArray q = todas.optJSONArray(i);
                lista.add(new String[]{q.optString(0), q.optString(1), q.optString(2), q.optString(3), "Esta pregunta la creaste tú."});
            }
            if (lista.isEmpty()) pantalla.announceForAccessibility("Todavía no hay preguntas guardadas.");
            else jugarLista("tus preguntas", lista);
        });
        boton("Volver al inicio", v -> inicio());
    }

    private JSONArray guardadas() {
        try {
            return new JSONArray(ajustes.getString("propias", "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    // Voz del teléfono (no es la voz real del artista)
    private void hablar() {
        if (voz == null) return;
        boolean mujer = Arrays.asList("Selena", "Jenni Rivera", "Paulina Goto", "Shakira", "Victoria Ruffo",
                "Alejandra Guzmán", "Gloria Trevi", "Dulce María", "Ana Gabriel", "Whitney Houston", "Florinda Meza",
                "María Antonieta de las Nieves", "Verónica Castro", "Ángela Aguilar", "Lucero", "Thalía",
                "Angelique Boyer", "Zendaya", "Selena Gomez").contains(titulo);
        String frase = titulo.equals("Chespirito") ? "¡No contaban con mi astucia!"
                : titulo.equals("El Chavo del 8") ? "Fue sin querer queriendo."
                : "Hola, esta ronda es sobre " + titulo + ". ¡Mucha suerte!";
        voz.setPitch(mujer ? 1.35f : 0.8f);
        voz.speak(frase, TextToSpeech.QUEUE_FLUSH, null, "frase");
    }

    private TextView texto(String contenido) {
        TextView t = new TextView(this);
        t.setText(contenido);
        t.setTextSize(letraGrande ? 30 : 22);
        t.setFocusable(true);
        if (contraste) t.setTextColor(Color.YELLOW);
        pantalla.addView(t);
        return t;
    }

    private void botonSalir(Runnable regresar) {
        boton("Salir del juego", v -> {
            nuevaPantalla("¿Seguro que quieres salir?");
            boton("No, seguir jugando", w -> regresar.run());
            boton("Sí, salir", w -> finishAndRemoveTask());
        });
    }

    private void pregunta() {
        final String[] n = ronda[nivel];
        if (cantante >= 0 && !dos) ajustes.edit().putInt("artista", cantante)
                .putInt("nivel", nivel).putInt("puntos", puntos).apply();
        nuevaPantalla((dos ? "Turno del jugador " + (nivel % 2 + 1) + ". " : "")
                + "Nivel " + (nivel + 1) + " de " + ronda.length + ". " + n[0]);
        anfitrion("Rulo pregunta: " + n[0]);
        List<String> opciones = new ArrayList<>(Arrays.asList(n[1], n[2], n[3]));
        if (dificultad == 0) opciones.remove(n[3]);
        Collections.shuffle(opciones);
        final List<Button> incorrectas = new ArrayList<>();
        for (String opcion : opciones) {
            Button b = boton(opcion, v -> {
                if (opcion.equals(n[1])) acierto(n[4]);
                else fallo();
            });
            if (!opcion.equals(n[1])) incorrectas.add(b);
        }
        if (cantante >= 0) boton("Escuchar una frase", v -> hablar());
        if (pistaLibre && dificultad < 2) boton("Comodín: pista", v -> {
            pistaLibre = false;
            v.setEnabled(false);
            v.announceForAccessibility("La respuesta empieza con " + n[1].substring(0, 1));
            ((Button) v).setText("Pista: empieza con " + n[1].substring(0, 1));
        });
        if (cambioLibre && cantante >= 0 && dificultad < 2) boton("Comodín: cambiar pregunta", v -> {
            List<String[]> otras = new ArrayList<>();
            for (int i = 0; i < Preguntas.NIVELES.length; i++)
                if (i != cantante && Preguntas.CATEGORIAS[i].equals(Preguntas.CATEGORIAS[cantante]))
                    for (String[] q : Preguntas.NIVELES[i])
                        if (q[0].length() > 0 && !q[0].startsWith("¿En qué estado nació") && !q[0].startsWith("¿En qué ciudad nació?")
                                && !q[0].startsWith("¿Cuál") && !q[0].startsWith("¿Cómo le")) otras.add(q);
            if (otras.isEmpty()) return;
            cambioLibre = false;
            ronda[nivel] = otras.get(new Random().nextInt(otras.size()));
            pregunta();
        });
        if (comodin && dificultad == 1) {
            boton("Comodín: quitar una respuesta incorrecta", v -> {
                comodin = false;
                Collections.shuffle(incorrectas);
                pantalla.removeView(incorrectas.get(0));
                pantalla.removeView(v);
                pantalla.announceForAccessibility("Se quitó una respuesta incorrecta. Quedan dos.");
            });
        }
        boton("Repetir la pregunta", v -> {
            // El foco vuelve al título y el lector lo lee otra vez
            View titulo = pantalla.getChildAt(0);
            titulo.performAccessibilityAction(
                    AccessibilityNodeInfo.ACTION_CLEAR_ACCESSIBILITY_FOCUS, null);
            titulo.performAccessibilityAction(
                    AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS, null);
        });
        boton("Volver a las categorías", v -> categorias());
        boton("Volver al inicio", v -> inicio());
        if (segundos > 0) boton("Pausar el tiempo", v -> {
            detenerReloj();
            enPregunta = false;
            v.setEnabled(false);
            v.announceForAccessibility("Tiempo en pausa. Puedes responder cuando quieras.");
        });
        botonSalir(this::pregunta);
        enPregunta = true;
        iniciarReloj();
    }

    private void iniciarReloj() {
        if (segundos == 0) return;
        final int limite = dificultad == 2 ? Math.min(segundos, 30) : segundos;
        final TextView tiempo = new TextView(this);
        if (contraste) tiempo.setTextColor(Color.YELLOW);
        tiempo.setTextSize(24);
        tiempo.setText("Tienes " + limite + " segundos.");
        pantalla.addView(tiempo, 1);
        reloj = new CountDownTimer(limite * 1000L, 1000) {
            private boolean avisado;

            @Override
            public void onTick(long falta) {
                int s = (int) Math.ceil(falta / 1000.0);
                tiempo.setText("Quedan " + s + " segundos.");
                if (s <= 10 && !avisado) {
                    avisado = true;
                    if (conEfectos) efectos.tocar(Efectos.TIEMPO);
                    tiempo.announceForAccessibility("Quedan 10 segundos");
                }
            }

            @Override
            public void onFinish() {
                racha = 0;
                avisar(Efectos.FALLO, new long[]{0, 500});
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
            reproductor.setVolume(volumen, volumen);
            reproductor.prepare();
            return reproductor;
        } catch (Exception e) {
            return null;
        }
    }

    private void acierto(String sorpresa) {
        puntos++;
        if (dos) marcador[nivel % 2]++;
        Set<String> nuevas = new HashSet<>(ajustes.getStringSet("album", new HashSet<>()));
        nuevas.add(titulo + ": " + sorpresa);
        ajustes.edit().putStringSet("album", nuevas).apply();
        racha++;
        if (racha > mejorRacha) {
            mejorRacha = racha;
            ajustes.edit().putInt("mejorRacha", mejorRacha).apply();
        }
        avisar(racha % 5 == 0 ? Efectos.APLAUSO : Efectos.ACIERTO, new long[]{0, 80, 100, 80});
        nuevaPantalla("¡Correcto! Llevas " + racha + " seguidas. Tu sorpresa: " + sorpresa);
        boton("Continuar", v -> {
            siguiente();
        });
    }

    private void fallo() {
        racha = 0;
        avisar(Efectos.FALLO, new long[]{0, 500});
        nuevaPantalla("Casi. Inténtalo otra vez.");
        boton(dos ? "Turno del otro jugador" : "Volver a la pregunta", v -> {
            if (dos) siguiente();
            else pregunta();
        });
    }

    private void siguiente() {
        nivel++;
        if (nivel < ronda.length) pregunta();
        else fin();
    }

    private void fin() {
        ajustes.edit().remove("artista").putInt("rondas", ajustes.getInt("rondas", 0) + 1).apply();
        final String resultado = dos
                ? "Jugador 1: " + marcador[0] + " puntos. Jugador 2: " + marcador[1] + " puntos."
                : "Descubriste " + puntos + " sorpresas de " + titulo + ".";
        avisar(Efectos.VICTORIA, new long[]{0, 100, 100, 100, 100, 400});
        nuevaPantalla("¡Terminaste! " + resultado);
        boton("Compartir resultado", v -> startActivity(Intent.createChooser(
                new Intent(Intent.ACTION_SEND).setType("text/plain")
                        .putExtra(Intent.EXTRA_TEXT, "Jugué Voces Famosas. " + resultado), "Compartir")));
        if (cantante >= 0) boton("Jugar otra vez", v -> empezar(cantante));
        boton("Volver a las categorías", v -> categorias());
        boton("Volver al inicio", v -> inicio());
        botonSalir(this::fin);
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


    // Efecto de sonido y vibración distintos para cada resultado
    private void avisar(int efecto, long[] patron) {
        if (conEfectos) efectos.tocar(efecto);
        Vibrator vibrador = (Vibrator) getSystemService(VIBRATOR_SERVICE);
        if (conVibracion && vibrador != null && vibrador.hasVibrator()) {
            vibrador.vibrate(VibrationEffect.createWaveform(patron, -1));
        }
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
        if (letraGrande) texto.setTextSize(36);
        if (contraste) {
            texto.setTextColor(Color.YELLOW);
            desplazamiento.setBackgroundColor(Color.BLACK);
        }
        pantalla.addView(texto);
        setContentView(desplazamiento);

        // Lleva el foco del lector de pantalla al mensaje nuevo
        texto.postDelayed(() -> texto.performAccessibilityAction(
                AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS, null), 300);
    }

    // Anfitrión dibujado; mueve la boca mientras presenta la pregunta
    private void anfitrion(String frase) {
        final long inicio = System.currentTimeMillis();
        View dibujo = new View(this) {
            final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
            private void ovalo(android.graphics.Canvas c, int color, float x, float y, float rx, float ry) {
                p.setColor(color); c.drawOval(x - rx, y - ry, x + rx, y + ry, p);
            }
            @Override protected void onDraw(android.graphics.Canvas c) {
                float e = getHeight() / 300f;
                c.translate(getWidth() / 2f - 150 * e, 0);
                c.scale(e, e);
                p.setColor(0xFF7B1FA2); c.drawRoundRect(75, 180, 225, 330, 50, 50, p);
                ovalo(c, 0xFF4E342E, 150, 92, 72, 76);
                ovalo(c, 0xFFE0AC69, 150, 108, 60, 68);
                ovalo(c, Color.WHITE, 126, 95, 13, 10); ovalo(c, Color.WHITE, 174, 95, 13, 10);
                ovalo(c, Color.BLACK, 126, 95, 6, 6); ovalo(c, Color.BLACK, 174, 95, 6, 6);
                long t = System.currentTimeMillis() - inicio;
                boolean habla = t < 2500;
                ovalo(c, 0xFF8E0000, 150, 140, 22, habla && (t / 180) % 2 == 0 ? 15 : 5);
                ovalo(c, 0xFFFFD54F, 132, 192, 18, 11); ovalo(c, 0xFFFFD54F, 168, 192, 18, 11);
                ovalo(c, 0xFFFFD54F, 150, 192, 8, 8);
                ovalo(c, Color.DKGRAY, 240, 190, 18, 22);
                p.setColor(Color.DKGRAY); c.drawRect(234, 205, 246, 270, p);
                ovalo(c, 0xFFE0AC69, 240, 240, 17, 17);
                if (habla) postInvalidateDelayed(90);
            }
        };
        dibujo.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        pantalla.addView(dibujo, new LinearLayout.LayoutParams(-1, 420));
        TextView globo = new TextView(this);
        globo.setText(frase);
        globo.setTextSize(letraGrande ? 30 : 22);
        globo.setTextColor(contraste ? Color.YELLOW : Color.BLACK);
        globo.setBackgroundColor(contraste ? Color.BLACK : 0xFFFFF3C4);
        globo.setPadding(32, 24, 32, 24);
        // El lector ya lee la pregunta en el título: no repetirla
        globo.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        pantalla.addView(globo);
    }

    private Button boton(String texto, View.OnClickListener accion) {
        Button b = new Button(this);
        b.setText(texto);
        b.setTextSize(letraGrande ? 32 : 24);
        if (contraste) {
            b.setTextColor(Color.YELLOW);
            b.setBackgroundColor(Color.BLACK);
        }
        b.setAllCaps(false);
        b.setMinHeight(180);
        b.setOnClickListener(accion);
        pantalla.addView(b);
        return b;
    }
}
