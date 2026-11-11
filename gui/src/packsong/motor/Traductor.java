package packsong.motor;

import java.util.ArrayList;
import java.util.List;
import packsong.modelo.Bolsa;
import packsong.modelo.Capacidad;
import packsong.modelo.Categoria;
import packsong.modelo.Producto;

/**
 * Convierte términos de Mercury ({@link Termino}) en objetos del modelo de
 * Java. Es la única clase que conoce la forma exacta de los términos que
 * produce el motor; si el protocolo cambia, solo se modifica aquí.
 */
final class Traductor {

    private Traductor() {
    }

    /** {@code producto(Nombre, Categoria, Peso, Fragil)} → {@link Producto}. */
    static Producto producto(Termino t) throws MotorException {
        Termino.Compuesto c = compuesto(t, "producto", 4);
        try {
            String nombre = cadena(c.arg(0));
            Categoria categoria = Categoria.desdeAtomo(atomo(c.arg(1)));
            int peso = (int) entero(c.arg(2));
            String fragil = atomo(c.arg(3));
            if (!fragil.equals("si") && !fragil.equals("no")) {
                throw new MotorException("Valor de fragilidad desconocido: " + fragil);
            }
            return new Producto(nombre, categoria, peso, fragil.equals("si"));
        } catch (IllegalArgumentException e) {
            throw new MotorException("Producto inválido " + t + ": " + e.getMessage(), e);
        }
    }

    /** {@code bolsa(Numero, [Producto, ...])} → {@link Bolsa}. */
    static Bolsa bolsa(Termino t) throws MotorException {
        Termino.Compuesto c = compuesto(t, "bolsa", 2);
        int numero = (int) entero(c.arg(0));
        return new Bolsa(numero, productos(c.arg(1)));
    }

    /** {@code capacidad(PesoMax, ProductosMax)} → {@link Capacidad}. */
    static Capacidad capacidad(Termino t) throws MotorException {
        Termino.Compuesto c = compuesto(t, "capacidad", 2);
        try {
            return new Capacidad((int) entero(c.arg(0)), (int) entero(c.arg(1)));
        } catch (IllegalArgumentException e) {
            throw new MotorException(e.getMessage(), e);
        }
    }

    /** Lista de términos {@code producto/4}. */
    static List<Producto> productos(Termino t) throws MotorException {
        if (!(t instanceof Termino.Lista lista)) {
            throw new MotorException("Se esperaba una lista y llegó: " + t);
        }
        List<Producto> productos = new ArrayList<>();
        for (Termino e : lista.elementos()) {
            productos.add(producto(e));
        }
        return productos;
    }

    // ------------------------------------------------------------------

    static Termino.Compuesto compuesto(Termino t, String nombre, int aridad) throws MotorException {
        if (t instanceof Termino.Compuesto c && c.es(nombre, aridad)) {
            return c;
        }
        throw new MotorException("Se esperaba " + nombre + "/" + aridad + " y llegó: " + t);
    }

    static String cadena(Termino t) throws MotorException {
        if (t instanceof Termino.Cadena c) {
            return c.valor();
        }
        throw new MotorException("Se esperaba una cadena y llegó: " + t);
    }

    static String atomo(Termino t) throws MotorException {
        if (t instanceof Termino.Compuesto c && c.argumentos().isEmpty()) {
            return c.functor();
        }
        throw new MotorException("Se esperaba un átomo y llegó: " + t);
    }

    static long entero(Termino t) throws MotorException {
        if (t instanceof Termino.Entero e) {
            return e.valor();
        }
        throw new MotorException("Se esperaba un entero y llegó: " + t);
    }
}
