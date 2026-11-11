package packsong.motor;

/**
 * Problema al consultar al motor de Mercury.
 *
 * <p>Se distinguen dos casos con {@link #reportadoPorMotor()}:</p>
 * <ul>
 *   <li>{@code true}: el motor funcionó y contestó {@code error("...")}
 *       porque los datos no se pueden empacar (por ejemplo, un producto que
 *       rebasa el límite de peso). Es un aviso para el usuario.</li>
 *   <li>{@code false}: falla técnica (no se encontró el ejecutable, terminó
 *       con error, tardó demasiado o la respuesta no se pudo leer).</li>
 * </ul>
 */
public class MotorException extends Exception {

    private final boolean reportadoPorMotor;

    public MotorException(String mensaje) {
        this(mensaje, false, null);
    }

    public MotorException(String mensaje, Throwable causa) {
        this(mensaje, false, causa);
    }

    public MotorException(String mensaje, boolean reportadoPorMotor, Throwable causa) {
        super(mensaje, causa);
        this.reportadoPorMotor = reportadoPorMotor;
    }

    public boolean reportadoPorMotor() {
        return reportadoPorMotor;
    }
}
