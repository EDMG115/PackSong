package packsong;

import java.io.File;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Comunicación con el motor escrito en Mercury (packsong.exe).
 *
 * Mercury no tiene biblioteca gráfica, así que el motor es un programa de
 * consola. Para cada consulta se ejecuta como proceso hijo: se le escriben
 * términos de Mercury por su entrada estándar y se lee su respuesta por la
 * salida estándar. Esta clase no aplica ninguna regla: solo transporta.
 */
class Motor {

    /** Ejecutable del motor, o null si no se encontró. */
    static File ejecutable = buscar();

    /** Último texto enviado y recibido (se muestra en la ventana de resultado). */
    static String ultimaEntrada = "";
    static String ultimaSalida = "";

    /** Busca packsong.exe en la carpeta actual, en dist y en mercury. */
    static File buscar() {
        String nombre = System.getProperty("os.name").toLowerCase().contains("win")
                ? "packsong.exe" : "packsong";
        for (String carpeta : new String[] {".", "dist", "mercury", "../dist", "../mercury"}) {
            File f = new File(carpeta, nombre);
            if (f.isFile()) {
                return f.getAbsoluteFile();
            }
        }
        return null;
    }

    /**
     * Empacado automático. Envía la capacidad y un producto por línea; el
     * motor responde una línea bolsa(N, [productos]) por cada bolsa.
     *
     * @return cada bolsa como lista de productos, de abajo hacia arriba
     */
    static List<List<Producto>> empacar(int pesoMax, int productosMax, List<Producto> productos)
            throws Exception {
        StringBuilder entrada = new StringBuilder();
        entrada.append("capacidad(").append(pesoMax).append(", ").append(productosMax).append(").\n");
        for (Producto p : productos) {
            entrada.append(p.aTermino()).append(".\n");
        }
        List<List<Producto>> bolsas = new ArrayList<>();
        for (Object termino : consultar(entrada.toString())) {
            Termino bolsa = (Termino) termino;                  // bolsa(N, [...])
            bolsas.add(productos((List<?>) bolsa.args().get(1)));
        }
        return bolsas;
    }

    /**
     * Modo juego: pregunta si el producto puede ir encima de la bolsa.
     *
     * @return null si es válido, o el motivo por el que no se puede
     */
    static String verificar(int pesoMax, int productosMax, Producto producto, List<Producto> bolsa)
            throws Exception {
        StringBuilder lista = new StringBuilder();
        for (Producto p : bolsa) {
            lista.append(lista.length() == 0 ? "" : ", ").append(p.aTermino());
        }
        String entrada = "verificar(capacidad(" + pesoMax + ", " + productosMax + "), "
                + producto.aTermino() + ", [" + lista + "]).\n";
        Termino respuesta = (Termino) consultar(entrada).get(0);
        if (respuesta.nombre().equals("valido")) {
            return null;
        }
        return (String) respuesta.args().get(0);              // invalido("motivo")
    }

