package packsong.motor;

/**
 * Respuesta del motor a una consulta {@code verificar} del modo juego.
 *
 * @param valido {@code true} si el producto puede ir en la bolsa
 * @param motivo regla que no se cumplió (solo cuando no es válido)
 */
public record Veredicto(boolean valido, String motivo) {

    public static final Veredicto VALIDO = new Veredicto(true, "");

    public static Veredicto invalido(String motivo) {
        return new Veredicto(false, motivo);
    }
}
