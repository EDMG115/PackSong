package packsong.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.util.Optional;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.KeyStroke;
import javax.swing.SpinnerNumberModel;
import packsong.modelo.Capacidad;

/**
 * Ventana 2: cuadro de diálogo modal para configurar los dos límites de la
 * bolsa (requerimiento RF04). Los campos son selectores numéricos, así que
 * solo admiten enteros dentro de un rango válido.
 */
public class DialogoCapacidad extends JDialog {

    private final JSpinner peso;
    private final JSpinner cantidad;
    private Capacidad resultado;

    DialogoCapacidad(Window duenio, Capacidad actual) {
        super(duenio, "Configurar bolsa", ModalityType.APPLICATION_MODAL);
        setIconImages(Estilo.iconos());

        peso = new JSpinner(new SpinnerNumberModel(actual.pesoMax(), 100, 100_000, 100));
        cantidad = new JSpinner(new SpinnerNumberModel(actual.productosMax(), 1, 50, 1));
        // Sin separador de miles: "3000" en lugar de "3,000".
        peso.setEditor(new JSpinner.NumberEditor(peso, "#"));
        cantidad.setEditor(new JSpinner.NumberEditor(cantidad, "#"));

        JPanel campos = new JPanel(new GridBagLayout());
        campos.setBorder(BorderFactory.createEmptyBorder(14, 16, 6, 16));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 4, 5, 4);
        c.anchor = GridBagConstraints.WEST;
        c.gridx = 0;
        c.gridy = 0;
        campos.add(new JLabel("Límite de peso (g):"), c);
        c.gridx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        campos.add(peso, c);
        c.gridx = 0;
        c.gridy = 1;
        c.fill = GridBagConstraints.NONE;
        c.weightx = 0;
        campos.add(new JLabel("Máximo de productos:"), c);
        c.gridx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        campos.add(cantidad, c);
        c.gridx = 0;
        c.gridy = 2;
        c.gridwidth = 2;
        JLabel nota = new JLabel("Por omisión: " + Capacidad.POR_OMISION + ".");
        nota.setForeground(Estilo.TEXTO_SUAVE);
        campos.add(nota, c);

        JButton aceptar = new JButton("Aceptar");
        JButton cancelar = new JButton("Cancelar");
        JButton restablecer = new JButton("Restablecer");
        aceptar.addActionListener(e -> {
            resultado = new Capacidad((Integer) peso.getValue(), (Integer) cantidad.getValue());
            dispose();
        });
        cancelar.addActionListener(e -> dispose());
        restablecer.addActionListener(e -> {
            peso.setValue(Capacidad.POR_OMISION.pesoMax());
            cantidad.setValue(Capacidad.POR_OMISION.productosMax());
        });

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        botones.add(restablecer);
        botones.add(aceptar);
        botones.add(cancelar);

        JPanel raiz = new JPanel(new BorderLayout());
        raiz.add(campos, BorderLayout.CENTER);
        raiz.add(botones, BorderLayout.SOUTH);
        setContentPane(raiz);
        getRootPane().setDefaultButton(aceptar);
        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);

        pack();
        setResizable(false);
        setLocationRelativeTo(duenio);
    }

    /**
     * Muestra el diálogo y espera a que se cierre.
     *
     * @return la nueva capacidad, o vacío si el usuario canceló
     */
    public static Optional<Capacidad> mostrar(Window duenio, Capacidad actual) {
        DialogoCapacidad d = new DialogoCapacidad(duenio, actual);
        d.setVisible(true);
        return Optional.ofNullable(d.resultado);
    }
}
