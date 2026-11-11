package packsong.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.ScrollPaneConstants;
import packsong.modelo.Bolsa;
import packsong.modelo.Capacidad;
import packsong.motor.Intercambio;
import packsong.motor.MotorMercury;

/**
 * Ventana 3: resultado del empacado automático (requerimiento RF07).
 *
 * <p>La pestaña <i>Bolsas</i> muestra una columna por bolsa con sus
 * productos en el orden de acomodo. La pestaña <i>Intercambio con
 * Mercury</i> muestra el texto exacto que se envió al motor y el que
 * devolvió, para ver cómo trabaja el lenguaje.</p>
 */
public class VentanaResultado extends JDialog {

    /**
     * @param duenio        ventana que la abre
     * @param titulo        título de la ventana
     * @param capacidad     capacidad usada en el empacado
     * @param empacado      bolsas e intercambio devueltos por el motor
     * @param alNuevaCompra acción del botón "Nueva compra"; si es
     *                      {@code null} el botón no aparece (modo juego)
     */
    public VentanaResultado(Window duenio, String titulo, Capacidad capacidad,
                            MotorMercury.Empacado empacado, Runnable alNuevaCompra) {
        super(duenio, titulo, ModalityType.MODELESS);
        setIconImages(Estilo.iconos());
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        List<Bolsa> bolsas = empacado.bolsas();
        int productos = 0;
        for (Bolsa b : bolsas) {
            productos += b.cantidad();
        }

        // Encabezado
        JLabel resumen = new JLabel("<html>Bolsas utilizadas: <b>" + bolsas.size()
                + "</b> &nbsp;|&nbsp; Productos empacados: <b>" + productos
                + "</b> &nbsp;|&nbsp; Bolsa: " + capacidad + "</html>");
        resumen.setFont(Estilo.fuente(Font.PLAIN, 14f));
        JLabel nota = new JLabel("Los productos se muestran como quedan en la bolsa: "
                + "el de hasta abajo es el primero que se metió. Calculado por Mercury en "
                + empacado.intercambio().milisegundos() + " ms.");
        nota.setForeground(Estilo.TEXTO_SUAVE);
        JPanel encabezado = new JPanel(new GridLayout(2, 1, 0, 2));
        encabezado.setBorder(BorderFactory.createEmptyBorder(10, 12, 6, 12));
        encabezado.add(resumen);
        encabezado.add(nota);

        // Pestaña 1: bolsas
        JPanel panelBolsas = new JPanel(new WrapLayout(FlowLayout.LEFT, 12, 12));
        for (Bolsa b : bolsas) {
            panelBolsas.add(new VistaBolsa(b, capacidad));
        }
        JScrollPane scrollBolsas = new JScrollPane(panelBolsas,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollBolsas.getVerticalScrollBar().setUnitIncrement(16);
        scrollBolsas.setBorder(BorderFactory.createEmptyBorder());

        // Pestaña 2: intercambio con Mercury
        JTabbedPane pestanias = new JTabbedPane();
        pestanias.addTab("Bolsas", scrollBolsas);
        pestanias.addTab("Intercambio con Mercury", panelIntercambio(empacado.intercambio()));

        // Botones
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        if (alNuevaCompra != null) {
            JButton nueva = new JButton("Nueva compra");
            nueva.addActionListener(e -> {
                dispose();
                alNuevaCompra.run();
            });
            botones.add(nueva);
        }
        JButton regresar = new JButton("Regresar");
        regresar.addActionListener(e -> dispose());
        botones.add(regresar);

        JPanel raiz = new JPanel(new BorderLayout());
        raiz.add(encabezado, BorderLayout.NORTH);
        raiz.add(pestanias, BorderLayout.CENTER);
        raiz.add(botones, BorderLayout.SOUTH);
        setContentPane(raiz);
        getRootPane().setDefaultButton(regresar);
        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);

        int columnas = Math.max(1, Math.min(bolsas.size(), 4));
        int alto = bolsas.isEmpty() ? 300 : new VistaBolsa(bolsas.get(0), capacidad).getPreferredSize().height;
        setSize(new Dimension(Math.max(640, columnas * 250 + 60), Math.min(760, alto + 230)));
        setMinimumSize(new Dimension(520, 420));
        setLocationRelativeTo(duenio);
    }

    /** Dos áreas de texto: lo que Java envió y lo que Mercury respondió. */
    static JComponent panelIntercambio(Intercambio intercambio) {
        JPanel panel = new JPanel(new GridLayout(1, 2, 10, 0));
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        panel.add(areaCodigo("Entrada (Java → Mercury)", intercambio.entrada()));
        String salida = intercambio.salida();
        if (!intercambio.errores().isBlank()) {
            salida += "\n% --- salida de errores ---\n" + intercambio.errores();
        }
        panel.add(areaCodigo("Salida (Mercury → Java)", salida));
        return panel;
    }

    static JComponent areaCodigo(String titulo, String texto) {
        JTextArea area = new JTextArea(texto);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        area.setCaretPosition(0);
        JScrollPane scroll = new JScrollPane(area);
        JPanel p = new JPanel(new BorderLayout());
        p.setBorder(Estilo.grupo(titulo));
        p.add(scroll, BorderLayout.CENTER);
        return p;
    }
}
