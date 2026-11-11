package packsong.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import packsong.motor.Intercambio;
import packsong.motor.MotorMercury;

/**
 * Bitácora del motor: lista de todas las consultas hechas a Mercury en la
 * sesión. Al elegir una se ve el texto enviado y el recibido. Se actualiza
 * sola mientras está abierta.
 */
public class DialogoBitacora extends JDialog {

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final DefaultListModel<Intercambio> modelo = new DefaultListModel<>();
    private final JList<Intercambio> lista = new JList<>(modelo);
    private final JPanel detalle = new JPanel(new BorderLayout());

    public DialogoBitacora(Window duenio, MotorMercury motor) {
        super(duenio, "Bitácora de consultas a Mercury", ModalityType.MODELESS);
        setIconImages(Estilo.iconos());
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        for (Intercambio i : motor.bitacora()) {
            modelo.addElement(i);
        }
        lista.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        lista.setCellRenderer((l, valor, indice, seleccionado, foco) -> {
            JLabel et = new JLabel(String.format(" %s  %-9s  %4d ms ",
                    HORA.format(valor.hora()), valor.tipo(), valor.milisegundos()));
            et.setFont(new java.awt.Font(java.awt.Font.MONOSPACED, java.awt.Font.PLAIN, 12));
            et.setOpaque(true);
            et.setBackground(seleccionado ? l.getSelectionBackground() : l.getBackground());
            et.setForeground(seleccionado ? l.getSelectionForeground() : l.getForeground());
            et.setBorder(BorderFactory.createEmptyBorder(3, 2, 3, 2));
            return et;
        });
        lista.addListSelectionListener(e -> mostrarDetalle(lista.getSelectedValue()));

        Consumer<Intercambio> oyente = i -> SwingUtilities.invokeLater(() -> {
            modelo.addElement(i);
            lista.setSelectedIndex(modelo.size() - 1);
        });
        motor.agregarOyente(oyente);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                motor.quitarOyente(oyente);
            }
        });

        JScrollPane scrollLista = new JScrollPane(lista);
        scrollLista.setBorder(Estilo.grupo("Consultas"));
        JSplitPane division = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, scrollLista, detalle);
        division.setDividerLocation(250);
        division.setBorder(BorderFactory.createEmptyBorder(8, 8, 0, 8));

        JButton limpiar = new JButton("Limpiar");
        limpiar.addActionListener(e -> {
            motor.limpiarBitacora();
            modelo.clear();
            mostrarDetalle(null);
        });
        JButton cerrar = new JButton("Cerrar");
        cerrar.addActionListener(e -> dispose());
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        botones.add(limpiar);
        botones.add(cerrar);

        String ruta = motor.ejecutable() == null ? "(no encontrado)" : motor.ejecutable().toString();
        JLabel estado = new JLabel("Motor: " + ruta);
        Estilo.barraDeEstado(estado);

        JPanel sur = new JPanel(new BorderLayout());
        sur.add(botones, BorderLayout.NORTH);
        sur.add(estado, BorderLayout.SOUTH);

        JPanel raiz = new JPanel(new BorderLayout());
        raiz.add(division, BorderLayout.CENTER);
        raiz.add(sur, BorderLayout.SOUTH);
        setContentPane(raiz);

        if (!modelo.isEmpty()) {
            lista.setSelectedIndex(modelo.size() - 1);
        } else {
            mostrarDetalle(null);
        }
        setSize(new Dimension(980, 520));
        setLocationRelativeTo(duenio);
    }

    private void mostrarDetalle(Intercambio i) {
        detalle.removeAll();
        if (i == null) {
            JLabel vacio = new JLabel("Todavía no hay consultas. Presiona «Empacar» o juega una partida.",
                    JLabel.CENTER);
            vacio.setForeground(Estilo.TEXTO_SUAVE);
            detalle.add(vacio, BorderLayout.CENTER);
        } else {
            detalle.add(VentanaResultado.panelIntercambio(i), BorderLayout.CENTER);
        }
        detalle.revalidate();
        detalle.repaint();
    }
}
