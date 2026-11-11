package packsong.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingWorker;
import packsong.modelo.Capacidad;
import packsong.modelo.Producto;
import packsong.motor.MotorException;
import packsong.motor.MotorMercury;
import packsong.motor.Veredicto;

/**
 * Ventana 5: modo juego (requerimientos RF10, RF11 y RF12).
 *
 * <p>El usuario arrastra cada paquete a una bolsa abierta o a la casilla
 * "bolsa nueva". Al soltarlo, la ventana <b>no decide nada</b>: le pregunta a
 * Mercury con una consulta {@code verificar(...)} si el movimiento cumple
 * las reglas R1 a R7. Si es válido, el paquete pasa a la bolsa y cuenta
 * como acierto; si no, regresa a la lista, cuenta como error y se muestra el
 * motivo que devolvió Mercury.</p>
 */
public class VentanaJuego extends JFrame {

    private final MotorMercury motor;
    private final Capacidad capacidad;
    private final List<Producto> compra;
    private final MotorMercury.Empacado solucion;

    /** Paquetes que faltan por empacar, por identificador. */
    private final Map<String, Paquete> pendientes = new LinkedHashMap<>();
    /** Contenido de cada bolsa abierta, de abajo hacia arriba. */
    private final List<List<Producto>> bolsas = new ArrayList<>();
    private final List<VistaBolsa> vistasBolsas = new ArrayList<>();

    private int aciertos;
    private int errores;
    private boolean verificando;

