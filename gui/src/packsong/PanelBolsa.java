package packsong;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.Path2D;
import java.util.List;
import javax.swing.JComponent;
import javax.swing.UIManager;

/*
 * Dibujo de una bolsa de papel con asas y sus productos apilados de abajo
 * hacia arriba, con barras que muestran el uso del peso y de la cantidad.
 * Se usa en la ventana de resultado y en el modo juego.
 */
class PanelBolsa extends JComponent {

    // Colores de la bolsa de papel y de las barras de uso.
    private static final Color KRAFT = new Color(0xEADBC8);
    private static final Color KRAFT_OSCURO = new Color(0xA88B6A);
    private static final Color BORDE = new Color(0xC9C4BF);
    private static final Color CARMESI = new Color(0x8E1B2E);
    private static final Color GRIS = new Color(0x6B6B6B);
    private static final Color VERDE = new Color(0x2E7D32);
    private static final Color AMBAR = new Color(0xE0A030);
    private static final Color ROJO = new Color(0xC62828);

    // Medidas en pixeles del título, el pie y cada producto.
    private static final int ALTO_TITULO = 32;
    private static final int ALTO_PIE = 58;
    private static final int ALTO_FILA = 32;

    private final String titulo;
    private final List<Producto> contenido;   // de abajo hacia arriba
    private final int pesoMax;
    private final int productosMax;
    private final boolean nueva;              // casilla "+ Bolsa nueva" del modo juego

    // nueva indica si es la casilla "+ Bolsa nueva" del modo juego.
    PanelBolsa(String titulo, List<Producto> contenido, int pesoMax, int productosMax, boolean nueva) {
        this.titulo = titulo;
        this.contenido = contenido;
        this.pesoMax = pesoMax;
        this.productosMax = productosMax;
        this.nueva = nueva;
        setFont(UIManager.getFont("Label.font"));
    }

    // El alto depende del máximo de productos, entre 3 y 8 filas.
    @Override
    public Dimension getPreferredSize() {
        int filas = Math.max(3, Math.min(8, Math.max(productosMax, contenido.size())));
        return new Dimension(236, ALTO_TITULO + 30 + filas * ALTO_FILA + ALTO_PIE);
    }

    // Dibuja la tarjeta, el título, la bolsa con sus productos y las barras de uso.
    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();

        // Tarjeta de fondo
        g.setColor(Color.WHITE);
        g.fillRoundRect(1, 1, w - 3, h - 3, 14, 14);
        g.setColor(BORDE);
        g.drawRoundRect(1, 1, w - 3, h - 3, 14, 14);

        // Título y etiqueta "fríos" si la bolsa solo tiene fríos (R3)
        g.setFont(fuente(Font.BOLD, 13.5f));
        g.setColor(nueva ? CARMESI : Color.BLACK);
        g.drawString(titulo, 12, 22);
        if (soloFrios()) {
            Producto.Categoria frios = Producto.Categoria.FRIOS;
            g.setFont(fuente(Font.PLAIN, 11f));
            int ancho = g.getFontMetrics().stringWidth("fríos") + 10;
            g.setColor(frios.claro());
            g.fillRoundRect(w - ancho - 10, 9, ancho, 17, 10, 10);
            g.setColor(frios.color);
            g.drawString("fríos", w - ancho - 5, 21);
        }

        // Cuerpo de la bolsa con asas
        int x0 = 14;
        int x1 = w - 14;
        int arriba = ALTO_TITULO + 18;
        int abajo = h - ALTO_PIE - 6;
        g.setColor(KRAFT_OSCURO);
        g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        int asa = (x1 - x0) / 4;
        g.drawArc(x0 + (x1 - x0) / 3 - asa / 2, arriba - 14, asa, 26, 0, 180);
        g.drawArc(x0 + 2 * (x1 - x0) / 3 - asa / 2, arriba - 14, asa, 26, 0, 180);

        Path2D cuerpo = new Path2D.Float();
        cuerpo.moveTo(x0, arriba);
        cuerpo.lineTo(x1, arriba);
        cuerpo.lineTo(x1 - 4, abajo);
        cuerpo.lineTo(x0 + 4, abajo);
        cuerpo.closePath();
        if (nueva) {
            g.setColor(new Color(0xFAF7F3));
            g.fill(cuerpo);
            g.setColor(KRAFT_OSCURO);
            g.setStroke(punteado(1.5f, 6f, 5f));
            g.draw(cuerpo);
            centrado(g, "Suelta aquí un paquete", (arriba + abajo) / 2 - 10, x0, x1, GRIS);
            centrado(g, "para abrir una bolsa nueva", (arriba + abajo) / 2 + 8, x0, x1, GRIS);
        } else {
            g.setColor(KRAFT);
            g.fill(cuerpo);
            g.setColor(KRAFT_OSCURO);
            g.setStroke(new BasicStroke(1.4f));
            g.draw(cuerpo);
            g.setFont(fuente(Font.ITALIC, 10f));
            g.drawString("arriba", x0 + 8, arriba + 12);
            g.drawString("abajo", x0 + 8, abajo - 4);
            dibujarProductos(g, x0 + 8, x1 - 8, arriba + 16, abajo - 14);
        }

