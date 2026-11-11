package packsong.modelo;

/**
 * Límites de una bolsa (tabla 3 de la documentación técnica). Todas las
 * bolsas de una compra comparten la misma capacidad.
 *
 * <p>Equivale al tipo de Mercury
 * {@code capacidad(peso_max :: int, productos_max :: int)}.</p>
 *
 * @param pesoMax      peso máximo en gramos (regla R6)
 * @param productosMax cantidad máxima de productos (regla R7)
 */
public record Capacidad(int pesoMax, int productosMax) {

    /** Valores propuestos por omisión: 3000 g y 6 productos. */
    public static final Capacidad POR_OMISION = new Capacidad(3000, 6);

    public Capacidad {
        if (pesoMax <= 0 || productosMax <= 0) {
            throw new IllegalArgumentException("La capacidad de la bolsa debe ser mayor que cero.");
        }
    }

    /** Término de Mercury sin punto final: {@code capacidad(3000, 6)}. */
    public String aTermino() {
        return "capacidad(" + pesoMax + ", " + productosMax + ")";
    }

    @Override
    public String toString() {
        return pesoMax + " g, máx. " + productosMax + " productos";
    }
}
