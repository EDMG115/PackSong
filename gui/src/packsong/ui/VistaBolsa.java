package packsong.ui;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.dnd.DropTargetAdapter;
import java.awt.dnd.DropTargetDragEvent;
import java.awt.dnd.DropTargetDropEvent;
import java.awt.dnd.DropTargetEvent;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.TooManyListenersException;
import java.util.function.Consumer;
import javax.swing.JComponent;
import javax.swing.Timer;
import javax.swing.TransferHandler;
import packsong.modelo.Bolsa;
import packsong.modelo.Capacidad;
import packsong.modelo.Categoria;
import packsong.modelo.Producto;

/**
 * Dibujo de una bolsa con sus productos apilados de abajo hacia arriba, y
 * barras con el uso de su capacidad. Se usa en la ventana de resultado y en
 * el modo juego.
 *
 * <p>En el modo juego también es una <b>zona para soltar</b> paquetes: con
 * {@link #aceptarPaquetes(Consumer)} se le indica qué hacer cuando el
 * usuario suelta un paquete encima. La variante "bolsa nueva" se dibuja
 * punteada y vacía.</p>
 */
public class VistaBolsa extends JComponent {

    private static final int ANCHO = 236;
    private static final int ALTO_TITULO = 32;
    private static final int ALTO_PIE = 58;
    private static final int ALTO_FILA = 32;
    private static final int FILAS_VISIBLES_MAX = 8;

    private String titulo;
    private final boolean esNueva;
    private List<Producto> contenido = new ArrayList<>();
    private Capacidad capacidad;

    private boolean resaltada;
    private Color destello;
    private Timer temporizadorDestello;

    /** Bolsa con contenido. */
    public VistaBolsa(String titulo, List<Producto> contenido, Capacidad capacidad) {
        this(titulo, contenido, capacidad, false);
    }

    /** Bolsa a partir del resultado del motor. */
    public VistaBolsa(Bolsa bolsa, Capacidad capacidad) {
        this("Bolsa " + bolsa.numero(), bolsa.contenido(), capacidad, false);
    }

    /** Casilla punteada para abrir una bolsa nueva en el modo juego. */
    public static VistaBolsa nueva(Capacidad capacidad) {
        return new VistaBolsa("+ Bolsa nueva", List.of(), capacidad, true);
    }

    private VistaBolsa(String titulo, List<Producto> contenido, Capacidad capacidad, boolean esNueva) {
        this.titulo = titulo;
        this.contenido = new ArrayList<>(contenido);
        this.capacidad = capacidad;
        this.esNueva = esNueva;
        setOpaque(false);
        setToolTipText(""); // activa getToolTipText(MouseEvent)
    }

    // ------------------------------------------------------------------
    // Datos
    // ------------------------------------------------------------------

    public void setContenido(List<Producto> contenido) {
        this.contenido = new ArrayList<>(contenido);
        revalidate();
        repaint();
    }

    public List<Producto> contenido() {
        return List.copyOf(contenido);
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
        repaint();
    }

    public boolean esNueva() {
        return esNueva;
    }

    /** Hace parpadear el borde (verde si el movimiento fue válido, rojo si no). */
    public void destellar(Color color) {
        destello = color;
        repaint();
        if (temporizadorDestello != null) {
            temporizadorDestello.stop();
        }
        temporizadorDestello = new Timer(900, e -> {
            destello = null;
            repaint();
        });
        temporizadorDestello.setRepeats(false);
        temporizadorDestello.start();
    }

    // ------------------------------------------------------------------
    // Arrastrar y soltar
    // ------------------------------------------------------------------