        // Uso de la capacidad
        int peso = 0;
        for (Producto p : contenido) {
            peso += p.peso();
        }
        int y = h - ALTO_PIE + 4;
        barra(g, "Peso: " + peso + " / " + pesoMax + " g", peso, pesoMax, w, y);
        barra(g, "Productos: " + contenido.size() + " / " + productosMax,
                contenido.size(), productosMax, w, y + 26);
        g.dispose();
    }

    // Productos de abajo hacia arriba: el índice 0 es el fondo de la bolsa.
    private void dibujarProductos(Graphics2D g, int x0, int x1, int arriba, int abajo) {
        if (contenido.isEmpty()) {
            g.setFont(fuente(Font.ITALIC, 12f));
            centrado(g, "(vacía)", (arriba + abajo) / 2, x0, x1, KRAFT_OSCURO);
            return;
        }
        int alto = Math.min(ALTO_FILA, (abajo - arriba) / contenido.size());
        int ancho = x1 - x0;
        for (int i = 0; i < contenido.size(); i++) {
            Producto p = contenido.get(i);
            int y = abajo - (i + 1) * alto;
            int hh = alto - 3;

            // Caja del producto con una franja del color de su categoría
            g.setColor(p.categoria().claro());
            g.fillRoundRect(x0, y, ancho, hh, 8, 8);
            g.setColor(p.categoria().color);
            g.fillRoundRect(x0, y, 6, hh, 6, 6);
            g.setStroke(p.fragil() ? punteado(1.6f, 4f, 3f) : new BasicStroke(1f));
            g.drawRoundRect(x0, y, ancho, hh, 8, 8);

            // Peso a la derecha, marca FRÁGIL y nombre
            g.setFont(fuente(Font.PLAIN, 11f));
            FontMetrics fm = g.getFontMetrics();
            String pesoTxt = p.peso() + " g";
            int base = y + (hh + fm.getAscent()) / 2 - 2;
            int finNombre = x1 - fm.stringWidth(pesoTxt) - 12;
            g.setColor(GRIS);
            g.drawString(pesoTxt, x1 - fm.stringWidth(pesoTxt) - 6, base);
            if (p.fragil()) {
                g.setFont(fuente(Font.BOLD, 8f));
                int anchoFr = g.getFontMetrics().stringWidth("FRÁGIL");
                g.setColor(ROJO);
                g.drawString("FRÁGIL", finNombre - anchoFr, base);
                finNombre -= anchoFr + 5;
            }
            g.setFont(fuente(Font.BOLD, 12f));
            g.setColor(Color.BLACK);
            g.drawString(recortar(p.nombre(), g.getFontMetrics(), finNombre - x0 - 12), x0 + 12, base);
        }
    }

    // Texto y barra de uso: verde, ámbar desde el 80 % y roja cuando está llena.
    private void barra(Graphics2D g, String texto, int valor, int maximo, int w, int y) {
        g.setFont(fuente(Font.PLAIN, 11f));
        g.setColor(Color.DARK_GRAY);
        g.drawString(texto, 12, y + 10);
        int ancho = w - 24;
        g.setColor(new Color(0xECE8E4));
        g.fillRoundRect(12, y + 14, ancho, 6, 6, 6);
        double fraccion = Math.min(1.0, valor / (double) maximo);
        g.setColor(fraccion >= 1.0 ? ROJO : fraccion >= 0.8 ? AMBAR : VERDE);
        g.fillRoundRect(12, y + 14, (int) Math.round(ancho * fraccion), 6, 6, 6);
    }

    // Verdadero si la bolsa solo tiene fríos, para poner la etiqueta.
    private boolean soloFrios() {
        if (contenido.isEmpty()) {
            return false;
        }
        for (Producto p : contenido) {
            if (p.categoria() != Producto.Categoria.FRIOS) {
                return false;
            }
        }
        return true;
    }

    // Fuente del sistema con el estilo y tamaño indicados.
    private Font fuente(int estilo, float tam) {
        return getFont().deriveFont(estilo, tam);
    }

    // Escribe un texto centrado entre x0 y x1.
    private void centrado(Graphics2D g, String s, int y, int x0, int x1, Color c) {
        g.setFont(fuente(Font.PLAIN, 12f));
        g.setColor(c);
        g.drawString(s, x0 + (x1 - x0 - g.getFontMetrics().stringWidth(s)) / 2, y);
    }

    // Línea punteada para los productos frágiles y la bolsa nueva.
    private static Stroke punteado(float grosor, float trazo, float hueco) {
        return new BasicStroke(grosor, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f,
                new float[] {trazo, hueco}, 0f);
    }

    // Recorta el texto con "…" si no cabe en el ancho dado.
    private static String recortar(String s, FontMetrics fm, int ancho) {
        if (fm.stringWidth(s) <= ancho) {
            return s;
        }
        int fin = s.length();
        while (fin > 0 && fm.stringWidth(s.substring(0, fin) + "…") > ancho) {
            fin--;
        }
        return s.substring(0, fin) + "…";
    }
}
