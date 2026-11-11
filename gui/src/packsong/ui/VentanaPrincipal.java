package packsong.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import javax.swing.AbstractAction;
import javax.swing.Action;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableColumnModel;
import packsong.modelo.Capacidad;
import packsong.modelo.Categoria;
import packsong.modelo.Producto;
import packsong.motor.ArchivoCompra;
import packsong.motor.MotorException;
import packsong.motor.MotorMercury;

/**
 * Ventana 1: captura de productos (ventana principal, {@link JFrame}).
 *
 * <p>Cubre los requerimientos RF01 a RF05, RF08 y RF09, y abre las demás
 * ventanas. Solo valida el <b>formato</b> de lo que se captura (nombre no
 * vacío, peso entero positivo); las reglas de empacado las aplica Mercury.</p>
 */
public class VentanaPrincipal extends JFrame {

    private final MotorMercury motor;
    private Capacidad capacidad = Capacidad.POR_OMISION;

    private final ModeloTablaProductos modelo = new ModeloTablaProductos();
    private final JTable tabla = new JTable(modelo);

    private final JTextField campoNombre = new JTextField(22);
    private final JComboBox<Categoria> campoCategoria = new JComboBox<>(Categoria.values());
    private final JTextField campoPeso = new JTextField(8);
    private final JCheckBox campoFragil = new JCheckBox("Sí");

    private final JLabel estado = new JLabel();
    private final JLabel estadoMotor = new JLabel();

    private final Action accionAgregar = accion("Agregar", e -> agregar());
    private final Action accionEliminar = accion("Eliminar seleccionado", e -> eliminarSeleccionado());
    private final Action accionLimpiar = accion("Limpiar lista", e -> limpiarLista());
    private final Action accionConfigurar = accion("Configurar bolsa…", e -> configurarBolsa());
    private final Action accionJuego = accion("Modo juego", e -> modoJuego());
    private final Action accionEmpacar = accion("Empacar", e -> empacar());
    private final Action accionNueva = accion("Nueva compra", e -> nuevaCompra(true));

    private boolean ocupado;

    public VentanaPrincipal(MotorMercury motor) {
        super("PackSong — Empacador de productos");
        this.motor = motor;
        setIconImages(Estilo.iconos());
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        setJMenuBar(crearMenu());

        JPanel centro = new JPanel(new BorderLayout(0, 10));
        centro.setBorder(BorderFactory.createEmptyBorder(10, 12, 6, 12));
        centro.add(crearFormulario(), BorderLayout.NORTH);
        centro.add(crearTabla(), BorderLayout.CENTER);
        centro.add(crearBotonesPrincipales(), BorderLayout.SOUTH);

        JPanel barra = new JPanel(new BorderLayout());
        barra.add(estado, BorderLayout.CENTER);
        barra.add(estadoMotor, BorderLayout.EAST);
        Estilo.barraDeEstado(barra);
        estado.setFont(Estilo.fuente(Font.PLAIN, 12f));
        estadoMotor.setFont(Estilo.fuente(Font.PLAIN, 12f));

        JPanel raiz = new JPanel(new BorderLayout());
        raiz.add(centro, BorderLayout.CENTER);
        raiz.add(barra, BorderLayout.SOUTH);
        setContentPane(raiz);

        modelo.addTableModelListener(e -> actualizarEstado());
        tabla.getSelectionModel().addListSelectionListener(e -> actualizarAcciones());
        actualizarEstado();

        setSize(820, 640);
        setMinimumSize(getSize());
        setLocationRelativeTo(null);
        campoNombre.requestFocusInWindow();
    }

    // ==================================================================
    // Construcción de la interfaz
    // ==================================================================

