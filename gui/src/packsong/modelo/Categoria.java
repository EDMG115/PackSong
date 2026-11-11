package packsong.modelo;

/**
 * Las seis categorías de producto (tabla 2 de la documentación técnica).
 *
 * <p>Cada constante guarda el <b>átomo</b> con el que se escribe en Mercury
 * (por ejemplo {@code frutas_verduras}) y el nombre que se muestra al
 * usuario. El átomo debe coincidir exactamente con el constructor del tipo
 * {@code categoria} del módulo {@code tipos.m}; si no coincide, el motor
 * rechaza la consulta.</p>
 */
public enum Categoria {

    LIMPIEZA("limpieza", "Limpieza"),
    COMIDA_LISTA("comida_lista", "Comida lista"),
    FRUTAS_VERDURAS("frutas_verduras", "Frutas y verduras"),
    CARNES_CRUDAS("carnes_crudas", "Carnes crudas"),
    FRIOS("frios", "Fríos"),
    ABARROTES("abarrotes", "Abarrotes");

    private final String atomo;
    private final String nombre;

    Categoria(String atomo, String nombre) {
        this.atomo = atomo;
        this.nombre = nombre;
    }

    /** Átomo de Mercury que representa la categoría. */
    public String atomo() {
        return atomo;
    }

    /** Nombre legible para la interfaz. */
    public String nombre() {
        return nombre;
    }

    /** Busca la categoría que corresponde a un átomo de Mercury. */
    public static Categoria desdeAtomo(String atomo) {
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