    private final JLabel marcador = new JLabel();
    private final JPanel panelPaquetes = new JPanel(new WrapLayout(FlowLayout.LEFT, 10, 10));
    private final JPanel panelBolsas = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 8));
    private final JLabel mensaje = new JLabel(" ");
    private VistaBolsa vistaNueva;

    /**
     * @param motor     motor de Mercury
     * @param capacidad capacidad de las bolsas
     * @param compra    productos capturados en la ventana principal
     * @param solucion  empacado automático de la misma compra (para "Ver solución")
     */
    public VentanaJuego(MotorMercury motor, Capacidad capacidad, List<Producto> compra,
                        MotorMercury.Empacado solucion) {
        super("Modo juego — Empaca tú la compra");
        this.motor = motor;
        this.capacidad = capacidad;
        this.compra = List.copyOf(compra);
        this.solucion = solucion;
        setIconImages(Estilo.iconos());
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        // Marcador
        marcador.setFont(Estilo.fuente(Font.PLAIN, 15f));
        marcador.setBorder(BorderFactory.createEmptyBorder(10, 14, 6, 14));

        // Productos por empacar
        JScrollPane scrollPaquetes = new JScrollPane(panelPaquetes,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPaquetes.setBorder(BorderFactory.createEmptyBorder());
        scrollPaquetes.getVerticalScrollBar().setUnitIncrement(16);
        scrollPaquetes.setPreferredSize(new Dimension(900, 150));
        JPanel grupoPaquetes = new JPanel(new BorderLayout());
        grupoPaquetes.setBorder(Estilo.grupo("Productos por empacar (arrastra un paquete a una bolsa)"));
        grupoPaquetes.add(scrollPaquetes, BorderLayout.CENTER);

        // Bolsas
        JScrollPane scrollBolsas = new JScrollPane(panelBolsas,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scrollBolsas.setBorder(BorderFactory.createEmptyBorder());
        scrollBolsas.getHorizontalScrollBar().setUnitIncrement(24);
        JPanel grupoBolsas = new JPanel(new BorderLayout());
        grupoBolsas.setBorder(Estilo.grupo("Bolsas"));
        grupoBolsas.add(scrollBolsas, BorderLayout.CENTER);

        // Mensaje
        mensaje.setFont(Estilo.fuente(Font.PLAIN, 13.5f));
        mensaje.setVerticalAlignment(JLabel.TOP);
        mensaje.setPreferredSize(new Dimension(400, 42)); // espacio para dos líneas
        JPanel grupoMensaje = new JPanel(new BorderLayout());
        grupoMensaje.setBorder(Estilo.grupo("Mensaje"));
        grupoMensaje.add(mensaje, BorderLayout.CENTER);

        // Botones
        JButton reiniciar = new JButton("Reiniciar");
        JButton verSolucion = new JButton("Ver solución");
        JButton regresar = new JButton("Regresar");
        reiniciar.addActionListener(e -> reiniciar());
        verSolucion.addActionListener(e -> verSolucion());
        regresar.addActionListener(e -> dispose());
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        botones.add(reiniciar);
        botones.add(verSolucion);
        botones.add(regresar);

        JLabel estado = new JLabel("Cada vez que se suelta un paquete, el motor de Mercury "
                + "comprueba si puede ir en esa bolsa.");
        Estilo.barraDeEstado(estado);

        JPanel centro = new JPanel();
        centro.setLayout(new BoxLayout(centro, BoxLayout.Y_AXIS));
        centro.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
        centro.add(grupoPaquetes);
        centro.add(Box.createVerticalStrut(8));
        centro.add(grupoBolsas);
        centro.add(Box.createVerticalStrut(8));
        centro.add(grupoMensaje);

        JPanel sur = new JPanel(new BorderLayout());
        sur.add(botones, BorderLayout.NORTH);
        sur.add(estado, BorderLayout.SOUTH);

        JPanel raiz = new JPanel(new BorderLayout());
        raiz.add(marcador, BorderLayout.NORTH);
        raiz.add(centro, BorderLayout.CENTER);
        raiz.add(sur, BorderLayout.SOUTH);
        setContentPane(raiz);
        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);

        reiniciar();
        int altoBolsa = VistaBolsa.nueva(capacidad).getPreferredSize().height;
        setSize(1040, Math.min(900, 490 + altoBolsa));
        setMinimumSize(new Dimension(760, 560));
    }

    // ------------------------------------------------------------------
    // Partida
    // ------------------------------------------------------------------

    /** Deja la partida como al principio: todos los paquetes y ninguna bolsa. */
    private void reiniciar() {
        if (verificando) {
            return;
        }
        aciertos = 0;
        errores = 0;
        pendientes.clear();
        bolsas.clear();
        int n = 0;
        for (Producto p : compra) {
            String id = Integer.toString(n++);
            pendientes.put(id, new Paquete(id, p));
        }
        mostrarMensaje("Arrastra cada paquete a una bolsa. Empieza soltando uno en «+ Bolsa nueva».",
                Color.DARK_GRAY);
        reconstruir();
    }

    /** Vuelve a dibujar paquetes y bolsas a partir del estado. */
    private void reconstruir() {
        panelPaquetes.removeAll();
        for (Paquete p : pendientes.values()) {
            panelPaquetes.add(p);
        }
        if (pendientes.isEmpty()) {
            JLabel listo = new JLabel("¡No quedan productos por empacar!");
            listo.setFont(Estilo.fuente(Font.BOLD, 14f));
            listo.setForeground(Estilo.EXITO);
            panelPaquetes.add(listo);
        }

        panelBolsas.removeAll();
        vistasBolsas.clear();
        for (int i = 0; i < bolsas.size(); i++) {
            final int indice = i;
            VistaBolsa vista = new VistaBolsa("Bolsa " + (i + 1), bolsas.get(i), capacidad);
            vista.aceptarPaquetes(id -> soltar(id, indice));
            vistasBolsas.add(vista);
            panelBolsas.add(vista);
        }
        vistaNueva = VistaBolsa.nueva(capacidad);
        vistaNueva.aceptarPaquetes(id -> soltar(id, -1));
        panelBolsas.add(vistaNueva);

        actualizarMarcador();
        panelPaquetes.revalidate();
        panelPaquetes.repaint();
        panelBolsas.revalidate();
        panelBolsas.repaint();
    }

    private void actualizarMarcador() {
        marcador.setText("<html>Aciertos: <b><font color='#2E7D32'>" + aciertos
                + "</font></b> &nbsp;|&nbsp; Errores: <b><font color='#C62828'>" + errores
                + "</font></b> &nbsp;|&nbsp; Productos por empacar: <b>" + pendientes.size()
                + "</b> &nbsp;|&nbsp; Bolsas abiertas: <b>" + bolsas.size() + "</b></html>");
    }

    /**
     * Se llama cuando el usuario suelta un paquete.
     *
     * @param id     identificador del paquete
     * @param indice índice de la bolsa, o -1 para una bolsa nueva
     */
    private void soltar(String id, int indice) {
        Paquete paquete = pendientes.get(id);
        if (paquete == null || verificando) {
            return;
        }
        Producto producto = paquete.producto();
        List<Producto> contenido = indice < 0 ? List.of() : List.copyOf(bolsas.get(indice));
        String nombreBolsa = indice < 0 ? "una bolsa nueva" : "la Bolsa " + (indice + 1);
        VistaBolsa vista = indice < 0 ? vistaNueva : vistasBolsas.get(indice);

        bloquear(true);
        mostrarMensaje("Consultando a Mercury si «" + producto.nombre() + "» puede ir en "
                + nombreBolsa + "…", Estilo.TEXTO_SUAVE);

        new SwingWorker<Veredicto, Void>() {
            @Override
            protected Veredicto doInBackground() throws MotorException {
                return motor.verificar(capacidad, producto, contenido);
            }

            @Override
            protected void done() {
                bloquear(false);
                Veredicto v;
                try {
                    v = get();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                } catch (ExecutionException e) {
                    String msg = e.getCause() != null ? e.getCause().getMessage() : e.getMessage();
                    mostrarMensaje("No se pudo consultar al motor: " + msg, Estilo.ERROR);
                    JOptionPane.showMessageDialog(VentanaJuego.this, msg, "Error",
                            JOptionPane.ERROR_MESSAGE);
                    return;
                }
                aplicarVeredicto(id, indice, producto, nombreBolsa, vista, v);
            }
        }.execute();
    }

    private void aplicarVeredicto(String id, int indice, Producto producto, String nombreBolsa,
                                  VistaBolsa vista, Veredicto v) {
        if (v.valido()) {
            aciertos++;
            pendientes.remove(id);
            if (indice < 0) {
                List<Producto> nueva = new ArrayList<>();
                nueva.add(producto);
                bolsas.add(nueva);
                nombreBolsa = "la Bolsa " + bolsas.size();
            } else {
                bolsas.get(indice).add(producto);
            }
            reconstruir();
            int destino = indice < 0 ? bolsas.size() - 1 : indice;
            vistasBolsas.get(destino).destellar(Estilo.EXITO);
            mostrarMensaje("Correcto: «" + producto.nombre() + "» se quedó en " + nombreBolsa + ".",
                    Estilo.EXITO);
            if (pendientes.isEmpty()) {
                terminar();
            }
        } else {
            errores++;
            actualizarMarcador();
            vista.destellar(Estilo.ERROR);
            mostrarMensaje("Incorrecto: «" + producto.nombre() + "» no puede ir en " + nombreBolsa
                    + ". " + v.motivo(), Estilo.ERROR);
        }
    }

    private void terminar() {
        int optimas = solucion.bolsas().size();
        String comparacion;
        if (bolsas.size() < optimas) {
            comparacion = "¡Usaste menos bolsas que el empacado automático (" + optimas + ")!";
        } else if (bolsas.size() == optimas) {
            comparacion = "Usaste las mismas bolsas que el empacado automático.";
        } else {
            comparacion = "El empacado automático usa " + optimas + " bolsa(s).";
        }
        mostrarMensaje("¡Compra empacada! Usaste " + bolsas.size() + " bolsa(s). " + comparacion,
                Estilo.EXITO);
        JOptionPane.showMessageDialog(this,
                "<html><b>¡Terminaste de empacar!</b><br><br>"
                        + "Aciertos: " + aciertos + "<br>Errores: " + errores + "<br>"
                        + "Bolsas usadas: " + bolsas.size() + "<br><br>" + comparacion + "</html>",
                "Fin del juego", JOptionPane.INFORMATION_MESSAGE, Estilo.icono(64));
    }

    private void verSolucion() {
        new VentanaResultado(this, "Solución del empacado automático", capacidad, solucion, null)
                .setVisible(true);
    }

    private void bloquear(boolean valor) {
        verificando = valor;
        for (Paquete p : pendientes.values()) {
            p.setHabilitado(!valor);
        }
        setCursor(valor ? Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR) : null);
    }

    private void mostrarMensaje(String texto, Color color) {
        mensaje.setText("<html>" + VistaBolsa.escaparHtml(texto) + "</html>");
        mensaje.setForeground(color);
    }

    // ------------------------------------------------------------------
    // Para generar las capturas del manual
    // ------------------------------------------------------------------

    /** Coloca un producto sin consultar al motor (solo para capturas). */
    void colocarSinVerificar(int indicePendiente, int indiceBolsa) {
        String id = new ArrayList<>(pendientes.keySet()).get(indicePendiente);
        Producto p = pendientes.remove(id).producto();
        if (indiceBolsa >= bolsas.size()) {
            bolsas.add(new ArrayList<>());
        }
        bolsas.get(indiceBolsa).add(p);
        aciertos++;
        reconstruir();
    }

    /** Muestra un error como si Mercury lo hubiera devuelto (solo para capturas). */
    void simularError(String texto) {
        errores++;
        actualizarMarcador();
        mostrarMensaje(texto, Estilo.ERROR);
    }
}