    private JMenuBar crearMenu() {
        JMenuBar barra = new JMenuBar();

        JMenu archivo = new JMenu("Archivo");
        archivo.setMnemonic(KeyEvent.VK_A);
        archivo.add(item(accionNueva, KeyEvent.VK_N, InputEvent.CTRL_DOWN_MASK));
        archivo.add(item(accion("Abrir compra…", e -> abrirCompra()), KeyEvent.VK_O, InputEvent.CTRL_DOWN_MASK));
        archivo.add(item(accion("Guardar compra…", e -> guardarCompra()), KeyEvent.VK_S, InputEvent.CTRL_DOWN_MASK));
        archivo.addSeparator();
        archivo.add(item(accion("Cargar compra de ejemplo", e -> cargarEjemplo()), 0, 0));
        archivo.addSeparator();
        archivo.add(item(accion("Salir", e -> dispose()), KeyEvent.VK_Q, InputEvent.CTRL_DOWN_MASK));

        JMenu bolsas = new JMenu("Bolsas");
        bolsas.setMnemonic(KeyEvent.VK_B);
        bolsas.add(item(accionConfigurar, 0, 0));
        bolsas.addSeparator();
        bolsas.add(item(accionEmpacar, KeyEvent.VK_F5, 0));
        bolsas.add(item(accionJuego, KeyEvent.VK_F6, 0));

        JMenu ayuda = new JMenu("Ayuda");
        ayuda.setMnemonic(KeyEvent.VK_Y);
        ayuda.add(item(accion("Reglas de empacado", e -> Dialogos.reglas(this)), KeyEvent.VK_F1, 0));
        ayuda.add(item(accion("Bitácora del motor", e -> new DialogoBitacora(this, motor).setVisible(true)),
                KeyEvent.VK_B, InputEvent.CTRL_DOWN_MASK));
        ayuda.add(item(accion("Ubicar motor de Mercury…", e -> ubicarMotor()), 0, 0));
        ayuda.addSeparator();
        ayuda.add(item(accion("Acerca de PackSong", e -> Dialogos.acercaDe(this)), 0, 0));

        barra.add(archivo);
        barra.add(bolsas);
        barra.add(ayuda);
        return barra;
    }

