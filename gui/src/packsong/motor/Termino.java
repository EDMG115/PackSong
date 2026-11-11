package packsong.motor;

import java.util.List;

/**
 * Término de Mercury ya leído desde texto. Solo se modelan las formas que
 * aparecen en el protocolo entre la interfaz y el motor:
 *
 * <ul>
 *   <li>{@link Compuesto}: un nombre con argumentos, como
 *       {@code bolsa(1, [...])}; un átomo como {@code valido} es un
 *       compuesto sin argumentos.</li>
 *   <li>{@link Cadena}: texto entre comillas dobles.</li>
 *   <li>{@link Entero}: número entero.</li>
 *   <li>{@link Lista}: lista entre corchetes.</li>
 * </ul>
 */
public sealed interface Termino {

    /** Nombre con argumentos; con cero argumentos es un átomo. */
    record Compuesto(String functor, List<Termino> argumentos) implements Termino {
        public Compuesto {
            argumentos = List.copyOf(argumentos);
        }

        /** ¿Tiene este nombre y esta cantidad de argumentos? (nombre/aridad) */
        public boolean es(String nombre, int aridad) {
            return functor.equals(nombre) && argumentos.size() == aridad;
        }

        public Termino arg(int i) {
            return argumentos.get(i);
        }

        @Override
        public String toString() {
            if (argumentos.isEmpty()) {
                return functor;
            }
            StringBuilder sb = new StringBuilder(functor).append('(');
            for (int i = 0; i < argumentos.size(); i++) {
                if (i > 0) {
                    sb.append(", ");
                }
                sb.append(argumentos.get(i));
            }
            return sb.append(')').toString();
        }
    }

    /** Cadena de texto. */
    record Cadena(String valor) implements Termino {
        @Override
        public String toString() {
            return '"' + valor + '"';
        }
    }

    /** Número entero. */
    record Entero(long valor) implements Termino {
        @Override
        public String toString() {
            return Long.toString(valor);
        }
    }

    /** Lista de términos. */
    record Lista(List<Termino> elementos) implements Termino {
        public Lista {
            elementos = List.copyOf(elementos);
        }

        @Override
        public String toString() {
            return elementos.toString();
        }
    }
}
