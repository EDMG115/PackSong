package packsong;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;

/*
 * Resultado del empacado automático: una columna por bolsa y una pestaña con
 * el texto exacto que se envió a Mercury y el que respondió.
 */
class VentanaResultado extends JDialog {

    // conNuevaCompra indica si se muestra el botón "Nueva compra"; en el modo juego no aparece.
    VentanaResultado(VentanaPrincipal principal, String titulo, List<List<Producto>> bolsas,
                     int pesoMax, int productosMax, boolean conNuevaCompra) {
        super(principal, titulo);
        setIconImage(VentanaPrincipal.ICONO);

        int cantidad = 0;
        JPanel panelBolsas = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        for (int i = 0; i < bolsas.size(); i++) {
            panelBolsas.add(new PanelBolsa("Bolsa " + (i + 1), bolsas.get(i), pesoMax, productosMax, false));
            cantidad += bolsas.get(i).size();
        }

        JLabel resumen = new JLabel("Bolsas utilizadas: " + bolsas.size()
                + "   |   Productos empacados: " + cantidad);
        resumen.setFont(resumen.getFont().deriveFont(Font.BOLD, 14f));
        resumen.setBorder(BorderFactory.createEmptyBorder(8, 10, 4, 10));

        // Lo que se envió y recibió del motor
        JPanel intercambio = new JPanel(new GridLayout(1, 2, 8, 0));
        intercambio.add(areaTexto("Entrada (Java → Mercury)", Motor.ultimaEntrada));
        intercambio.add(areaTexto("Salida (Mercury → Java)", Motor.ultimaSalida));

        JTabbedPane pestanias = new JTabbedPane();
        pestanias.addTab("Bolsas", new JScrollPane(panelBolsas));
        pestanias.addTab("Intercambio con Mercury", intercambio);

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        if (conNuevaCompra) {
            botones.add(VentanaPrincipal.boton("Nueva compra", e -> {
                principal.nuevaCompra();
                dispose();
            }));
        }
        botones.add(VentanaPrincipal.boton("Regresar", e -> dispose()));

        add(resumen, BorderLayout.NORTH);
        add(pestanias, BorderLayout.CENTER);
        add(botones, BorderLayout.SOUTH);
        setSize(Math.max(600, Math.min(bolsas.size(), 4) * 250 + 50), 560);
        setLocationRelativeTo(principal);
    }

    // Área de texto de solo lectura con título, para la entrada y la salida de Mercury.
    private static JScrollPane areaTexto(String titulo, String texto) {
        JTextArea area = new JTextArea(texto);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane scroll = new JScrollPane(area);
        scroll.setBorder(BorderFactory.createTitledBorder(titulo));
        return scroll;
    }
}
