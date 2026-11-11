package packsong.ui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JEditorPane;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import packsong.modelo.Categoria;

/** Cuadros de diálogo informativos del menú Ayuda. */
final class Dialogos {

    private Dialogos() {
    }

    /** Reglas R1 a R7 y la tabla de compatibilidad. */
    static void reglas(Window duenio) {
        StringBuilder html = new StringBuilder("""
                <html><body style='font-family:sans-serif; font-size:11px; margin:8px'>
                <h3 style='color:#8E1B2E'>Reglas de compatibilidad</h3>
                <p><b>R1.</b> Los productos de limpieza no van con ningún alimento
                (comida lista, frutas y verduras, carnes crudas, fríos ni abarrotes).</p>
                <p><b>R2.</b> Las carnes crudas no van con comida lista ni con frutas y verduras.</p>
                <p><b>R3.</b> Los fríos van juntos y en una bolsa aparte: una bolsa con fríos solo admite fríos.</p>
                <h3 style='color:#8E1B2E'>Reglas de acomodo</h3>
                <p><b>R4.</b> Ningún producto puede quedar encima de un producto frágil, salvo otro frágil.</p>
                <p><b>R5.</b> Los productos no frágiles se acomodan de mayor a menor peso, de abajo hacia arriba.</p>
                <h3 style='color:#8E1B2E'>Reglas de capacidad</h3>
                <p><b>R6.</b> La suma de los pesos no rebasa el límite de peso de la bolsa.</p>
                <p><b>R7.</b> La cantidad de productos no rebasa el máximo de la bolsa.</p>
                <h3 style='color:#8E1B2E'>Compatibilidad entre categorías</h3>
                <table border='1' cellspacing='0' cellpadding='3'>
                <tr><th></th>""");
        Categoria[] cats = Categoria.values();
        for (Categoria c : cats) {
            html.append("<th>").append(c.nombre()).append("</th>");
        }
        html.append("</tr>");
        for (int i = 0; i < cats.length; i++) {
            html.append("<tr><th align='left'>").append(cats[i].nombre()).append("</th>");
            for (int j = 0; j < cats.length; j++) {
                boolean si = TABLA_COMPATIBILIDAD[i].charAt(j) == 'S';
                html.append("<td align='center' bgcolor='").append(si ? "#DDF0D9" : "#F6DADA")
                        .append("'>").append(si ? "Sí" : "No").append("</td>");
            }
            html.append("</tr>");
        }
        html.append("""
                </table>
                <p style='color:#6B6B6B'>Esta tabla es solo informativa. Quien aplica las reglas
                es el motor escrito en Mercury.</p>
                </body></html>""");

        JEditorPane panel = new JEditorPane("text/html", html.toString());
        panel.setEditable(false);
        panel.setCaretPosition(0);
        JScrollPane scroll = new JScrollPane(panel);
        scroll.setPreferredSize(new Dimension(640, 520));
        mostrar(duenio, "Reglas de empacado", scroll);
    }

    /**
     * Copia textual de la tabla 4 de la documentación técnica (S = sí,
     * N = no), en el orden de {@link Categoria#values()}. Es solo un texto de
     * ayuda: el empacado y el modo juego nunca la usan, consultan a Mercury.
     */
    private static final String[] TABLA_COMPATIBILIDAD = {
        "SNNNNN", // limpieza
        "NSSNNS", // comida lista
        "NSSNNS", // frutas y verduras
        "NNNSNS", // carnes crudas
        "NNNNSN", // fríos
        "NSSSNS", // abarrotes
    };

    static void acercaDe(Component duenio) {
        JOptionPane.showMessageDialog(duenio, """
                <html><h2 style='color:#8E1B2E; margin:0'>PackSong</h2>
                <p>Empacador de productos tipo <i>cerillito</i>.</p><br>
                <p>La lógica de empacado está escrita en <b>Mercury</b>,<br>
                un lenguaje lógico-funcional puramente declarativo.<br>
                Esta interfaz, hecha en <b>Java Swing</b>, solo captura los datos,<br>
                se los envía al motor y muestra su respuesta.</p><br>
                <p>Programación Lógica y Funcional — TecNM, campus Chihuahua II</p>
                <p>Carlos Villalobos González<br>Edwin David Morales Guevara<br>
                Carlos Alberto Cerda Altamirano</p></html>""",
                "Acerca de PackSong", JOptionPane.INFORMATION_MESSAGE, Estilo.icono(96));
    }

    private static void mostrar(Window duenio, String titulo, Component contenido) {
        JDialog d = new JDialog(duenio, titulo, JDialog.ModalityType.MODELESS);
        d.setIconImages(Estilo.iconos());
        JButton cerrar = new JButton("Cerrar");
        cerrar.addActionListener(e -> d.dispose());
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        botones.add(cerrar);
        JPanel raiz = new JPanel(new BorderLayout());
        raiz.setBorder(BorderFactory.createEmptyBorder(6, 6, 0, 6));
        raiz.add(contenido, BorderLayout.CENTER);
        raiz.add(botones, BorderLayout.SOUTH);
        d.setContentPane(raiz);
        d.getRootPane().setDefaultButton(cerrar);
        d.pack();
        d.setLocationRelativeTo(duenio);
        d.setVisible(true);
    }
}