    /**
     * Convierte la bolsa en zona para soltar paquetes. Al soltar, se llama a
     * {@code alSoltar} con el identificador del paquete; la comprobación
     * (con Mercury) la hace quien recibe la llamada.
     */
    public void aceptarPaquetes(Consumer<String> alSoltar) {
        setTransferHandler(new TransferHandler() {
            @Override
            public boolean canImport(TransferSupport soporte) {
                return soporte.isDrop() && soporte.isDataFlavorSupported(DataFlavor.stringFlavor);
            }

            @Override
            public boolean importData(TransferSupport soporte) {
                if (!canImport(soporte)) {
                    return false;
                }
                try {
                    String dato = (String) soporte.getTransferable().getTransferData(DataFlavor.stringFlavor);
                    if (!dato.startsWith(Paquete.PREFIJO)) {
                        return false;
                    }
                    alSoltar.accept(dato.substring(Paquete.PREFIJO.length()));
                    return true;
                } catch (UnsupportedFlavorException | IOException e) {
                    return false;
                }
            }
        });
        // Resaltado mientras el paquete pasa por encima de la bolsa.
        try {
            getDropTarget().addDropTargetListener(new DropTargetAdapter() {
                @Override
                public void dragEnter(DropTargetDragEvent e) {
                    setResaltada(true);
                }

                @Override
                public void dragExit(DropTargetEvent e) {
                    setResaltada(false);
                }

                @Override
                public void drop(DropTargetDropEvent e) {
                    setResaltada(false);
                }
            });
        } catch (TooManyListenersException | NullPointerException e) {
            // Sin resaltado: soltar sigue funcionando.
        }
    }

    private void setResaltada(boolean valor) {
        resaltada = valor;
        repaint();
    }

    // ------------------------------------------------------------------
    // Tamaño y dibujo
    // ------------------------------------------------------------------

    private int filasDelCuerpo() {
        int filas = Math.max(capacidad.productosMax(), contenido.size());
        return Math.max(3, Math.min(filas, FILAS_VISIBLES_MAX));
    }

    @Override
    public Dimension getPreferredSize() {
        int cuerpo = 30 + filasDelCuerpo() * ALTO_FILA;
        return new Dimension(ANCHO, ALTO_TITULO + cuerpo + ALTO_PIE);
    }

    @Override
    public Dimension getMinimumSize() {
        return getPreferredSize();
    }

    /** Rectángulos de los productos dibujados (para los tooltips). */
    private final List<Rectangle> zonas = new ArrayList<>();

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();

        // Tarjeta de fondo
        RoundRectangle2D tarjeta = new RoundRectangle2D.Float(1, 1, w - 3, h - 3, 14, 14);
        g.setColor(Color.WHITE);
        g.fill(tarjeta);
        Color borde = destello != null ? destello : resaltada ? Estilo.CARMESI : Estilo.BORDE;
        g.setStroke(new BasicStroke(destello != null || resaltada ? 3f : 1f));
        g.setColor(borde);
        g.draw(tarjeta);

        // Título
        g.setFont(Estilo.fuente(Font.BOLD, 13.5f));
        g.setColor(esNueva ? Estilo.CARMESI : Color.BLACK);
        g.drawString(titulo, 12, 22);
        String etiqueta = etiquetaEspecial();
        if (etiqueta != null) {
            g.setFont(Estilo.fuente(Font.PLAIN, 11f));
            FontMetrics fm = g.getFontMetrics();
            int ew = fm.stringWidth(etiqueta) + 10;
            g.setColor(Estilo.relleno(Categoria.FRIOS));
            g.fillRoundRect(w - ew - 10, 9, ew, 17, 10, 10);
            g.setColor(Estilo.acento(Categoria.FRIOS));
            g.drawString(etiqueta, w - ew - 5, 21);
        }

