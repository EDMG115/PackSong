package packsong;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.List;
import javax.swing.JComponent;

/**
 * Dibujo de una bolsa con sus productos apilados de abajo hacia arriba.
 * Se usa en la ventana de resultado y en el modo juego.
 */
class PanelBolsa extends JComponent {

    private static final Color KRAFT = new Color(0xEADBC8);
    private static final Color KRAFT_OSCURO = new Color(0xA88B6A);
    private static final int ALTO_FILA = 28;

    private final String titulo;
    private final List<Producto> contenido;   // de abajo hacia arriba
    private final int pesoMax;
    private final int productosMax;
    private final boolean nueva;              // casilla "+ Bolsa nueva" del modo juego

    PanelBolsa(String titulo, List<Producto> contenido, int pesoMax, int productosMax, boolean nueva) {
        this.titulo = titulo;
        this.contenido = contenido;
        this.pesoMax = pesoMax;
        this.productosMax = productosMax;
        this.nueva = nueva;
        setFont(javax.swing.UIManager.getFont("Label.font"));
    }

    @Override
    public Dimension getPreferredSize() {
        int filas = Math.max(3, Math.min(8, Math.max(productosMax, contenido.size())));
        return new Dimension(220, 90 + filas * ALTO_FILA);
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();

        // Tarjeta y título
        g.setColor(Color.WHITE);
        g.fillRoundRect(0, 0, w - 1, h - 1, 12, 12);
        g.setColor(Color.LIGHT_GRAY);
        g.drawRoundRect(0, 0, w - 1, h - 1, 12, 12);
        g.setColor(nueva ? new Color(0x8E1B2E) : Color.BLACK);
        g.setFont(getFont().deriveFont(Font.BOLD, 13f));
        g.drawString(titulo, 10, 20);

        // Cuerpo de la bolsa
        int arriba = 30;
        int abajo = h - 44;
        int x = 12;
        int ancho = w - 24;
        g.setColor(nueva ? Color.WHITE : KRAFT);
        g.fillRect(x, arriba, ancho, abajo - arriba);
        g.setColor(KRAFT_OSCURO);
        if (nueva) {
            g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f,
                    new float[] {6f, 4f}, 0f));
        }
        g.drawRect(x, arriba, ancho, abajo - arriba);
        g.setStroke(new BasicStroke(1f));
        g.setFont(getFont().deriveFont(12f));
        if (nueva) {
            g.setColor(Color.GRAY);
            g.drawString("Suelta aquí un paquete", x + 30, (arriba + abajo) / 2 - 6);
            g.drawString("para abrir una bolsa nueva", x + 22, (arriba + abajo) / 2 + 10);
        }

        // Productos: el índice 0 es el fondo de la bolsa
        int alto = contenido.isEmpty() ? ALTO_FILA
                : Math.min(ALTO_FILA, (abajo - arriba - 8) / contenido.size());
        for (int i = 0; i < contenido.size(); i++) {
            Producto p = contenido.get(i);
            int y = abajo - 4 - (i + 1) * alto;
            g.setColor(p.categoria().claro());
            g.fillRoundRect(x + 6, y, ancho - 12, alto - 3, 8, 8);
            g.setColor(p.categoria().color);
            if (p.fragil()) {
                g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f,
                        new float[] {4f, 3f}, 0f));
            }
            g.drawRoundRect(x + 6, y, ancho - 12, alto - 3, 8, 8);
            g.setStroke(new BasicStroke(1f));
            g.setColor(Color.BLACK);
            String texto = p.nombre() + " — " + p.peso() + " g" + (p.fragil() ? " (frágil)" : "");
            g.drawString(texto, x + 12, y + alto / 2 + 3);
        }

        // Uso de la capacidad
        int peso = 0;
        for (Producto p : contenido) {
            peso += p.peso();
        }
        g.setColor(Color.DARK_GRAY);
        g.setFont(getFont().deriveFont(11.5f));
        g.drawString("Peso: " + peso + " / " + pesoMax + " g", 12, h - 26);
        g.drawString("Productos: " + contenido.size() + " / " + productosMax, 12, h - 10);
    }
}
