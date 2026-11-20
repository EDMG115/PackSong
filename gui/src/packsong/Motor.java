package packsong;

import java.io.File;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/*
 * Comunicación con el motor de Mercury (packsong.exe).
 * Mercury no tiene biblioteca gráfica, así que el motor es un programa de
 * consola: para cada consulta se ejecuta como proceso, se le escriben
 * términos de Mercury por su entrada estándar y se lee su respuesta por la
 * salida estándar.
 */
class Motor {

    // Ejecutable del motor, o null si no se encontró.
    static File ejecutable = buscar();

    // Último texto enviado y recibido, se muestra en la ventana de resultado.
    static String ultimaEntrada = "";
    static String ultimaSalida = "";

    // Busca packsong.exe en la carpeta actual, en dist y en mercury.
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

    // Empacado automático: envía la capacidad y un producto por línea, y regresa las bolsas.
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

    // Modo juego: regresa null si el producto puede ir en la bolsa, o el motivo si no.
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

    // Ejecuta el motor con la entrada dada y regresa los términos que contestó.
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

    // Convierte una lista de términos producto(...) en objetos Producto.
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

    // Término de Mercury: un nombre con sus argumentos, que pueden ser términos, textos, números o listas.
    record Termino(String nombre, List<Object> args) {
    }

    // Lee el texto que responde Mercury y lo convierte en términos.
    private static class Lector {
        private final String s;
        private int i;

        Lector(String s) {
            this.s = s;
        }

        // Lee todos los términos, cada uno termina en punto.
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

        // Lee un término: un texto, una lista, un número o un nombre con argumentos.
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

        // Lee un texto entre comillas y resuelve los caracteres escapados.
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

        // Se salta espacios y saltos de línea.
        private void saltarEspacios() {
            while (i < s.length() && Character.isWhitespace(s.charAt(i))) {
                i++;
            }
        }

        // Revisa que siga el carácter esperado, si no, la respuesta está mal escrita.
        private void esperar(char c) {
            if (i >= s.length() || s.charAt(i) != c) {
                throw new IllegalArgumentException("se esperaba " + c);
            }
            i++;
        }
    }
}