    /** Ejecuta el motor con la entrada dada y devuelve los términos que contestó. */
    private static List<Object> consultar(String entrada) throws Exception {
        if (ejecutable == null) {
            throw new Exception("No se encontró el motor de Mercury (packsong.exe).\n"
                    + "Compílalo en la carpeta mercury con: mmc --make --linkage static packsong");
        }
        Process proceso = new ProcessBuilder(ejecutable.getPath()).redirectErrorStream(true).start();
        try (OutputStream os = proceso.getOutputStream()) {
            os.write(entrada.getBytes(StandardCharsets.UTF_8));
        }
        String salida = new String(proceso.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        proceso.waitFor();
        ultimaEntrada = entrada;
        ultimaSalida = salida;

        List<Object> terminos;
        try {
            terminos = new Lector(salida).leerTodos();
        } catch (RuntimeException e) {
            throw new Exception("Respuesta no válida del motor:\n" + salida);
        }
        if (terminos.isEmpty()) {
            throw new Exception("El motor no respondió.");
        }
        Termino primero = (Termino) terminos.get(0);
        if (primero.nombre().equals("error")) {               // error("motivo")
            throw new Exception((String) primero.args().get(0));
        }
        return terminos;
    }

    /** Convierte una lista de términos producto/4 en objetos Producto. */
    private static List<Producto> productos(List<?> terminos) {
        List<Producto> lista = new ArrayList<>();
        for (Object o : terminos) {
            List<Object> a = ((Termino) o).args();
            lista.add(new Producto((String) a.get(0),
                    Producto.Categoria.desdeAtomo(((Termino) a.get(1)).nombre()),
                    (Integer) a.get(2),
                    ((Termino) a.get(3)).nombre().equals("si")));
        }
        return lista;
    }

    // ------------------------------------------------------------------

    /**
     * Término compuesto de Mercury: nombre(args). Un átomo como valido es un
     * término sin argumentos. Los argumentos pueden ser Termino, String,
     * Integer o List.
     */
    record Termino(String nombre, List<Object> args) {
    }

    /**
     * Lector mínimo de la sintaxis de términos de Mercury (lo que produce
     * io.write): átomos, estructuras, cadenas, enteros y listas, cada
     * término terminado en punto.
     */
    private static class Lector {
        private final String s;
        private int i;

        Lector(String s) {
            this.s = s;
        }

        List<Object> leerTodos() {
            List<Object> terminos = new ArrayList<>();
            saltarEspacios();
            while (i < s.length()) {
                terminos.add(termino());
                saltarEspacios();
                esperar('.');
                saltarEspacios();
            }
            return terminos;
        }

        private Object termino() {
            saltarEspacios();
            char c = s.charAt(i);
            if (c == '"') {
                return cadena();
            }
            if (c == '[') {
                i++;
                List<Object> lista = new ArrayList<>();
                saltarEspacios();
                if (s.charAt(i) != ']') {
                    lista.add(termino());
                    saltarEspacios();
                    while (s.charAt(i) == ',') {
                        i++;
                        lista.add(termino());
                        saltarEspacios();
                    }
                }
                esperar(']');
                return lista;
            }
            int inicio = i;
            if (c == '-' || Character.isDigit(c)) {
                i++;
                while (i < s.length() && Character.isDigit(s.charAt(i))) {
                    i++;
                }
                return Integer.parseInt(s.substring(inicio, i));
            }
            while (i < s.length() && (Character.isLetterOrDigit(s.charAt(i)) || s.charAt(i) == '_')) {
                i++;
            }
            if (inicio == i) {
                throw new IllegalArgumentException("carácter inesperado: " + c);
            }
            Termino t = new Termino(s.substring(inicio, i), new ArrayList<>());
            if (i < s.length() && s.charAt(i) == '(') {
                i++;
                t.args().add(termino());
                saltarEspacios();
                while (s.charAt(i) == ',') {
                    i++;
                    t.args().add(termino());
                    saltarEspacios();
                }
                esperar(')');
            }
            return t;
        }

        /** Cadena entre comillas; resuelve \" \\ \n y los escapes numéricos \NNN\ y \xHH\. */
        private String cadena() {
            i++;
            StringBuilder b = new StringBuilder();
            while (s.charAt(i) != '"') {
                char c = s.charAt(i++);
                if (c != '\\') {
                    b.append(c);
                    continue;
                }
                char e = s.charAt(i++);
                if (e == 'n') {
                    b.append('\n');
                } else if (e == 'x' || Character.isDigit(e)) {
                    int inicio = e == 'x' ? i : i - 1;
                    int fin = s.indexOf('\\', inicio);
                    b.appendCodePoint(Integer.parseInt(s.substring(inicio, fin), e == 'x' ? 16 : 8));
                    i = fin + 1;
                } else {
                    b.append(e);
                }
            }
            i++;
            return b.toString();
        }

        private void saltarEspacios() {
            while (i < s.length() && Character.isWhitespace(s.charAt(i))) {
                i++;
            }
        }

        private void esperar(char c) {
            if (i >= s.length() || s.charAt(i) != c) {
                throw new IllegalArgumentException("se esperaba " + c);
            }
            i++;
        }
    }
}
