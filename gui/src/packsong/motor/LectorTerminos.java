package packsong.motor;

import java.util.ArrayList;
import java.util.List;

/**
 * Analizador (descendente recursivo) de términos escritos con la sintaxis de
 * Mercury, terminados en punto. Sirve para leer lo que el motor escribe con
 * {@code io.write} y también los archivos de compra guardados por la
 * interfaz.
 *
 * <p>Gramática que acepta (subconjunto de la sintaxis de términos de
 * Mercury):</p>
 * <pre>
 * secuencia ::= { termino "." }
 * termino   ::= ENTERO | CADENA | lista | atomo [ "(" termino { "," termino } ")" ]
 * lista     ::= "[" [ termino { "," termino } ] "]"
 * atomo     ::= identificador en minúscula | 'átomo entre comillas simples'
 * </pre>
 *
 * <p>Se ignoran los espacios y los comentarios de línea que empiezan con
 * {@code %}. Las cadenas admiten los escapes de Mercury, incluidos los
 * numéricos {@code \NNN\} (octal) y {@code \xHH\} (hexadecimal).</p>
 */
public final class LectorTerminos {

    private final String texto;
    private int pos;

    private LectorTerminos(String texto) {
        this.texto = texto;
    }

    /**
     * Lee todos los términos del texto.
     *
     * @throws MotorException si el texto no respeta la sintaxis
     */
    public static List<Termino> leerTodos(String texto) throws MotorException {
        LectorTerminos lector = new LectorTerminos(texto);
        List<Termino> terminos = new ArrayList<>();
        lector.saltarEspacios();
        while (!lector.fin()) {
            terminos.add(lector.termino());
            lector.saltarEspacios();
            lector.esperar('.');
            lector.saltarEspacios();
        }
        return terminos;
    }

    // ------------------------------------------------------------------

    private Termino termino() throws MotorException {
        saltarEspacios();
        if (fin()) {
            throw error("se esperaba un término y terminó el texto");
        }
        char c = actual();
        if (c == '"') {
            return new Termino.Cadena(cadena('"'));
        }
        if (c == '[') {
            return lista();
        }
        if (Character.isDigit(c) || (c == '-' && pos + 1 < texto.length()
                && Character.isDigit(texto.charAt(pos + 1)))) {
            return entero();
        }
        String nombre;
        if (c == '\'') {
            nombre = cadena('\'');
        } else if (Character.isLetter(c) && Character.isLowerCase(c)) {
            nombre = identificador();
        } else {
            throw error("carácter inesperado '" + c + "'");
        }
        List<Termino> args = new ArrayList<>();
        if (!fin() && actual() == '(') {
            pos++;
            args.add(termino());
            saltarEspacios();
            while (!fin() && actual() == ',') {
                pos++;
                args.add(termino());
                saltarEspacios();
            }
            esperar(')');
        }
        return new Termino.Compuesto(nombre, args);
    }

    private Termino lista() throws MotorException {
        esperar('[');
        List<Termino> elementos = new ArrayList<>();
        saltarEspacios();
        if (!fin() && actual() == ']') {
            pos++;
            return new Termino.Lista(elementos);
        }
        elementos.add(termino());
        saltarEspacios();
        while (!fin() && actual() == ',') {
            pos++;
            elementos.add(termino());
            saltarEspacios();
        }
        esperar(']');
        return new Termino.Lista(elementos);
    }

    private Termino entero() throws MotorException {
        int inicio = pos;
        if (actual() == '-') {
            pos++;
        }
        while (!fin() && (Character.isDigit(actual()) || actual() == '_')) {
            pos++;
        }
        String digitos = texto.substring(inicio, pos).replace("_", "");
        try {
            return new Termino.Entero(Long.parseLong(digitos));
        } catch (NumberFormatException e) {
            throw error("número inválido: " + digitos);
        }
    }

    private String identificador() {
        int inicio = pos;
        while (!fin() && (Character.isLetterOrDigit(actual()) || actual() == '_')) {
            pos++;
        }
        return texto.substring(inicio, pos);
    }

    /** Lee un texto delimitado por {@code comilla}, resolviendo escapes. */
    private String cadena(char comilla) throws MotorException {
        esperar(comilla);
        StringBuilder sb = new StringBuilder();
        while (true) {
            if (fin()) {
                throw error("cadena sin cerrar");
            }
            char c = texto.charAt(pos++);
            if (c == comilla) {
                // En Mercury, dos comillas seguidas representan una comilla.
                if (!fin() && actual() == comilla) {
                    sb.append(comilla);
                    pos++;
                    continue;
                }
                return sb.toString();
            }
            if (c != '\\') {
                sb.append(c);
                continue;
            }
            if (fin()) {
                throw error("escape incompleto");
            }
            char e = texto.charAt(pos++);
            switch (e) {
                case 'n' -> sb.append('\n');
                case 't' -> sb.append('\t');
                case 'r' -> sb.append('\r');
                case 'a' -> sb.append('\u0007');
                case 'b' -> sb.append('\b');
                case 'f' -> sb.append('\f');
                case 'v' -> sb.append('\u000B');
                case '\\', '"', '\'', '`' -> sb.append(e);
                case '\n' -> { /* continuación de línea */ }
                case 'x' -> sb.appendCodePoint(escapeNumerico(16));
                default -> {
                    if (e >= '0' && e <= '7') {
                        pos--;
                        sb.appendCodePoint(escapeNumerico(8));
                    } else {
                        throw error("escape desconocido \\" + e);
                    }
                }
            }
        }
    }

    /** Lee los dígitos de un escape numérico hasta la diagonal de cierre. */
    private int escapeNumerico(int base) throws MotorException {
        int inicio = pos;
        while (!fin() && actual() != '\\') {
            pos++;
        }
        if (fin()) {
            throw error("escape numérico sin cerrar");
        }
        String digitos = texto.substring(inicio, pos);
        pos++; // diagonal de cierre
        try {
            return Integer.parseInt(digitos, base);
        } catch (NumberFormatException ex) {
            throw error("escape numérico inválido: " + digitos);
        }
    }

    // ------------------------------------------------------------------

    private void saltarEspacios() {
        while (!fin()) {
            char c = actual();
            if (Character.isWhitespace(c)) {
                pos++;
            } else if (c == '%') {
                while (!fin() && actual() != '\n') {
                    pos++;
                }
            } else {
                return;
            }
        }
    }

    private void esperar(char c) throws MotorException {
        if (fin() || actual() != c) {
            throw error("se esperaba '" + c + "'");
        }
        pos++;
    }

    private boolean fin() {
        return pos >= texto.length();
    }

    private char actual() {
        return texto.charAt(pos);
    }

    private MotorException error(String detalle) {
        int linea = 1;
        for (int i = 0; i < Math.min(pos, texto.length()); i++) {
            if (texto.charAt(i) == '\n') {
                linea++;
            }
        }
        return new MotorException("Texto mal formado (línea " + linea + "): " + detalle + ".");
    }
}