    private JPanel crearFormulario() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(Estilo.grupo("Nuevo producto"));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 8);
        c.anchor = GridBagConstraints.WEST;

        c.gridx = 0;
        c.gridy = 0;
        p.add(etiqueta("Nombre:", campoNombre, KeyEvent.VK_N), c);
        c.gridx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        p.add(campoNombre, c);
        c.gridx = 2;
        c.fill = GridBagConstraints.NONE;
        c.weightx = 0;
        p.add(etiqueta("Categoría:", campoCategoria, KeyEvent.VK_C), c);
        c.gridx = 3;
        c.gridwidth = 2;
        c.fill = GridBagConstraints.HORIZONTAL;
        p.add(campoCategoria, c);

        c.gridwidth = 1;
        c.gridx = 0;
        c.gridy = 1;
        c.fill = GridBagConstraints.NONE;
        p.add(etiqueta("Peso (g):", campoPeso, KeyEvent.VK_P), c);
        c.gridx = 1;
        p.add(campoPeso, c);
        c.gridx = 2;
        p.add(etiqueta("Frágil:", campoFragil, KeyEvent.VK_F), c);
        c.gridx = 3;
        p.add(campoFragil, c);
        c.gridx = 4;
        c.anchor = GridBagConstraints.EAST;
        JButton agregar = new JButton(accionAgregar);
        p.add(agregar, c);

        campoCategoria.setRenderer(new RenderCategoria());
        campoNombre.setToolTipText("Nombre del producto (máximo " + Producto.LONGITUD_MAXIMA_NOMBRE + " caracteres)");
        campoPeso.setToolTipText("Peso en gramos: número entero mayor que cero");
        campoFragil.setToolTipText("Márcalo si el producto se daña con peso encima (huevos, vidrio…)");
        // Enter en cualquier campo agrega el producto.
        campoNombre.addActionListener(e -> agregar());
        campoPeso.addActionListener(e -> agregar());
        return p;
    }

    private JPanel crearTabla() {
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setRowHeight(24);
        tabla.setFillsViewportHeight(true);
        tabla.getTableHeader().setReorderingAllowed(false);
        tabla.setDefaultRenderer(Categoria.class, new RenderCategoria());
        DefaultTableCellRenderer centrado = new DefaultTableCellRenderer();
        centrado.setHorizontalAlignment(SwingConstants.CENTER);
        TableColumnModel cols = tabla.getColumnModel();
        cols.getColumn(0).setMaxWidth(45);
        cols.getColumn(1).setPreferredWidth(240);
        cols.getColumn(2).setPreferredWidth(170);
        cols.getColumn(3).setPreferredWidth(90);
        cols.getColumn(4).setPreferredWidth(70);
        cols.getColumn(4).setCellRenderer(centrado);
        tabla.getInputMap(JComponent.WHEN_FOCUSED)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0), "eliminar");
        tabla.getActionMap().put("eliminar", accionEliminar);

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botones.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        botones.add(new JButton(accionEliminar));
        botones.add(new JButton(accionLimpiar));

        JPanel p = new JPanel(new BorderLayout());
        p.setBorder(Estilo.grupo("Productos de la compra"));
        p.add(new JScrollPane(tabla), BorderLayout.CENTER);
        p.add(botones, BorderLayout.SOUTH);
        return p;
    }

    private JPanel crearBotonesPrincipales() {
        JButton empacar = new JButton(accionEmpacar);
        empacar.setFont(empacar.getFont().deriveFont(Font.BOLD));
        empacar.setToolTipText("Reparte la compra en bolsas con el motor de Mercury (F5)");
        JButton juego = new JButton(accionJuego);
        juego.setToolTipText("Empaca tú la compra arrastrando paquetes; Mercury revisa cada movimiento (F6)");
        JButton configurar = new JButton(accionConfigurar);
        configurar.setToolTipText("Cambia el límite de peso y el máximo de productos por bolsa");

        JPanel p = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        p.add(configurar);
        p.add(juego);
        p.add(empacar);
        return p;
    }

    // ==================================================================
    // Captura (RF01, RF02, RF03)
    // ==================================================================

    private void agregar() {
        String nombre = campoNombre.getText().strip();
        if (nombre.isEmpty()) {
            error("Escribe el nombre del producto.", campoNombre);
            return;
        }
        if (nombre.length() > Producto.LONGITUD_MAXIMA_NOMBRE) {
            error("El nombre no puede tener más de " + Producto.LONGITUD_MAXIMA_NOMBRE + " caracteres.",
                    campoNombre);
            return;
        }
        String textoPeso = campoPeso.getText().strip();
        int peso;
        try {
            peso = Integer.parseInt(textoPeso);
        } catch (NumberFormatException e) {
            error("El peso debe ser un número entero de gramos, por ejemplo 1000.", campoPeso);
            return;
        }
        if (peso <= 0) {
            error("El peso debe ser mayor que cero.", campoPeso);
            return;
        }
        Categoria categoria = (Categoria) campoCategoria.getSelectedItem();
        modelo.agregar(new Producto(nombre, categoria, peso, campoFragil.isSelected()));
        int fila = modelo.getRowCount() - 1;
        tabla.scrollRectToVisible(tabla.getCellRect(fila, 0, true));

        campoNombre.setText("");
        campoPeso.setText("");
        campoFragil.setSelected(false);
        campoNombre.requestFocusInWindow();
    }

    private void eliminarSeleccionado() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            return;
        }
        modelo.eliminar(tabla.convertRowIndexToModel(fila));
        if (modelo.getRowCount() > 0) {
            int nueva = Math.min(fila, modelo.getRowCount() - 1);
            tabla.setRowSelectionInterval(nueva, nueva);
        }
    }

    private void limpiarLista() {
        if (modelo.getRowCount() == 0) {
            return;
        }
        int r = JOptionPane.showConfirmDialog(this, "¿Quitar los " + modelo.getRowCount()
                + " productos de la lista?", "Limpiar lista", JOptionPane.YES_NO_OPTION);
        if (r == JOptionPane.YES_OPTION) {
            modelo.limpiar();
        }
    }

    /** RF09: empieza una compra nueva sin cerrar la aplicación. */
    private void nuevaCompra(boolean preguntar) {
        if (preguntar && modelo.getRowCount() > 0) {
            int r = JOptionPane.showConfirmDialog(this,
                    "Se borrará la lista actual. ¿Empezar una compra nueva?",
                    "Nueva compra", JOptionPane.YES_NO_OPTION);
            if (r != JOptionPane.YES_OPTION) {
                return;
            }
        }
        modelo.limpiar();
        campoNombre.setText("");
        campoPeso.setText("");
        campoFragil.setSelected(false);
        campoCategoria.setSelectedIndex(0);
        campoNombre.requestFocusInWindow();
    }

    /** Compra del ejemplo de la sección 6.1 de la documentación técnica. */
    private void cargarEjemplo() {
        if (!confirmarReemplazo()) {
            return;
        }
        modelo.reemplazarTodo(ejemplo());
    }

    static List<Producto> ejemplo() {
        return List.of(
                new Producto("Cloro 1 L", Categoria.LIMPIEZA, 1100, false),
                new Producto("Pollo crudo", Categoria.CARNES_CRUDAS, 900, false),
                new Producto("Manzanas", Categoria.FRUTAS_VERDURAS, 800, false),
                new Producto("Huevos (12)", Categoria.ABARROTES, 700, true),
                new Producto("Leche 1 L", Categoria.FRIOS, 1000, false));
    }

    // ==================================================================
    // Bolsa (RF04)
    // ==================================================================

    private void configurarBolsa() {
        DialogoCapacidad.mostrar(this, capacidad).ifPresent(nueva -> {
            capacidad = nueva;
            actualizarEstado();
        });
    }

    // ==================================================================
    // Empacado (RF05 a RF08) y modo juego (RF10 a RF12)
    // ==================================================================

    private void empacar() {
        consultarEmpacado(empacado -> new VentanaResultado(this, "Resultado del empacado",
                capacidad, empacado, () -> nuevaCompra(false)).setVisible(true));
    }

    private void modoJuego() {
        // Antes de jugar se pide el empacado automático: si la compra no se
        // puede empacar (por ejemplo, un producto rebasa el límite), el
        // juego tampoco podría terminarse. Además sirve para "Ver solución".
        List<Producto> compra = modelo.productos();
        Capacidad cap = capacidad;
        consultarEmpacado(solucion -> {
            VentanaJuego juego = new VentanaJuego(motor, cap, compra, solucion);
            juego.setLocationRelativeTo(this);
            juego.setVisible(true);
        });
    }

    /** Pide a Mercury el empacado en segundo plano y, si sale bien, llama a {@code alTerminar}. */
    private void consultarEmpacado(Consumer<MotorMercury.Empacado> alTerminar) {
        if (ocupado) {
            return;
        }
        List<Producto> productos = modelo.productos();
        if (productos.isEmpty()) {
            error("La lista de productos está vacía. Agrega al menos un producto.", campoNombre);
            return;
        }
        if (!motor.disponible() && !ofrecerUbicarMotor()) {
            return;
        }
        Capacidad cap = capacidad;
        ponerOcupado(true);
        new SwingWorker<MotorMercury.Empacado, Void>() {
            @Override
            protected MotorMercury.Empacado doInBackground() throws MotorException {
                return motor.empacar(cap, productos);
            }

            @Override
            protected void done() {
                ponerOcupado(false);
                try {
                    alTerminar.accept(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    mostrarErrorMotor(e.getCause());
                }
            }
        }.execute();
    }

    private void mostrarErrorMotor(Throwable t) {
        if (t instanceof MotorException me && me.reportadoPorMotor()) {
            // Aviso de Mercury: los datos no se pueden empacar (RF08).
            JOptionPane.showMessageDialog(this, me.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        } else {
            String msg = t == null ? "Error desconocido." : t.getMessage();
            JOptionPane.showMessageDialog(this, msg, "Error del motor de Mercury",
                    JOptionPane.ERROR_MESSAGE);
        }
        actualizarEstado();
    }

    // ==================================================================
    // Archivos y motor
    // ==================================================================

    private void abrirCompra() {
        if (!confirmarReemplazo()) {
            return;
        }
        JFileChooser fc = selectorCompras();
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path archivo = fc.getSelectedFile().toPath();
        try {
            ArchivoCompra.Contenido c = ArchivoCompra.abrir(archivo);
            capacidad = c.capacidad();
            modelo.reemplazarTodo(c.productos());
            actualizarEstado();
        } catch (IOException | MotorException e) {
            JOptionPane.showMessageDialog(this, "No se pudo abrir «" + archivo.getFileName() + "»:\n"
                    + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void guardarCompra() {
        if (modelo.getRowCount() == 0) {
            error("No hay productos que guardar.", campoNombre);
            return;
        }
        JFileChooser fc = selectorCompras();
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path archivo = fc.getSelectedFile().toPath();
        if (!archivo.getFileName().toString().contains(".")) {
            archivo = archivo.resolveSibling(archivo.getFileName() + "." + ArchivoCompra.EXTENSION);
        }
        if (Files.exists(archivo)) {
            int r = JOptionPane.showConfirmDialog(this, "«" + archivo.getFileName()
                    + "» ya existe. ¿Reemplazarlo?", "Guardar compra", JOptionPane.YES_NO_OPTION);
            if (r != JOptionPane.YES_OPTION) {
                return;
            }
        }
        try {
            ArchivoCompra.guardar(archivo, capacidad, modelo.productos());
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "No se pudo guardar:\n" + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static JFileChooser selectorCompras() {
        JFileChooser fc = new JFileChooser();
        fc.setFileFilter(new FileNameExtensionFilter("Compras de PackSong (*.compra)",
                ArchivoCompra.EXTENSION, "txt"));
        return fc;
    }

    private boolean ofrecerUbicarMotor() {
        int r = JOptionPane.showConfirmDialog(this,
                "<html>No se encontró el motor de Mercury (<b>" + MotorMercury.nombreEjecutable()
                        + "</b>).<br><br>Compílalo en la carpeta <b>mercury</b> con:<br>"
                        + "<code>&nbsp;&nbsp;mmc --make packsong</code><br><br>"
                        + "¿Quieres indicar dónde está el ejecutable?</html>",
                "Motor no encontrado", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        return r == JOptionPane.YES_OPTION && ubicarMotor();
    }

    private boolean ubicarMotor() {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Ubicar motor de Mercury (" + MotorMercury.nombreEjecutable() + ")");
        if (motor.ejecutable() != null && motor.ejecutable().getParent() != null) {
            fc.setCurrentDirectory(motor.ejecutable().getParent().toFile());
        }
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return false;
        }
        motor.cambiarEjecutable(fc.getSelectedFile().toPath().toAbsolutePath());
        actualizarEstado();
        return motor.disponible();
    }

    // ==================================================================
    // Utilidades
    // ==================================================================

    private boolean confirmarReemplazo() {
        if (modelo.getRowCount() == 0) {
            return true;
        }
        return JOptionPane.showConfirmDialog(this, "Se reemplazará la lista actual. ¿Continuar?",
                "Reemplazar compra", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    private void actualizarEstado() {
        estado.setText("Productos: " + modelo.getRowCount() + "  |  Peso total: " + modelo.pesoTotal()
                + " g  |  Bolsa: " + capacidad);
        if (motor.disponible()) {
            estadoMotor.setText("● Motor Mercury listo");
            estadoMotor.setForeground(Estilo.EXITO);
            estadoMotor.setToolTipText(motor.ejecutable().toString());
        } else {
            estadoMotor.setText("● Motor Mercury no encontrado");
            estadoMotor.setForeground(Estilo.ERROR);
            estadoMotor.setToolTipText("Usa Ayuda → Ubicar motor de Mercury…");
        }
        actualizarAcciones();
    }

    private void actualizarAcciones() {
        boolean hay = modelo.getRowCount() > 0;
        accionEliminar.setEnabled(!ocupado && tabla.getSelectedRow() >= 0);
        accionLimpiar.setEnabled(!ocupado && hay);
        accionEmpacar.setEnabled(!ocupado);
        accionJuego.setEnabled(!ocupado);
        accionAgregar.setEnabled(!ocupado);
        accionConfigurar.setEnabled(!ocupado);
        accionNueva.setEnabled(!ocupado);
    }

    private void ponerOcupado(boolean valor) {
        ocupado = valor;
        setCursor(valor ? Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR) : null);
        if (valor) {
            estado.setText("Consultando al motor de Mercury…");
        } else {
            actualizarEstado();
        }
        actualizarAcciones();
    }

    private void error(String mensaje, JComponent enfocar) {
        JOptionPane.showMessageDialog(this, mensaje, "Error", JOptionPane.ERROR_MESSAGE);
        if (enfocar != null) {
            enfocar.requestFocusInWindow();
            if (enfocar instanceof JTextField tf) {
                tf.selectAll();
            }
        }
    }

    private static JLabel etiqueta(String texto, JComponent destino, int mnemonico) {
        JLabel l = new JLabel(texto);
        l.setLabelFor(destino);
        l.setDisplayedMnemonic(mnemonico);
        return l;
    }

    private static Action accion(String nombre, Consumer<ActionEvent> hacer) {
        return new AbstractAction(nombre) {
            @Override
            public void actionPerformed(ActionEvent e) {
                hacer.accept(e);
            }
        };
    }

    private static JMenuItem item(Action a, int tecla, int modificadores) {
        JMenuItem item = new JMenuItem(a);
        if (tecla != 0) {
            item.setAccelerator(KeyStroke.getKeyStroke(tecla, modificadores));
        }
        return item;
    }

    // Acceso para las capturas del manual (mismo paquete).
    ModeloTablaProductos modelo() {
        return modelo;
    }

    void llenarFormulario(String nombre, Categoria categoria, String peso, boolean fragil) {
        campoNombre.setText(nombre);
        campoCategoria.setSelectedItem(categoria);
        campoPeso.setText(peso);
        campoFragil.setSelected(fragil);
    }

    /** Muestra cada categoría con un cuadro de su color. */
    private static final class RenderCategoria extends DefaultTableCellRenderer
            implements javax.swing.ListCellRenderer<Categoria> {

        private final javax.swing.DefaultListCellRenderer lista = new javax.swing.DefaultListCellRenderer();

        @Override
        public Component getTableCellRendererComponent(JTable t, Object valor, boolean sel,
                                                       boolean foco, int fila, int col) {
            super.getTableCellRendererComponent(t, valor, sel, foco, fila, col);
            if (valor instanceof Categoria c) {
                setText(c.nombre());
                setIcon(new Muestra(Estilo.acento(c)));
            }
            return this;
        }

        @Override
        public Component getListCellRendererComponent(javax.swing.JList<? extends Categoria> l,
                                                      Categoria valor, int indice, boolean sel,
                                                      boolean foco) {
            lista.getListCellRendererComponent(l, valor, indice, sel, foco);
            if (valor != null) {
                lista.setText(valor.nombre());
                lista.setIcon(new Muestra(Estilo.acento(valor)));
            }
            return lista;
        }
    }

    /** Cuadrito de color de 12×12. */
    private record Muestra(Color color) implements Icon {
        @Override
        public void paintIcon(Component c, java.awt.Graphics g, int x, int y) {
            g.setColor(color);
            g.fillRoundRect(x, y + 1, 12, 12, 4, 4);
        }

        @Override
        public int getIconWidth() {
            return 16;
        }

        @Override
        public int getIconHeight() {
            return 14;
        }
    }
}
