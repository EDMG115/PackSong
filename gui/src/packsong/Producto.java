package packsong;

import java.awt.Color;

/**
 * Producto de la compra. Es el equivalente en Java del tipo de Mercury
 * producto(nombre, categoria, peso, fragil) definido en tipos.m.
 */
public record Producto(String nombre, Categoria categoria, int peso, boolean fragil) {

    /**
     * Las seis categorías. El átomo debe coincidir con el constructor del
     * tipo categoria en Mercury; el color se usa en tablas y dibujos.
     */
    public enum Categoria {
        LIMPIEZA("limpieza", "Limpieza", 0x2F6DB5),
        COMIDA_LISTA("comida_lista", "Comida lista", 0xC77D12),
        FRUTAS_VERDURAS("frutas_verduras", "Frutas y verduras", 0x3E8E3A),
        CARNES_CRUDAS("carnes_crudas", "Carnes crudas", 0xB23A3A),
        FRIOS("frios", "Fríos", 0x1C8C9E),
        ABARROTES("abarrotes", "Abarrotes", 0x8A6440);

        final String atomo;
        final String nombre;
        final Color color;

        Categoria(String atomo, String nombre, int rgb) {
            this.atomo = atomo;
            this.nombre = nombre;
            this.color = new Color(rgb);
        }

        /** Versión clara del color, para fondos. */
        Color claro() {
            return new Color((color.getRed() + 4 * 255) / 5, (color.getGreen() + 4 * 255) / 5,
                    (color.getBlue() + 4 * 255) / 5);
        }

        static Categoria desdeAtomo(String atomo) {
            for (Categoria c : values()) {
                if (c.atomo.equals(atomo)) {
                    return c;
                }
            }
            throw new IllegalArgumentException("Categoría desconocida: " + atomo);
        }

        @Override
        public String toString() {
            return nombre;
        }
    }

    /**
     * Escribe el producto como término de Mercury, por ejemplo
     * producto("Huevos (12)", abarrotes, 700, si). Las comillas y diagonales
     * del nombre se escapan para que io.read las lea bien.
     */
    String aTermino() {
        String texto = nombre.replace("\\", "\\\\").replace("\"", "\\\"");
        return "producto(\"" + texto + "\", " + categoria.atomo + ", " + peso + ", "
                + (fragil ? "si" : "no") + ")";
    }
}
