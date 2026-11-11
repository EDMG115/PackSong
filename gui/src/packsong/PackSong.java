package packsong;

import javax.swing.SwingUtilities;
import packsong.motor.MotorMercury;
import packsong.ui.Estilo;
import packsong.ui.VentanaPrincipal;

/**
 * Punto de entrada de la interfaz gráfica de PackSong.
 *
 * <p>Busca el ejecutable del motor de Mercury y abre la ventana principal.
 * Toda la interfaz se construye en el hilo de eventos de Swing (EDT), como
 * exige la biblioteca.</p>
 *
 * <p>Uso: {@code java -jar PackSong.jar} o, para indicar el motor a mano,
 * {@code java -Dpacksong.motor=C:\ruta\packsong.exe -jar PackSong.jar}.</p>
 */
public final class PackSong {

    private PackSong() {
    }

    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        SwingUtilities.invokeLater(() -> {
            Estilo.instalarLookAndFeel();
            MotorMercury motor = new MotorMercury(MotorMercury.localizar());
            new VentanaPrincipal(motor).setVisible(true);
        });
    }
}
