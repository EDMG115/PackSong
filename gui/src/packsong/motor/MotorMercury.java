package packsong.motor;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.prefs.Preferences;
import packsong.modelo.Bolsa;
import packsong.modelo.Capacidad;
import packsong.modelo.Producto;

/**
 * Puente entre la interfaz de Java y el motor lógico escrito en Mercury.
 *
 * <p>Mercury no tiene biblioteca de interfaces gráficas, así que el motor es
 * un ejecutable de consola independiente ({@code packsong.exe}). Cada
 * consulta sigue estos pasos:</p>
 * <ol>
 *   <li>Se inicia el ejecutable como proceso hijo con {@link ProcessBuilder}.</li>
 *   <li>Se escribe la consulta en su entrada estándar como términos de
 *       Mercury terminados en punto, y se cierra la entrada.</li>
 *   <li>Se lee su salida estándar y se convierte con
 *       {@link LectorTerminos} y {@link Traductor}.</li>
 * </ol>
 *
 * <p>Las reglas de empacado viven <b>solo</b> en Mercury; esta clase no
 * decide nada, únicamente traduce y transporta.</p>
 */
public final class MotorMercury {

    /** Nombre del ejecutable que genera {@code mmc --make packsong}. */
    private static final String NOMBRE_EJECUTABLE =
            System.getProperty("os.name", "").toLowerCase().contains("win")
                    ? "packsong.exe" : "packsong";

    /** Tiempo máximo que se espera al motor en cada consulta. */
    private static final long TIEMPO_MAXIMO_SEGUNDOS = 15;

    /** Clave en las preferencias del usuario para recordar la ubicación. */
    private static final String PREF_RUTA = "rutaMotor";

    private volatile Path ejecutable;
    private final List<Intercambio> bitacora = new CopyOnWriteArrayList<>();
    private final List<Consumer<Intercambio>> oyentes = new CopyOnWriteArrayList<>();

    public MotorMercury(Path ejecutable) {
        this.ejecutable = ejecutable;
    }

    // ================================================================
    // Consultas
    // ================================================================

    /** Resultado del empacado automático y el intercambio que lo produjo. */
    public record Empacado(List<Bolsa> bolsas, Intercambio intercambio) {
    }

    /**
     * Empacado automático. Envía:
     * <pre>
     * capacidad(3000, 6).
     * producto("Cloro 1 L", limpieza, 1100, no).
     * ...
     * </pre>
     * y espera una línea {@code bolsa(N, [...]).} por bolsa, o una línea
     * {@code error("...").}
     *
     * @throws MotorException si el motor reporta un error o falla
     */
    public Empacado empacar(Capacidad capacidad, List<Producto> productos) throws MotorException {
        StringBuilder entrada = new StringBuilder();
        entrada.append(capacidad.aTermino()).append(".\n");
        for (Producto p : productos) {
            entrada.append(p.aTermino()).append(".\n");
        }
        Intercambio intercambio = ejecutar("empacar", entrada.toString());

        List<Bolsa> bolsas = new ArrayList<>();
        for (Termino t : leerRespuesta(intercambio)) {
            lanzarSiEsError(t);
            bolsas.add(Traductor.bolsa(t));
        }
        if (bolsas.isEmpty()) {
            throw new MotorException("El motor no devolvió ninguna bolsa.");
        }
        return new Empacado(List.copyOf(bolsas), intercambio);
    }

    /**
     * Comprobación de un movimiento del modo juego. Envía un único término:
     * <pre>
     * verificar(capacidad(3000, 6), producto(...), [contenido de abajo a arriba]).
     * </pre>
     * y espera {@code valido.} o {@code invalido("motivo").}
     *
     * @throws MotorException si el motor reporta un error o falla
     */
    public Veredicto verificar(Capacidad capacidad, Producto producto, List<Producto> contenido)
            throws MotorException {
        StringBuilder entrada = new StringBuilder("verificar(")
                .append(capacidad.aTermino()).append(",\n          ")
                .append(producto.aTermino()).append(",\n          [");
        for (int i = 0; i < contenido.size(); i++) {
            if (i > 0) {
                entrada.append(",\n           ");
            }
            entrada.append(contenido.get(i).aTermino());
        }
        entrada.append("]).\n");
        Intercambio intercambio = ejecutar("verificar", entrada.toString());

        List<Termino> respuesta = leerRespuesta(intercambio);
        Termino t = respuesta.get(0);
        lanzarSiEsError(t);
        if (t instanceof Termino.Compuesto c && c.es("valido", 0)) {
            return Veredicto.VALIDO;
        }
        if (t instanceof Termino.Compuesto c && c.es("invalido", 1)) {
            return Veredicto.invalido(Traductor.cadena(c.arg(0)));
        }
        throw new MotorException("Respuesta inesperada del motor: " + t);
    }

    // ================================================================
    // Ejecución del proceso
    // ================================================================

