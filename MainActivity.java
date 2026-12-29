package com.karime.voces;

import android.app.Activity;
import android.content.Intent;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

// Voces Famosas, aplicación de Karime. Compilación y firma de Café Tecnológico.
public class MainActivity extends Activity {

    // Repositorio donde se publican las versiones en Releases
    private static final String REPO = "dioniciotrinidad93-cell/Voces-famosas.";

    private static final String[] NOMBRES = {"Juan Gabriel", "Selena", "Shakira", "Joan Sebastian", "Valentín Elizalde", "Chalino Sánchez", "Jenni Rivera", "Sebastián Rulli", "Victoria Ruffo", "Eugenio Derbez", "Alejandra Guzmán", "Gloria Trevi", "Brad Pitt", "Dulce María", "Michael Jackson", "Vicente Fernández", "Pedro Infante", "Ana Gabriel", "Elvis Presley", "Whitney Houston"};

    // Banco de preguntas de Karime: cada nivel es pregunta, respuesta correcta,
    // incorrecta, incorrecta y sorpresa. Veinte artistas, sesenta preguntas.
    private static final String[][][] NIVELES = {
        { // Juan Gabriel
            {"¿En qué estado de México nació Juan Gabriel?", "Michoacán", "Jalisco", "Sonora",
             "Su nombre verdadero era Alberto Aguilera Valadez."},
            {"¿En qué ciudad fronteriza creció?", "Ciudad Juárez", "Tijuana", "Matamoros",
             "Su canción El Noa Noa recuerda un centro nocturno de Ciudad Juárez."},
            {"¿Cuál de estas canciones compuso?", "Amor eterno", "Cielito lindo", "Bésame mucho",
             "En 1990 cantó en el Palacio de Bellas Artes."}
        },
        { // Selena
            {"¿En qué estado de Estados Unidos nació Selena?", "Texas", "California", "Florida",
             "Nació en 1971, en la ciudad de Lake Jackson."},
            {"¿Cómo se llamaba su grupo?", "Los Dinos", "Los Bukis", "Los Temerarios",
             "Selena también diseñaba ropa y abrió sus propias boutiques."},
            {"¿Qué gran premio ganó con el disco Selena Live?", "Un Grammy", "Un Óscar", "Un Emmy",
             "Fue reconocida como mejor álbum mexicano americano."}
        },
        { // Shakira
            {"¿En qué ciudad de Colombia nació Shakira?", "Barranquilla", "Bogotá", "Medellín",
             "Empezó a componer canciones cuando era niña."},
            {"¿Cuál de estos discos es de Shakira?", "Pies descalzos", "Amor prohibido", "Recuerdos",
             "Creó la fundación Pies Descalzos para apoyar la educación infantil."},
            {"¿Qué canción cantó para el Mundial de 2010?", "Waka Waka", "La copa de la vida", "We are the champions",
             "Ese Mundial se jugó en Sudáfrica."}
        },
        { // Joan Sebastian
            {"¿En qué pueblo de Guerrero nació?", "Juliantla", "Taxqueña", "Chilapa",
             "Su nombre verdadero era José Manuel Figueroa."},
            {"¿Cómo le apodaban?", "El Rey del Jaripeo", "El Charro de Huentitán", "El Divo de Juárez",
             "Empezó a componer desde niño."},
            {"¿Cuál de estas canciones es suya?", "Tatuajes", "Volver, volver", "La puerta negra",
             "También compuso Secreto de amor."}
        },
        { // Valentín Elizalde
            {"¿En qué estado nació?", "Sonora", "Durango", "Nayarit",
             "Nació en la comunidad de Jitonhueca, en Etchojoa."},
            {"¿Cuál era su apodo?", "El Gallo de Oro", "El Potro de Sinaloa", "El Coyote",
             "Nació el 1 de febrero de 1979."},
            {"¿Cuál de estas canciones grabó?", "Vete ya", "Amor eterno", "Tatuajes",
             "También estudió Derecho en la Universidad de Sonora."}
        },
        { // Chalino Sánchez
            {"¿En qué estado mexicano nació?", "Sinaloa", "Jalisco", "Oaxaca",
             "Su nombre completo era Rosalino Sánchez Félix."},
            {"¿Qué género lo hizo famoso?", "El corrido", "El bolero", "El danzón",
             "Gran parte de su carrera la hizo en California."},
            {"¿Cuál de estas canciones grabó?", "Nieves de enero", "Cielito lindo", "Piel canela",
             "Esa canción le ayudó a sonar en la radio."}
        },
        { // Jenni Rivera
            {"¿En qué ciudad de California nació?", "Long Beach", "San Diego", "Fresno",
             "Era de familia mexicana."},
            {"¿Cómo le llamaban?", "La Diva de la Banda", "La Reina del Tex-Mex", "La Doña",
             "Varios de sus hermanos también se dedicaron a la música."},
            {"¿Cuál de estas canciones cantaba?", "Inolvidable", "Como la flor", "Pelo suelto",
             "También fue empresaria y figura de televisión."}
        },
        { // Sebastián Rulli
            {"¿En qué país nació?", "Argentina", "España", "Venezuela",
             "Nació en Buenos Aires en 1975."},
            {"¿A qué se dedica principalmente?", "A la actuación", "Al futbol", "A la cocina",
             "Antes trabajó como modelo."},
            {"¿En qué telenovela actuó con Angelique Boyer?", "Teresa", "Rubí", "Marimar",
             "Con los años adquirió la nacionalidad mexicana."}
        },
        { // Victoria Ruffo
            {"¿En qué ciudad nació?", "Ciudad de México", "Guadalajara", "Puebla",
             "Le llaman la reina de las telenovelas."},
            {"¿Cuál de estas telenovelas protagonizó?", "Simplemente María", "Betty la fea", "Rebelde",
             "También protagonizó La madrastra."},
            {"¿Con qué comediante tuvo a su hijo José Eduardo?", "Eugenio Derbez", "Adal Ramones", "Omar Chaparro",
             "José Eduardo también es actor."}
        },
        { // Eugenio Derbez
            {"¿Cuál de estas series creó?", "La familia P. Luche", "El Chavo del Ocho", "La hora pico",
             "Nació en la Ciudad de México en 1961."},
            {"¿A qué personaje de Shrek dio voz en español latino?", "Burro", "Shrek", "El Gato con Botas",
             "Su madre fue la actriz Silvia Derbez."},
            {"¿Qué película dirigió y protagonizó?", "No se aceptan devoluciones", "Nosotros los nobles", "Roma",
             "Actuó en CODA, ganadora del Óscar a mejor película."}
        },
        { // Alejandra Guzmán
            {"¿Quién es su mamá?", "Silvia Pinal", "Verónica Castro", "Angélica María",
             "Su papá es el cantante Enrique Guzmán."},
            {"¿Con qué género se le identifica?", "Rock y pop", "Banda", "Bolero",
             "La llaman la Reina de Corazones."},
            {"¿Cuál de estas canciones es suya?", "Hacer el amor con otro", "Pelo suelto", "Como la flor",
             "Nació en la Ciudad de México en 1968."}
        },
        { // Gloria Trevi
            {"¿En qué ciudad nació?", "Monterrey", "Tijuana", "Mérida",
             "Nació en 1968."},
            {"¿Cuál de estas canciones es suya?", "Pelo suelto", "Mírala, míralo", "Amor prohibido",
             "También compone muchas de sus canciones."},
            {"¿Cuál de estas películas protagonizó?", "Pelo suelto", "Amores perros", "Frida",
             "Se hizo famosa por su estilo rebelde."}
        },
        { // Brad Pitt
            {"¿En qué país nació?", "Estados Unidos", "Inglaterra", "Australia",
             "Nació en Shawnee, Oklahoma, en 1963."},
            {"¿A qué guerrero interpretó en la película Troya?", "Aquiles", "Héctor", "Ulises",
             "También es productor de cine."},
            {"¿Por cuál película ganó el Óscar como actor de reparto?", "Había una vez en Hollywood", "Titanic", "Gladiador",
             "También ganó un Óscar como productor de 12 años de esclavitud."}
        },
        { // Dulce María
            {"¿En qué grupo cantó?", "RBD", "Timbiriche", "OV7",
             "Nació en la Ciudad de México en 1985."},
            {"¿En qué telenovela surgió ese grupo?", "Rebelde", "Clase 406", "Primer amor",
             "Su personaje se llamaba Roberta."},
            {"Además de cantar, ¿qué hace?", "Actúa", "Pilota aviones", "Narra futbol",
             "Trabaja en televisión desde niña."}
        },
        { // Michael Jackson
            {"¿Cómo le llamaban?", "El Rey del Pop", "El Rey del Rock", "El Jefe",
             "Nació en Gary, Indiana, en 1958."},
            {"¿Con qué grupo de hermanos empezó?", "The Jackson 5", "The Osmonds", "Bee Gees",
             "Comenzó a cantar siendo niño."},
            {"¿Cuál de estos discos es suyo?", "Thriller", "Purple Rain", "Like a Virgin",
             "Popularizó el paso de baile llamado moonwalk."}
        },
        { // Vicente Fernández
            {"¿En qué estado nació?", "Jalisco", "Sonora", "Veracruz",
             "Le llamaban el Charro de Huentitán."},
            {"¿Cuál de estas canciones cantaba?", "Volver, volver", "Tatuajes", "Vete ya",
             "También actuó en muchas películas."},
            {"¿Qué música lo hizo famoso?", "Ranchera", "Salsa", "Rock",
             "Su hijo Alejandro también es cantante."}
        },
        { // Pedro Infante
            {"¿En qué ciudad nació?", "Mazatlán", "León", "Toluca",
             "Creció en Guamúchil, Sinaloa."},
            {"¿Cuál de estas películas protagonizó?", "Nosotros los pobres", "Macario", "Los olvidados",
             "Fue una estrella del cine de oro mexicano."},
            {"¿Cuál de estas canciones cantaba?", "Amorcito corazón", "Pelo suelto", "La bikina",
             "Le apasionaba la aviación."}
        },
        { // Ana Gabriel
            {"¿En qué estado nació?", "Sinaloa", "Chiapas", "Coahuila",
             "Nació en 1955."},
            {"¿Cuál de estas canciones es suya?", "Simplemente amigos", "Amor prohibido", "Gavilán o paloma",
             "Canta balada y ranchera."},
            {"Además de cantar, ¿qué hace?", "Compone canciones", "Dirige cine", "Pinta murales",
             "Su voz ronca es inconfundible."}
        },
        { // Elvis Presley
            {"¿Cómo le llamaban?", "El Rey del Rock and Roll", "El Rey del Pop", "El Padrino del Soul",
             "Nació en Tupelo, Misisipi, en 1935."},
            {"¿Cómo se llamaba su casa famosa?", "Graceland", "Neverland", "Paisley Park",
             "Está en Memphis y hoy es museo."},
            {"¿Cuál de estas canciones cantaba?", "Jailhouse Rock", "Billie Jean", "Imagine",
             "También actuó en más de treinta películas."}
        },
        { // Whitney Houston
            {"¿En qué país nació?", "Estados Unidos", "Canadá", "Jamaica",
             "Nació en Newark, Nueva Jersey, en 1963."},
            {"¿En qué película actuó con Kevin Costner?", "El guardaespaldas", "Ghost", "Mujer bonita",
             "Fue su primer gran papel en el cine."},
            {"¿Cuál de estas canciones cantó en esa película?", "I Will Always Love You", "Vogue", "Halo",
             "La escribió Dolly Parton."}
        }
    };

