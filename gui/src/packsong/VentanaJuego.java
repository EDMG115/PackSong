package packsong;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.datatransfer.DataFlavor;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.TransferHandler;

/*
 * Modo juego: el usuario arrastra cada paquete a una bolsa.
 * Al soltar un paquete, esta ventana no decide nada: le pregunta a Mercury
 * con una consulta verificar(...) si el movimiento cumple las reglas. Si es
 * válido el paquete se queda en la bolsa; si no, regresa a la lista y se
 * muestra el motivo que dio el motor.
 */
class VentanaJuego extends JFrame {

    private final VentanaPrincipal principal;
    private final List<Producto> compra;
    private final int solucionBolsas; // bolsas del empacado automático

    private final List<Producto> pendientes = new ArrayList<>();
    private final List<List<Producto>> bolsas = new ArrayList<>();
    private int aciertos;
    private int errores;

    private final JLabel marcador = new JLabel();
    private final JPanel panelPaquetes = new JPanel(new GridLayout(0, 5, 8, 8));
    private final JPanel panelBolsas = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
    private final JLabel mensaje = new JLabel(" ");

    // Arma la ventana: marcador, paquetes, bolsas, mensaje y botones.
    VentanaJuego(VentanaPrincipal principal, List<Producto> compra, List<List<Producto>> solucion) {
        super("Modo juego — Empaca tú la compra");
        this.principal = principal;
        this.compra = compra;
        this.solucionBolsas = solucion.size();
        setIconImage(VentanaPrincipal.ICONO);

        marcador.setBorder(BorderFactory.createEmptyBorder(8, 10, 4, 10));
        marcador.setFont(marcador.getFont().deriveFont(15f));

        panelPaquetes.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        JScrollPane scrollPaquetes = new JScrollPane(panelPaquetes);
        scrollPaquetes.setBorder(BorderFactory.createTitledBorder(
                "Productos por empacar (arrastra un paquete a una bolsa)"));
        scrollPaquetes.setPreferredSize(new java.awt.Dimension(900, 150));

        JScrollPane scrollBolsas = new JScrollPane(panelBolsas);
        scrollBolsas.setBorder(BorderFactory.createTitledBorder("Bolsas"));

        mensaje.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Mensaje"), BorderFactory.createEmptyBorder(4, 6, 8, 6)));

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        botones.add(VentanaPrincipal.boton("Reiniciar", e -> reiniciar()));
        botones.add(VentanaPrincipal.boton("Ver solución", e -> verSolucion()));
        botones.add(VentanaPrincipal.boton("Regresar", e -> dispose()));

        JPanel arriba = new JPanel(new BorderLayout());
        arriba.add(marcador, BorderLayout.NORTH);
        arriba.add(scrollPaquetes, BorderLayout.CENTER);
        JPanel abajo = new JPanel(new BorderLayout());
        abajo.add(mensaje, BorderLayout.CENTER);
        abajo.add(botones, BorderLayout.SOUTH);

        add(arriba, BorderLayout.NORTH);
        add(scrollBolsas, BorderLayout.CENTER);
        add(abajo, BorderLayout.SOUTH);

        reiniciar();
        setSize(1040, 800);
        setLocationRelativeTo(principal);
    }

    // Todos los paquetes vuelven a la lista y se quitan las bolsas.
    void reiniciar() {
        pendientes.clear();
        pendientes.addAll(compra);
        bolsas.clear();
        aciertos = 0;
        errores = 0;
        mostrar("Arrastra cada paquete a una bolsa. Empieza soltando uno en «+ Bolsa nueva».", Color.DARK_GRAY);
        dibujar();
    }

    // Vuelve a dibujar paquetes, bolsas y marcador según el estado del juego.
    private void dibujar() {
        panelPaquetes.removeAll();
        for (int i = 0; i < pendientes.size(); i++) {
            panelPaquetes.add(crearPaquete(pendientes.get(i), i));
        }

        panelBolsas.removeAll();
        for (int i = 0; i < bolsas.size(); i++) {
            panelBolsas.add(crearDestino(new PanelBolsa("Bolsa " + (i + 1), bolsas.get(i),
                    principal.pesoMax, principal.productosMax, false), i));
        }
        panelBolsas.add(crearDestino(new PanelBolsa("+ Bolsa nueva", List.of(),
                principal.pesoMax, principal.productosMax, true), -1));

        marcador.setText("<html>Aciertos: <b>" + aciertos + "</b> &nbsp;|&nbsp; Errores: <b>" + errores
                + "</b> &nbsp;|&nbsp; Productos por empacar: <b>" + pendientes.size() + "</b></html>");
        revalidate();
        repaint();
    }