    private Intercambio ejecutar(String tipo, String entrada) throws MotorException {
        Path exe = ejecutable;
        if (exe == null || !Files.isRegularFile(exe)) {
            throw new MotorException("No se encontró el motor de Mercury (" + NOMBRE_EJECUTABLE
                    + "). Compílalo con «mmc --make packsong» en la carpeta mercury "
                    + "o indica su ubicación en el menú Ayuda → Ubicar motor de Mercury…");
        }
        long inicio = System.nanoTime();
        ProcessBuilder pb = new ProcessBuilder(exe.toString());
        pb.directory(exe.toAbsolutePath().getParent().toFile());
        prepararEntorno(pb.environment(), exe);

        Process proceso;
        try {
            proceso = pb.start();
        } catch (IOException e) {
            throw new MotorException("No se pudo iniciar el motor " + exe + ": " + e.getMessage(), e);
        }

        // La salida y los errores se leen en hilos aparte para que el
        // proceso nunca se bloquee por tener lleno su búfer de salida.
        CompletableFuture<String> salida = leerEnSegundoPlano(proceso.getInputStream());
        CompletableFuture<String> errores = leerEnSegundoPlano(proceso.getErrorStream());

        try (OutputStream os = proceso.getOutputStream()) {
            os.write(entrada.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            // El motor cerró su entrada antes de tiempo; el motivo real
            // aparecerá en su salida de errores.
        }

        try {
            if (!proceso.waitFor(TIEMPO_MAXIMO_SEGUNDOS, TimeUnit.SECONDS)) {
                proceso.destroyForcibly();
                throw new MotorException("El motor tardó más de " + TIEMPO_MAXIMO_SEGUNDOS
                        + " s en responder y se detuvo.");
            }
            String textoSalida = salida.get(5, TimeUnit.SECONDS);
            String textoErrores = errores.get(5, TimeUnit.SECONDS);
            long ms = (System.nanoTime() - inicio) / 1_000_000;
            Intercambio intercambio = new Intercambio(LocalTime.now(), tipo, entrada,
                    textoSalida, textoErrores, ms);
            registrar(intercambio);

            if (proceso.exitValue() != 0 && textoSalida.isBlank()) {
                throw new MotorException("El motor terminó con código " + proceso.exitValue()
                        + (textoErrores.isBlank() ? "." : ":\n" + textoErrores.strip())
                        + codigoWindows(proceso.exitValue()));
            }
            return intercambio;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            proceso.destroyForcibly();
            throw new MotorException("Se interrumpió la consulta al motor.", e);
        } catch (ExecutionException | java.util.concurrent.TimeoutException e) {
            throw new MotorException("No se pudo leer la respuesta del motor.", e);
        }
    }

    private static List<Termino> leerRespuesta(Intercambio intercambio) throws MotorException {
        List<Termino> terminos = LectorTerminos.leerTodos(intercambio.salida());
        if (terminos.isEmpty()) {
            String detalle = intercambio.errores().isBlank() ? "" : "\n" + intercambio.errores().strip();
            throw new MotorException("El motor no escribió ninguna respuesta." + detalle);
        }
        return terminos;
    }

    /** Si el término es {@code error("...")}, lo convierte en excepción. */
    private static void lanzarSiEsError(Termino t) throws MotorException {
        if (t instanceof Termino.Compuesto c && c.es("error", 1)) {
            throw new MotorException(Traductor.cadena(c.arg(0)), true, null);
        }
    }

    private static CompletableFuture<String> leerEnSegundoPlano(InputStream is) {
        return CompletableFuture.supplyAsync(() -> {
            try (is; ByteArrayOutputStream buf = new ByteArrayOutputStream()) {
                is.transferTo(buf);
                return buf.toString(StandardCharsets.UTF_8);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
    }

    /**
     * Los ejecutables de Mercury compilados con MSYS2 necesitan DLL como
     * {@code libwinpthread-1.dll}. Si existe la carpeta {@code bin} de MSYS2
     * (UCRT64), se agrega al PATH del proceso hijo para que las encuentre.
     */
    private static void prepararEntorno(Map<String, String> env, Path exe) {
        List<String> extra = new ArrayList<>();
        Path dirExe = exe.toAbsolutePath().getParent();
        if (dirExe != null) {
            extra.add(dirExe.toString());
        }
        for (String dir : new String[] {"C:\\msys64\\ucrt64\\bin", "C:\\msys64\\mingw64\\bin"}) {
            if (Files.isDirectory(Paths.get(dir))) {
                extra.add(dir);
            }
        }
        // En Windows la variable suele llamarse "Path"; se busca sin
        // distinguir mayúsculas para no crear una segunda variable.
        String clave = "PATH";
        for (String k : env.keySet()) {
            if (k.equalsIgnoreCase("PATH")) {
                clave = k;
                break;
            }
        }
        String path = env.getOrDefault(clave, "");
        env.put(clave, String.join(File.pathSeparator, extra)
                + (path.isEmpty() ? "" : File.pathSeparator + path));
    }

    private static String codigoWindows(int codigo) {
        // 0xC0000135 = STATUS_DLL_NOT_FOUND
        if (codigo == 0xC0000135) {
            return "\n\nFalta una DLL de MSYS2 (por ejemplo libwinpthread-1.dll). "
                    + "Agrega C:\\msys64\\ucrt64\\bin al PATH o compila el motor con "
                    + "«mmc --make --linkage static packsong».";
        }
        return "";
    }

    // ================================================================
    // Bitácora
    // ================================================================

    private void registrar(Intercambio intercambio) {
        bitacora.add(intercambio);
        for (Consumer<Intercambio> oyente : oyentes) {
            oyente.accept(intercambio);
        }
    }

    /** Todas las consultas hechas en esta sesión, de la más antigua a la más reciente. */
    public List<Intercambio> bitacora() {
        return List.copyOf(bitacora);
    }

    public void limpiarBitacora() {
        bitacora.clear();
    }

    /** El oyente se llama (en un hilo cualquiera) después de cada consulta. */
    public void agregarOyente(Consumer<Intercambio> oyente) {
        oyentes.add(oyente);
    }

    public void quitarOyente(Consumer<Intercambio> oyente) {
        oyentes.remove(oyente);
    }

    // ================================================================
    // Ubicación del ejecutable
    // ================================================================

    public Path ejecutable() {
        return ejecutable;
    }

    public boolean disponible() {
        Path exe = ejecutable;
        return exe != null && Files.isRegularFile(exe);
    }

    /** Cambia el ejecutable y lo recuerda para la próxima vez. */
    public void cambiarEjecutable(Path nuevo) {
        this.ejecutable = nuevo;
        try {
            Preferences.userNodeForPackage(MotorMercury.class).put(PREF_RUTA, nuevo.toString());
        } catch (RuntimeException ignorada) {
            // Si no se pueden guardar preferencias, solo dura esta sesión.
        }
    }

    public static String nombreEjecutable() {
        return NOMBRE_EJECUTABLE;
    }

    /**
     * Busca el ejecutable del motor. Orden de búsqueda:
     * <ol>
     *   <li>propiedad del sistema {@code packsong.motor} ({@code java -Dpacksong.motor=...});</li>
     *   <li>variable de entorno {@code PACKSONG_MOTOR};</li>
     *   <li>ruta recordada en las preferencias del usuario;</li>
     *   <li>junto al JAR, en {@code ../mercury} respecto al JAR, y en
     *       {@code dist} o {@code mercury} respecto a la carpeta actual.</li>
     * </ol>
     *
     * @return la ruta encontrada, o {@code null} si no hay ninguna
     */
    public static Path localizar() {
        Set<Path> candidatos = new LinkedHashSet<>();
        agregar(candidatos, System.getProperty("packsong.motor"));
        agregar(candidatos, System.getenv("PACKSONG_MOTOR"));
        try {
            agregar(candidatos, Preferences.userNodeForPackage(MotorMercury.class).get(PREF_RUTA, null));
        } catch (RuntimeException ignorada) {
            // Sin preferencias disponibles.
        }
        Path dirJar = carpetaDelPrograma();
        if (dirJar != null) {
            candidatos.add(dirJar.resolve(NOMBRE_EJECUTABLE));
            candidatos.add(dirJar.resolve("../mercury").resolve(NOMBRE_EJECUTABLE).normalize());
            candidatos.add(dirJar.resolve("../dist").resolve(NOMBRE_EJECUTABLE).normalize());
            candidatos.add(dirJar.resolve("../../mercury").resolve(NOMBRE_EJECUTABLE).normalize());
            candidatos.add(dirJar.resolve("../../dist").resolve(NOMBRE_EJECUTABLE).normalize());
        }
        Path actual = Paths.get("").toAbsolutePath();
        candidatos.add(actual.resolve("dist").resolve(NOMBRE_EJECUTABLE));
        candidatos.add(actual.resolve("mercury").resolve(NOMBRE_EJECUTABLE));
        candidatos.add(actual.resolve("../dist").resolve(NOMBRE_EJECUTABLE).normalize());
        candidatos.add(actual.resolve("../mercury").resolve(NOMBRE_EJECUTABLE).normalize());

        for (Path p : candidatos) {
            if (Files.isRegularFile(p)) {
                return p.toAbsolutePath();
            }
        }
        return null;
    }

    private static void agregar(Set<Path> candidatos, String ruta) {
        if (ruta != null && !ruta.isBlank()) {
            try {
                candidatos.add(Paths.get(ruta.strip()));
            } catch (RuntimeException ignorada) {
                // Ruta mal escrita: se ignora.
            }
        }
    }

    /** Carpeta del JAR (o de las clases, si se ejecuta sin empaquetar). */
    private static Path carpetaDelPrograma() {
        try {
            Path ubicacion = Paths.get(MotorMercury.class.getProtectionDomain()
                    .getCodeSource().getLocation().toURI());
            return Files.isDirectory(ubicacion) ? ubicacion : ubicacion.getParent();
        } catch (URISyntaxException | RuntimeException e) {
            return null;
        }
    }
}
