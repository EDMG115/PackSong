package packsong.modelo;

import java.util.List;

/**
 * Bolsa ya empacada, tal como la devuelve el motor de Mercury.
 *
 * <p>El contenido va <b>de abajo hacia arriba</b>: el primer elemento es el
 * producto del fondo y el último el de hasta arriba. El peso y la cantidad
 * no se guardan; se calculan a partir del contenido, igual que en Mercury.</p>
 *
 * @param numero    número de la bolsa, desde 1
 * @param contenido productos de abajo hacia arriba
 */
public record Bolsa(int numero, List<Producto> contenido) {

    public Bolsa {
        contenido = List.copyOf(contenido);
    }

    /** Suma de los pesos de los productos (gramos). */
    public int pesoTotal() {
        return pesoDe(contenido);
    }

    /** Cantidad de productos en la bolsa. */
    public int cantidad() {
        return contenido.size();
    }

    /** Suma de pesos de cualquier lista de productos. */
    public static int pesoDe(List<Producto> productos) {
        int total = 0;
        for (Producto p : productos) {
            total += p.peso();
        }
        return total;
    }
}
