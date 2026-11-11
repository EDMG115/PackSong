package packsong.motor;

import java.time.LocalTime;

/**
 * Registro de una consulta al motor: lo que Java escribió en la entrada
 * estándar de Mercury y lo que Mercury contestó por su salida estándar.
 * Se guarda en la bitácora para que el usuario vea el intercambio real.
 *
 * @param hora         momento de la consulta
 * @param tipo         "empacar" o "verificar"
 * @param entrada      texto enviado a Mercury
 * @param salida       texto recibido de Mercury
 * @param errores      texto de la salida de errores (normalmente vacío)
 * @param milisegundos duración total de la consulta
 */
public record Intercambio(LocalTime hora, String tipo, String entrada, String salida,
                          String errores, long milisegundos) {
}
