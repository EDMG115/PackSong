package packsong.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JComponent;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.border.TitledBorder;
import packsong.modelo.Categoria;

/**
 * Colores, fuentes, bordes e iconos compartidos por todas las ventanas.
 * Centralizarlos aquí mantiene la apariencia uniforme y permite cambiarla
 * en un solo lugar.
 */
public final class Estilo {

    /** Color principal de la marca (tomado del icono). */
    public static final Color CARMESI = new Color(0x8E1B2E);
    public static final Color CARMESI_OSCURO = new Color(0x5E1020);
    public static final Color TEXTO_SUAVE = new Color(0x6B6B6B);
    public static final Color FONDO_BARRA = new Color(0xF3F1EF);
    public static final Color BORDE = new Color(0xC9C4BF);
    public static final Color EXITO = new Color(0x2E7D32);
    public static final Color ERROR = new Color(0xC62828);
    public static final Color KRAFT = new Color(0xEADBC8);
    public static final Color KRAFT_OSCURO = new Color(0xA88B6A);

    private static final Map<Categoria, Color> ACENTO = new EnumMap<>(Categoria.class);
    private static final Map<Categoria, Color> RELLENO = new EnumMap<>(Categoria.class);

    static {
        color(Categoria.LIMPIEZA, 0x2F6DB5, 0xDCE8F7);
        color(Categoria.COMIDA_LISTA, 0xC77D12, 0xFBEBD0);
        color(Categoria.FRUTAS_VERDURAS, 0x3E8E3A, 0xDDF0D9);
        color(Categoria.CARNES_CRUDAS, 0xB23A3A, 0xF6DADA);
        color(Categoria.FRIOS, 0x1C8C9E, 0xD5F0F4);
        color(Categoria.ABARROTES, 0x8A6440, 0xEEE2D4);
    }

    private static List<Image> iconos;

    private Estilo() {
    }

    private static void color(Categoria c, int acento, int relleno) {
        ACENTO.put(c, new Color(acento));
        RELLENO.put(c, new Color(relleno));
    }

    /** Color intenso de la categoría (bordes, franjas, texto). */
    public static Color acento(Categoria c) {
        return ACENTO.get(c);
    }

    /** Color claro de la categoría (fondos). */
    public static Color relleno(Categoria c) {
        return RELLENO.get(c);
    }

    /** Usa la apariencia del sistema operativo para que la app se vea nativa. */
    public static void instalarLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException e) {
            // Se queda la apariencia por omisión de Java (Metal).
        }
    }

    public static Font fuente(int estilo, float tam) {
        Font base = UIManager.getFont("Label.font");
        if (base == null) {
            base = new Font(Font.SANS_SERIF, Font.PLAIN, 12);
        }
        return base.deriveFont(estilo, tam);
    }

    /** Borde con título, como los grupos de los bocetos. */
    public static Border grupo(String titulo) {
        TitledBorder tb = BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(BORDE), titulo);
        tb.setTitleFont(fuente(Font.BOLD, 12.5f));
        tb.setTitleColor(CARMESI_OSCURO);
        return BorderFactory.createCompoundBorder(tb, BorderFactory.createEmptyBorder(4, 8, 8, 8));
    }

    /** Barra de estado inferior. */
    public static void barraDeEstado(JComponent c) {
        c.setOpaque(true);
        c.setBackground(FONDO_BARRA);
        c.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, BORDE),
                BorderFactory.createEmptyBorder(4, 10, 4, 10)));
        c.setFont(fuente(Font.PLAIN, 12f));
    }

    /** Iconos de la ventana en varios tamaños (barra de título y de tareas). */
    public static synchronized List<Image> iconos() {
        if (iconos == null) {
            iconos = new ArrayList<>();
            BufferedImage original = imagenIcono();
            if (original != null) {
                for (int tam : new int[] {16, 20, 24, 32, 40, 48, 64, 128, 256}) {
                    iconos.add(original.getScaledInstance(tam, tam, Image.SCALE_SMOOTH));
                }
            }
        }
        return iconos;
    }

    /** Icono escalado para usarlo dentro de la interfaz (por ejemplo en "Acerca de"). */
    public static ImageIcon icono(int tam) {
        BufferedImage original = imagenIcono();
        if (original == null) {
            return null;
        }
        return new ImageIcon(original.getScaledInstance(tam, tam, Image.SCALE_SMOOTH));
    }

    private static BufferedImage imagenIcono() {
        try (InputStream is = Estilo.class.getResourceAsStream("icono.png")) {
            return is == null ? null : ImageIO.read(is);
        } catch (IOException e) {
            return null;
        }
    }
}
