package packsong.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.Transferable;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import javax.swing.JComponent;
import javax.swing.TransferHandler;
import packsong.modelo.Producto;

/**
 * Producto del modo juego dibujado como un paquete que se puede arrastrar
 * hacia una {@link VistaBolsa}.
 *
 * <p>El arrastre usa el mecanismo estándar de Swing ({@link TransferHandler}).
 * Lo que viaja no es el producto, sino un texto con su identificador
 * ({@link #PREFIJO} + id); la ventana del juego lo traduce de vuelta.
 * Así se evita depender de clases propias dentro del portapapeles.</p>
 */
public class Paquete extends JComponent {

    /** Prefijo del texto que se transfiere al arrastrar. */
    public static final String PREFIJO = "packsong-paquete:";

    private static final Dimension TAM = new Dimension(178, 62);

    private final String id;
    private final Producto producto;
    private boolean habilitado = true;
    private boolean encima;
    private boolean listoParaArrastrar;

    public Paquete(String id, Producto producto) {
        this.id = id;
        this.producto = producto;
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setToolTipText("<html><b>" + VistaBolsa.escaparHtml(producto.nombre()) + "</b><br>"
                + producto.categoria().nombre() + " · " + producto.peso() + " g"
                + (producto.fragil() ? " · frágil" : "") + "<br>Arrástralo a una bolsa</html>");

        setTransferHandler(new TransferHandler() {
            @Override
            public int getSourceActions(JComponent c) {
                return MOVE;
            }

            @Override
            protected Transferable createTransferable(JComponent c) {
                return new StringSelection(PREFIJO + id);
            }

            @Override
            protected void exportDone(JComponent source, Transferable data, int action) {
                listoParaArrastrar = false;
                encima = false;
                repaint();
            }
        });

        MouseAdapter raton = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                listoParaArrastrar = habilitado;
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (!listoParaArrastrar) {
                    return;
                }
                listoParaArrastrar = false;
                TransferHandler th = getTransferHandler();
                th.setDragImage(imagen());
                th.setDragImageOffset(new Point(-e.getX(), -e.getY()));
                th.exportAsDrag(Paquete.this, e, TransferHandler.MOVE);
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                encima = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                encima = false;
                repaint();
            }
        };
        addMouseListener(raton);
        addMouseMotionListener(raton);
    }

    public String id() {
        return id;
    }

    public Producto producto() {
        return producto;
    }

    /** Mientras Mercury revisa un movimiento, no se permite arrastrar. */
    public void setHabilitado(boolean habilitado) {
        this.habilitado = habilitado;
        setCursor(Cursor.getPredefinedCursor(habilitado ? Cursor.HAND_CURSOR : Cursor.WAIT_CURSOR));
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        return TAM;
    }

    @Override
    public Dimension getMinimumSize() {
        return TAM;
    }

    @Override
    public Dimension getMaximumSize() {
        return TAM;
    }

    /** Imagen del paquete que acompaña al cursor durante el arrastre. */
    private BufferedImage imagen() {
        BufferedImage img = new BufferedImage(TAM.width, TAM.height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        dibujar(g, TAM.width, TAM.height, true);
        g.dispose();
        return img;
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        dibujar(g, getWidth(), getHeight(), encima && habilitado);
        g.dispose();
    }

    private void dibujar(Graphics2D g, int w, int h, boolean destacado) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Color acento = Estilo.acento(producto.categoria());
        Color relleno = habilitado ? Estilo.relleno(producto.categoria()) : new Color(0xEEEEEE);

        // Sombra
        g.setColor(new Color(0, 0, 0, destacado ? 50 : 25));
        g.fillRoundRect(3, 4, w - 5, h - 5, 12, 12);
        // Caja
        g.setColor(relleno);
        g.fillRoundRect(1, 1, w - 5, h - 6, 12, 12);
        // Cinta del paquete
        g.setColor(new Color(acento.getRed(), acento.getGreen(), acento.getBlue(), 70));
        g.fillRect(w / 2 - 6, 2, 12, h - 8);
        g.setColor(acento);
        if (producto.fragil()) {
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f,
                    new float[] {5f, 3f}, 0f));
        } else {
            g.setStroke(new BasicStroke(destacado ? 2.5f : 2f));
        }
        g.drawRoundRect(1, 1, w - 5, h - 6, 12, 12);

        // Textos
        g.setFont(Estilo.fuente(Font.BOLD, 12.5f));
        FontMetrics fm = g.getFontMetrics();
        String nombre = VistaBolsa.recortar(producto.nombre(), fm, w - 20);
        g.setColor(habilitado ? Color.BLACK : Color.GRAY);
        g.drawString(nombre, (w - 4 - fm.stringWidth(nombre)) / 2, 22);

        String detalle = producto.categoria().nombre() + " · " + producto.peso() + " g";
        g.setFont(Estilo.fuente(Font.PLAIN, 11f));
        fm = g.getFontMetrics();
        detalle = VistaBolsa.recortar(detalle, fm, w - 16);
        g.setColor(habilitado ? acento.darker() : Color.GRAY);
        g.drawString(detalle, (w - 4 - fm.stringWidth(detalle)) / 2, 38);

        if (producto.fragil()) {
            g.setFont(Estilo.fuente(Font.BOLD, 10f));
            fm = g.getFontMetrics();
            String fr = "FRÁGIL";
            g.setColor(Estilo.ERROR);
            g.drawString(fr, (w - 4 - fm.stringWidth(fr)) / 2, 51);
        }
    }
}