    // Paquete que se puede arrastrar; al soltarlo envía su posición en la lista de pendientes.
    private JLabel crearPaquete(Producto p, int indice) {
        JLabel paquete = new JLabel("<html><center><b>" + p.nombre() + "</b><br>" + p.categoria()
                + " · " + p.peso() + " g" + (p.fragil() ? "<br><font color='red'>FRÁGIL</font>" : "")
                + "</center></html>", JLabel.CENTER);
        paquete.setOpaque(true);
        paquete.setBackground(p.categoria().claro());
        paquete.setBorder(BorderFactory.createCompoundBorder(
                p.fragil() ? BorderFactory.createDashedBorder(p.categoria().color, 2, 4, 3, true)
                        : BorderFactory.createLineBorder(p.categoria().color, 2, true),
                BorderFactory.createEmptyBorder(4, 4, 4, 4)));
        paquete.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        paquete.setName(String.valueOf(indice));
        paquete.setTransferHandler(new TransferHandler("name"));
        paquete.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                JComponent c = (JComponent) e.getSource();
                c.getTransferHandler().exportAsDrag(c, e, TransferHandler.COPY);
            }
        });
        return paquete;
    }

    // Hace que la bolsa acepte paquetes soltados encima; el índice -1 es la bolsa nueva.
    private PanelBolsa crearDestino(PanelBolsa bolsa, int indiceBolsa) {
        bolsa.setTransferHandler(new TransferHandler() {
            @Override
            public boolean canImport(TransferSupport soporte) {
                return true;
            }

            @Override
            public boolean importData(TransferSupport soporte) {
                try {
                    DataFlavor tipo = soporte.getDataFlavors()[0];
                    Object dato = soporte.getTransferable().getTransferData(tipo);
                    soltar(Integer.parseInt(dato.toString()), indiceBolsa);
                    return true;
                } catch (Exception e) {
                    return false;
                }
            }
        });
        return bolsa;
    }

    // Se llama al soltar un paquete en una bolsa y le pregunta a Mercury si el movimiento es válido.
    void soltar(int indicePaquete, int indiceBolsa) {
        Producto producto = pendientes.get(indicePaquete);
        List<Producto> contenido = indiceBolsa < 0 ? List.of() : bolsas.get(indiceBolsa);
        String nombreBolsa = indiceBolsa < 0 ? "una bolsa nueva" : "la Bolsa " + (indiceBolsa + 1);

        String motivo;
        try {
            motivo = Motor.verificar(principal.pesoMax, principal.productosMax, producto, contenido);
        } catch (Exception e) {
            mostrar("No se pudo consultar al motor: " + e.getMessage(), Color.RED);
            return;
        }

        if (motivo == null) { // válido
            aciertos++;
            pendientes.remove(indicePaquete);
            if (indiceBolsa < 0) {
                bolsas.add(new ArrayList<>(List.of(producto)));
            } else {
                bolsas.get(indiceBolsa).add(producto);
            }
            mostrar("Correcto: «" + producto.nombre() + "» se quedó en " + nombreBolsa + ".",
                    new Color(0x2E7D32));
        } else { // inválido: el paquete se queda en la lista
            errores++;
            mostrar("Incorrecto: «" + producto.nombre() + "» no puede ir en " + nombreBolsa + ". "
                    + motivo, new Color(0xC62828));
        }
        dibujar();

        if (pendientes.isEmpty()) {
            JOptionPane.showMessageDialog(this, "¡Terminaste de empacar!\n\nAciertos: " + aciertos
                    + "\nErrores: " + errores + "\nBolsas usadas: " + bolsas.size()
                    + "\nBolsas del empacado automático: " + solucionBolsas,
                    "Fin del juego", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    // Muestra el empacado automático de la misma compra.
    void verSolucion() {
        try {
            List<List<Producto>> solucion = Motor.empacar(principal.pesoMax, principal.productosMax, compra);
            new VentanaResultado(principal, "Solución del empacado automático", solucion,
                    principal.pesoMax, principal.productosMax, false).setVisible(true);
        } catch (Exception e) {
            mostrar(e.getMessage(), Color.RED);
        }
    }

    // Muestra un texto en el área de mensajes con el color indicado.
    private void mostrar(String texto, Color color) {
        mensaje.setText("<html>" + texto + "</html>");
        mensaje.setForeground(color);
    }
}
