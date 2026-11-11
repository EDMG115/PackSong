package packsong.modelo;

import java.util.Objects;

/**
 * Producto de la compra (tabla 1 de la documentación técnica).
 *
 * <p>Es el equivalente en Java del tipo {@code producto} de Mercury:</p>
 * <pre>
 * :- type producto ---&gt; producto(nombre :: string, categoria :: categoria,
 *                                 peso :: int, fragil :: fragil).
 * </pre>
 *
 * @param nombre    nombre con el que se identifica (no vacío)
 * @param categoria una de las seis categorías
 * @param peso      peso en gramos (mayor que cero)
 * @param fragil    {@code true} si se daña con peso encima
 */
public record Producto(String nombre, Categoria categoria, int peso, boolean fragil) {

    /** Longitud máxima del nombre, para que quepa en las vistas. */
    public static final int LONGITUD_MAXIMA_NOMBRE = 40;

    public Producto {
        Objects.requireNonNull(nombre, "nombre");
        Objects.requireNonNull(categoria, "categoria");
        nombre = nombre.strip();
        if (nombre.isEmpty()) {
            throw new IllegalArgumentException("El nombre del producto no puede ir vacío.");
        }
        if (peso <= 0) {
            throw new IllegalArgumentException("El peso debe ser un entero mayor que cero.");
        }
    }

    /**
     * Escribe el producto como término de Mercury, sin el punto final.
     * Ejemplo: {@code producto("Huevos (12)", abarrotes, 700, si)}.
     */
    public String aTermino() {
        return "producto(" + cadenaMercury(nombre) + ", " + categoria.atomo() + ", "
                + peso + ", " + (fragil ? "si" : "no") + ")";
    }

    /** Texto corto para listas y mensajes: "Huevos (12) — 700 g". */
    public String descripcionCorta() {
        return nombre + " — " + peso + " g";
    }

    /**
     * Convierte un texto de Java en una cadena literal de Mercury: la encierra
     * entre comillas dobles y escapa la diagonal invertida, las comillas y los
     * caracteres de control, para que {@code io.read} la lea sin errores.
     */
    public static String cadenaMercury(String texto) {
        StringBuilder sb = new StringBuilder(texto.length() + 2);
        sb.append('"');
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            switch (c) {
                case '\\' -> sb.append("\\\\");
                case '"' -> sb.append("\\\"");
                case '\n' -> sb.append("\\n");
                case '\t' -> sb.append("\\t");
                case '\r' -> sb.append("\\r");
                default -> {
                    if (c < 0x20) {
                        sb.append(' ');
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.append('"').toString();
    }
}