        // Cuerpo de la bolsa (bolsa de papel con asas)
        int x0 = 14;
        int x1 = w - 14;
        int arriba = ALTO_TITULO + 18;
        int abajo = h - ALTO_PIE - 6;
        dibujarAsas(g, x0, x1, arriba);
        Path2D cuerpo = new Path2D.Float();
        cuerpo.moveTo(x0, arriba);
        cuerpo.lineTo(x1, arriba);
        cuerpo.lineTo(x1 - 4, abajo);
        cuerpo.lineTo(x0 + 4, abajo);
        cuerpo.closePath();
        if (esNueva) {
            g.setColor(new Color(0xFAF7F3));
            g.fill(cuerpo);
            g.setColor(Estilo.KRAFT_OSCURO);
            g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f,
                    new float[] {6f, 5f}, 0f));
            g.draw(cuerpo);
            textoCentrado(g, "Suelta aquí un paquete", (arriba + abajo) / 2 - 10, x0, x1,
                    Estilo.fuente(Font.PLAIN, 12f), Estilo.TEXTO_SUAVE);
            textoCentrado(g, "para abrir una bolsa nueva", (arriba + abajo) / 2 + 8, x0, x1,
                    Estilo.fuente(Font.PLAIN, 12f), Estilo.TEXTO_SUAVE);
        } else {
            g.setColor(Estilo.KRAFT);
            g.fill(cuerpo);
            g.setColor(Estilo.KRAFT_OSCURO);
            g.setStroke(new BasicStroke(1.4f));
            g.draw(cuerpo);
            g.setFont(Estilo.fuente(Font.ITALIC, 10f));
            g.setColor(Estilo.KRAFT_OSCURO);
            g.drawString("arriba", x0 + 8, arriba + 12);
            g.drawString("abajo", x0 + 8, abajo - 4);
            dibujarProductos(g, x0 + 8, x1 - 8, arriba + 16, abajo - 14);
        }

        // Pie: uso de la capacidad
        int peso = Bolsa.pesoDe(contenido);
        int yPie = h - ALTO_PIE + 4;
        barra(g, "Peso: " + peso + " / " + capacidad.pesoMax() + " g",
                peso, capacidad.pesoMax(), 12, w - 12, yPie);
        barra(g, "Productos: " + contenido.size() + " / " + capacidad.productosMax(),
                contenido.size(), capacidad.productosMax(), 12, w - 12, yPie + 26);

        // Sombra de color mientras se arrastra encima
        if (resaltada) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.06f));
            g.setColor(Estilo.CARMESI);
            g.fill(tarjeta);
        }
        g.dispose();
    }

    /** "fríos" cuando la bolsa contiene solo productos fríos (regla R3). */
    private String etiquetaEspecial() {
        if (contenido.isEmpty()) {
            return null;
        }
        for (Producto p : contenido) {
            if (p.categoria() != Categoria.FRIOS) {
                return null;
            }
        }
        return "fríos";
    }

    private static void dibujarAsas(Graphics2D g, int x0, int x1, int arriba) {
        g.setColor(Estilo.KRAFT_OSCURO);
        g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        int ancho = (x1 - x0) / 4;
        int cx1 = x0 + (x1 - x0) / 3;
        int cx2 = x0 + 2 * (x1 - x0) / 3;
        g.drawArc(cx1 - ancho / 2, arriba - 14, ancho, 26, 0, 180);
        g.drawArc(cx2 - ancho / 2, arriba - 14, ancho, 26, 0, 180);
    }

    private void dibujarProductos(Graphics2D g, int x0, int x1, int arriba, int abajo) {
        zonas.clear();
        if (contenido.isEmpty()) {
            textoCentrado(g, "(vacía)", (arriba + abajo) / 2, x0, x1,
                    Estilo.fuente(Font.ITALIC, 12f), Estilo.KRAFT_OSCURO);
            return;
        }
        int disponible = abajo - arriba;
        int alto = Math.min(ALTO_FILA, disponible / contenido.size());
        int separacion = alto >= 20 ? 3 : 1;
        Font fNombre = Estilo.fuente(Font.BOLD, alto >= 24 ? 12f : 10.5f);
        Font fDetalle = Estilo.fuente(Font.PLAIN, alto >= 24 ? 11f : 9.5f);
        Stroke punteado = new BasicStroke(1.6f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f,
                new float[] {4f, 3f}, 0f);
        // Índice 0 = fondo de la bolsa: se dibuja abajo y se sube.
        for (int i = 0; i < contenido.size(); i++) {
            Producto p = contenido.get(i);
            int y = abajo - (i + 1) * alto;
            int hh = alto - separacion;
            Rectangle r = new Rectangle(x0, y, x1 - x0, hh);
            zonas.add(r);
            Color acento = Estilo.acento(p.categoria());
            g.setColor(Estilo.relleno(p.categoria()));
            g.fillRoundRect(r.x, r.y, r.width, r.height, 8, 8);
            g.setColor(acento);
            g.fillRoundRect(r.x, r.y, 6, r.height, 6, 6);
            g.setStroke(p.fragil() ? punteado : new BasicStroke(1f));
            g.drawRoundRect(r.x, r.y, r.width, r.height, 8, 8);

            String pesoTxt = p.peso() + " g";
            g.setFont(fDetalle);
            FontMetrics fmD = g.getFontMetrics();
            int anchoPeso = fmD.stringWidth(pesoTxt);
            int base = r.y + (r.height + fmD.getAscent()) / 2 - 2;
            g.setColor(Estilo.TEXTO_SUAVE);
            g.drawString(pesoTxt, r.x + r.width - anchoPeso - 6, base);

            int finNombre = r.x + r.width - anchoPeso - 12;
            if (p.fragil()) {
                String fr = "FRÁGIL";
                g.setFont(Estilo.fuente(Font.BOLD, 8f));
                int anchoFr = g.getFontMetrics().stringWidth(fr);
                g.setColor(Estilo.ERROR);
                g.drawString(fr, finNombre - anchoFr, base);
                finNombre -= anchoFr + 5;
            }
            g.setFont(fNombre);
            g.setColor(Color.BLACK);
            g.drawString(recortar(p.nombre(), g.getFontMetrics(), finNombre - (r.x + 12)), r.x + 12, base);
        }
    }

    private static void barra(Graphics2D g, String texto, int valor, int maximo, int x0, int x1, int y) {
        g.setFont(Estilo.fuente(Font.PLAIN, 11f));
        g.setColor(Color.DARK_GRAY);
        g.drawString(texto, x0, y + 10);
        int by = y + 14;
        int ancho = x1 - x0;
        g.setColor(new Color(0xECE8E4));
        g.fillRoundRect(x0, by, ancho, 6, 6, 6);
        double fraccion = maximo <= 0 ? 0 : Math.min(1.0, valor / (double) maximo);
        Color c = fraccion >= 1.0 ? Estilo.ERROR : fraccion >= 0.8 ? new Color(0xE0A030) : Estilo.EXITO;
        g.setColor(c);
        g.fillRoundRect(x0, by, (int) Math.round(ancho * fraccion), 6, 6, 6);
    }

    private static void textoCentrado(Graphics2D g, String s, int y, int x0, int x1, Font f, Color c) {
        g.setFont(f);
        g.setColor(c);
        int ancho = g.getFontMetrics().stringWidth(s);
        g.drawString(s, x0 + (x1 - x0 - ancho) / 2, y);
    }

    static String recortar(String s, FontMetrics fm, int ancho) {
        if (fm.stringWidth(s) <= ancho) {
            return s;
        }
        String puntos = "…";
        int fin = s.length();
        while (fin > 0 && fm.stringWidth(s.substring(0, fin) + puntos) > ancho) {
            fin--;
        }
        return s.substring(0, fin) + puntos;
    }

    @Override
    public String getToolTipText(MouseEvent e) {
        for (int i = 0; i < zonas.size() && i < contenido.size(); i++) {
            if (zonas.get(i).contains(e.getPoint())) {
                Producto p = contenido.get(i);
                return "<html><b>" + escaparHtml(p.nombre()) + "</b><br>" + p.categoria().nombre()
                        + " · " + p.peso() + " g" + (p.fragil() ? " · frágil" : "")
                        + "<br>Posición " + (i + 1) + " de abajo hacia arriba</html>";
            }
        }
        return esNueva ? "Suelta aquí un paquete para abrir una bolsa nueva" : null;
    }

    static String escaparHtml(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
