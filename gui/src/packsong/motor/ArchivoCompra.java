package packsong.motor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import packsong.modelo.Capacidad;
import packsong.modelo.Producto;

/**
 * Guarda y abre compras en archivos de texto (extensión {@code .compra}).
 *
 * <p>El archivo usa <b>exactamente el mismo formato</b> que la consulta de
 * empacado que recibe el motor, así que también se puede probar el motor
 * desde la terminal, sin la interfaz:</p>
 * <pre>
 *   packsong &lt; mi_compra.compra
 * </pre>
 */
public final class ArchivoCompra {

    public static final String EXTENSION = "compra";

    private ArchivoCompra() {
    }

    /** Capacidad de la bolsa y productos leídos de un archivo. */
    public record Contenido(Capacidad capacidad, List<Producto> productos) {
    }

    public static void guardar(Path archivo, Capacidad capacidad, List<Producto> productos)
            throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append("% Compra guardada por PackSong.\n");
        sb.append("% Es la entrada del motor de Mercury: packsong < este_archivo\n");
        sb.append(capacidad.aTermino()).append(".\n");
        for (Producto p : productos) {
            sb.append(p.aTermino()).append(".\n");
        }
        Files.writeString(archivo, sb.toString(), StandardCharsets.UTF_8);
    }

    /**
     * Lee un archivo de compra. El primer término debe ser
     * {@code capacidad/2}; los demás, {@code producto/4}.
     */
    public static Contenido abrir(Path archivo) throws IOException, MotorException {
        String texto = Files.readString(archivo, StandardCharsets.UTF_8);
        if (!texto.isEmpty() && texto.charAt(0) == '﻿') {
            texto = texto.substring(1); // marca BOM de algunos editores
        }
        List<Termino> terminos = LectorTerminos.leerTodos(texto);
        if (terminos.isEmpty()) {
            throw new MotorException("El archivo está vacío.");
        }
        Capacidad capacidad = Traductor.capacidad(terminos.get(0));
        List<Producto> productos = new ArrayList<>();
        for (Termino t : terminos.subList(1, terminos.size())) {
            productos.add(Traductor.producto(t));
        }
        return new Contenido(capacidad, productos);
    }
}