    private LinearLayout pantalla;
    private ToneGenerator tonos;
    private int cantante, nivel, puntos;

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        try {
            tonos = new ToneGenerator(AudioManager.STREAM_MUSIC, 100);
        } catch (RuntimeException e) {
            tonos = null;
        }
        inicio();
    }

    @Override
    protected void onDestroy() {
        if (tonos != null) tonos.release();
        super.onDestroy();
    }

    private void inicio() {
        nuevaPantalla("Voces Famosas, de Karime. Elige un artista.");
        for (int i = 0; i < NOMBRES.length; i++) {
            final int elegido = i;
            boton(NOMBRES[i], v -> {
                cantante = elegido;
                nivel = 0;
                puntos = 0;
                pregunta();
            });
        }
        boton("Buscar actualizaciones", v -> buscarActualizacion());
    }

    private void pregunta() {
        final String[] n = NIVELES[cantante][nivel];
        nuevaPantalla(NOMBRES[cantante] + ". Nivel " + (nivel + 1) + " de 3. " + n[0]);
        // La respuesta correcta cambia de lugar en cada nivel
        String[] opciones = new String[3];
        for (int i = 0; i < 3; i++) opciones[(i + nivel + cantante) % 3] = n[1 + i];
        for (String opcion : opciones) {
            boton(opcion, v -> {
                if (opcion.equals(n[1])) acierto(n[4]);
                else fallo();
            });
        }
        boton("Volver al inicio", v -> inicio());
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
        nuevaPantalla("¡Terminaste! Descubriste " + puntos + " sorpresas de " + NOMBRES[cantante] + ".");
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
