
package packsong;

import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableModel;

/*
 * Ventana principal de PackSong: captura de productos, configuración de la
 * bolsa y acceso al empacado automático y al modo juego.
 * Solo revisa el formato de lo que se captura (nombre no vacío, peso entero
 * positivo). Las reglas de empacado las aplica el motor de Mercury.
 */
public class VentanaPrincipal extends JFrame {

    // Icono de la aplicación.
    static final Image ICONO = new ImageIcon(
            VentanaPrincipal.class.getResource("icono.png")
    ).getImage();

    // Capacidad de la bolsa (reglas R6 y R7)
    int pesoMax = 3000;
    int productosMax = 6;

    // Productos capturados y su tabla
    final List<Producto> productos = new ArrayList<>();

    final DefaultTableModel tabla = new DefaultTableModel(
            new String[]{"#", "Nombre", "Categoría", "Peso (g)", "Frágil"}, 0
    ) {
        @Override
        public boolean isCellEditable(int fila, int columna) {
            return false;
        }
    };

    final JTable vistaTabla = new JTable(tabla);

    // Formulario
    final JTextField campoNombre = new JTextField(20);
    final JComboBox<Producto.Categoria> campoCategoria =
            new JComboBox<>(Producto.Categoria.values());
    final JTextField campoPeso = new JTextField(8);
    final JCheckBox campoFragil = new JCheckBox("Sí");
    final JLabel estado = new JLabel();

    // Arranca la aplicación con la apariencia del sistema operativo.
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(
                        UIManager.getSystemLookAndFeelClassName()
                );
            } catch (Exception e) {
                // Se conserva la apariencia predeterminada de Java.
            }

            new VentanaPrincipal().setVisible(true);
        });
    }

    // Arma la ventana: formulario, tabla, botones y barra de estado.
    VentanaPrincipal() {
        super("PackSong — Empacador de productos");

        setIconImage(ICONO);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setJMenuBar(crearMenu());

        // Nuevo producto
        JPanel formulario = new JPanel(new GridLayout(2, 5, 8, 6));
        formulario.setBorder(
                BorderFactory.createTitledBorder("Nuevo producto")
        );

        formulario.add(new JLabel("Nombre:"));
        formulario.add(campoNombre);
        formulario.add(new JLabel("Categoría:", JLabel.RIGHT));
        formulario.add(campoCategoria);
        formulario.add(new JLabel());

        formulario.add(new JLabel("Peso (g):"));
        formulario.add(campoPeso);
        formulario.add(new JLabel("Frágil:", JLabel.RIGHT));
        formulario.add(campoFragil);
        formulario.add(boton("Agregar", e -> agregar()));

        campoNombre.addActionListener(e -> agregar());
        campoPeso.addActionListener(e -> agregar());

        // Productos de la compra
        vistaTabla.setRowHeight(22);
        vistaTabla.getColumnModel().getColumn(0).setMaxWidth(40);

        JPanel botonesTabla = new JPanel(
                new FlowLayout(FlowLayout.RIGHT)
        );

        botonesTabla.add(
                boton("Eliminar seleccionado", e -> eliminar())
        );
        botonesTabla.add(
                boton("Limpiar lista", e -> limpiar())
        );

        JPanel panelTabla = new JPanel(new BorderLayout());
        panelTabla.setBorder(
                BorderFactory.createTitledBorder("Productos de la compra")
        );
        panelTabla.add(
                new JScrollPane(vistaTabla),
                BorderLayout.CENTER
        );
        panelTabla.add(botonesTabla, BorderLayout.SOUTH);

        // Botones principales
        JButton empacar = boton("Empacar", e -> empacar());
        empacar.setFont(empacar.getFont().deriveFont(Font.BOLD));

        JPanel botones = new JPanel(
                new FlowLayout(FlowLayout.RIGHT)
        );

        botones.add(
                boton("Configurar bolsa…", e -> configurarBolsa())
        );
        botones.add(
                boton("Modo juego", e -> modoJuego())
        );
        botones.add(empacar);

        JPanel centro = new JPanel(new BorderLayout(0, 8));
        centro.setBorder(
                BorderFactory.createEmptyBorder(8, 10, 0, 10)
        );

        centro.add(formulario, BorderLayout.NORTH);
        centro.add(panelTabla, BorderLayout.CENTER);
        centro.add(botones, BorderLayout.SOUTH);

        estado.setBorder(
                BorderFactory.createEmptyBorder(4, 10, 4, 10)
        );

        add(centro, BorderLayout.CENTER);
        add(estado, BorderLayout.SOUTH);

        actualizar();

        setSize(780, 600);
        setLocationRelativeTo(null);
    }

    // ------------------------------------------------------------------
    // Menú
    // ------------------------------------------------------------------

    private JMenuBar crearMenu() {
        JMenu archivo = new JMenu("Archivo");

        archivo.add(
                opcion("Nueva compra", KeyEvent.VK_N, e -> nuevaCompra())
        );
        archivo.add(
                opcion("Cargar compra de ejemplo", 0, e -> cargarEjemplo())
        );
        archivo.addSeparator();
        archivo.add(
                opcion("Salir", 0, e -> dispose())
        );

        JMenu bolsas = new JMenu("Bolsas");

        bolsas.add(
                opcion("Configurar bolsa…", 0, e -> configurarBolsa())
        );
        bolsas.add(
                opcion("Empacar", KeyEvent.VK_F5, e -> empacar())
        );
        bolsas.add(
                opcion("Modo juego", KeyEvent.VK_F6, e -> modoJuego())
        );

        JMenu ayuda = new JMenu("Ayuda");

        ayuda.add(
                opcion("Reglas de empacado", KeyEvent.VK_F1, e -> mostrarReglas())
        );
        ayuda.add(
                opcion("Acerca de PackSong", 0, e -> acercaDe())
        );

        JMenuBar barra = new JMenuBar();

        barra.add(archivo);
        barra.add(bolsas);
        barra.add(ayuda);

        return barra;
    }

    // ------------------------------------------------------------------
    // Captura
    // ------------------------------------------------------------------

    // Agrega el producto del formulario después de revisar el nombre y el peso.
    void agregar() {
        String nombre = campoNombre.getText().trim();

        if (nombre.isEmpty()) {
            error("Escribe el nombre del producto.");
            campoNombre.requestFocus();
            return;
        }

        int peso;

        try {
            peso = Integer.parseInt(campoPeso.getText().trim());
        } catch (NumberFormatException e) {
            error(
                    "El peso debe ser un número entero de gramos, por ejemplo 1000."
            );
            campoPeso.requestFocus();
            return;
        }

        if (peso <= 0) {
            error("El peso debe ser mayor que cero.");
            campoPeso.requestFocus();
            return;
        }

        productos.add(
                new Producto(
                        nombre,
                        (Producto.Categoria) campoCategoria.getSelectedItem(),
                        peso,
                        campoFragil.isSelected()
                )
        );

        campoNombre.setText("");
        campoPeso.setText("");
        campoFragil.setSelected(false);
        campoNombre.requestFocus();

        actualizar();
    }

    // Quita el producto seleccionado en la tabla.
    void eliminar() {
        int fila = vistaTabla.getSelectedRow();

        if (fila >= 0) {
            productos.remove(fila);
            actualizar();
        }
    }

    // Quita todos los productos después de confirmar.
    void limpiar() {
        if (!productos.isEmpty()
                && JOptionPane.showConfirmDialog(
                        this,
                        "¿Quitar todos los productos?",
                        "Limpiar lista",
                        JOptionPane.YES_NO_OPTION
                ) == JOptionPane.YES_OPTION) {

            productos.clear();
            actualizar();
        }
    }

    // Limpia la lista y el formulario para empezar otra compra.
    void nuevaCompra() {
        productos.clear();

        campoNombre.setText("");
        campoPeso.setText("");
        campoFragil.setSelected(false);

        actualizar();
    }

    // Carga la compra del ejemplo de la documentación técnica.
    void cargarEjemplo() {
        productos.clear();
        productos.addAll(ejemplo());

        actualizar();
    }

    // Los cinco productos del ejemplo: cloro, pollo, manzanas, huevos y leche.
    static List<Producto> ejemplo() {
        return List.of(
                new Producto(
                        "Cloro 1 L",
                        Producto.Categoria.LIMPIEZA,
                        1100,
                        false
                ),
                new Producto(
                        "Pollo crudo",
                        Producto.Categoria.CARNES_CRUDAS,
                        900,
                        false
                ),
                new Producto(
                        "Manzanas",
                        Producto.Categoria.FRUTAS_VERDURAS,
                        800,
                        false
                ),
                new Producto(
                        "Huevos (12)",
                        Producto.Categoria.ABARROTES,
                        700,
                        true
                ),
                new Producto(
                        "Leche 1 L",
                        Producto.Categoria.FRIOS,
                        1000,
                        false
                )
        );
    }

    // Vuelve a llenar la tabla y la barra de estado.
    void actualizar() {
        tabla.setRowCount(0);

        int pesoTotal = 0;

        for (int i = 0; i < productos.size(); i++) {
            Producto p = productos.get(i);

            tabla.addRow(
                    new Object[]{
                        i + 1,
                        p.nombre(),
                        p.categoria(),
                        p.peso(),
                        p.fragil() ? "Sí" : "No"
                    }
            );

            pesoTotal += p.peso();
        }

        estado.setText(
                "Productos: " + productos.size()
                + "   |   Peso total: " + pesoTotal
                + " g   |   Bolsa: " + pesoMax
                + " g, máx. " + productosMax
                + " productos   |   Motor: "
                + (Motor.ejecutable != null ? "listo" : "no encontrado")
        );
    }

    // ------------------------------------------------------------------
    // Bolsa
    // ------------------------------------------------------------------

    // Pide el límite de peso y el máximo de productos en un cuadro de diálogo.
    void configurarBolsa() {
        JSpinner peso = new JSpinner(
                new SpinnerNumberModel(pesoMax, 100, 100000, 100)
        );

        JSpinner cantidad = new JSpinner(
                new SpinnerNumberModel(productosMax, 1, 50, 1)
        );

        peso.setEditor(new JSpinner.NumberEditor(peso, "#"));

        JPanel panel = new JPanel(new GridLayout(2, 2, 8, 8));

        panel.add(new JLabel("Límite de peso (g):"));
        panel.add(peso);

        panel.add(new JLabel("Máximo de productos:"));
        panel.add(cantidad);

        if (JOptionPane.showConfirmDialog(
                this,
                panel,
                "Configurar bolsa",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        ) == JOptionPane.OK_OPTION) {

            pesoMax = (Integer) peso.getValue();
            productosMax = (Integer) cantidad.getValue();

            actualizar();
        }
    }

    // ------------------------------------------------------------------
    // Empacado y modo juego
    // ------------------------------------------------------------------

    // Pide el empacado a Mercury y abre la ventana de resultado.
    void empacar() {
        List<List<Producto>> bolsas = pedirEmpacado();

        if (bolsas != null) {
            new VentanaResultado(
                    this,
                    "Resultado del empacado",
                    bolsas,
                    pesoMax,
                    productosMax,
                    true
            ).setVisible(true);
        }
    }

    // Abre el modo juego; primero se obtiene la solución automática para compararla al final.
    void modoJuego() {
        List<List<Producto>> solucion = pedirEmpacado();

        if (solucion != null) {
            new VentanaJuego(
                    this,
                    new ArrayList<>(productos),
                    solucion
            ).setVisible(true);
        }
    }

    // Llama al motor; si hay un error lo muestra y regresa null.
    List<List<Producto>> pedirEmpacado() {
        if (productos.isEmpty()) {
            error(
                    "La lista de productos está vacía. Agrega al menos un producto."
            );
            return null;
        }

        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));

        try {
            return Motor.empacar(pesoMax, productosMax, productos);
        } catch (Exception e) {
            error(e.getMessage());
            return null;
        } finally {
            setCursor(null);
        }
    }

    // ------------------------------------------------------------------
    // Ayuda
    // ------------------------------------------------------------------

    // Muestra las reglas R1 a R7 en un cuadro de diálogo.
    void mostrarReglas() {

        JTextArea texto = new JTextArea("""
                COMPATIBILIDAD

                R1. Los productos de limpieza no van con ningún alimento.
                R2. Las carnes crudas no van con comida lista ni con frutas y verduras.
                R3. Los fríos van juntos y en una bolsa aparte.

                ACOMODO

                R4. Nada puede quedar encima de un producto frágil, salvo otro frágil.
                R5. Los no frágiles van de mayor a menor peso, de abajo hacia arriba.

                CAPACIDAD

                R6. La suma de pesos no rebasa el límite de la bolsa.
                R7. La cantidad de productos no rebasa el máximo de la bolsa.

                Estas reglas las aplica el motor escrito en Mercury.
                """);

        texto.setEditable(false);
        texto.setLineWrap(true);
        texto.setWrapStyleWord(true);
        texto.setOpaque(false);
        texto.setFont(UIManager.getFont("Label.font"));
        texto.setMargin(new java.awt.Insets(10, 10, 10, 10));

        texto.setPreferredSize(new Dimension(510, 310));

        JOptionPane.showMessageDialog(
                this,
                texto,
                "Reglas de empacado",
                JOptionPane.INFORMATION_MESSAGE
        );
    }

    // Muestra los créditos del proyecto con el icono.
    void acercaDe() {

        JTextArea texto = new JTextArea("""
                PackSong

                Empacador de productos tipo cerillito.

                Lógica en Mercury, interfaz en Java Swing.

                Programación Lógica y Funcional
                TecNM, campus Chihuahua II

                Carlos Villalobos González
                Edwin David Morales Guevara
                Carlos Alberto Cerda Altamirano
                Alberto Jeremoth Mayen Palma
                Oscar Alejandro Murguia Chavez
                """);

        texto.setEditable(false);
        texto.setLineWrap(true);
        texto.setWrapStyleWord(true);
        texto.setOpaque(false);
        texto.setFont(UIManager.getFont("Label.font"));
        texto.setMargin(new java.awt.Insets(10, 5, 10, 10));

        texto.setPreferredSize(new Dimension(300, 190));

        JPanel panel = new JPanel(new BorderLayout(15, 0));

        panel.add(
                new JLabel(
                        new ImageIcon(
                                ICONO.getScaledInstance(
                                        96,
                                        96,
                                        Image.SCALE_SMOOTH
                                )
                        )
                ),
                BorderLayout.WEST
        );

        panel.add(texto, BorderLayout.CENTER);

        JOptionPane.showMessageDialog(
                this,
                panel,
                "Acerca de PackSong",
                JOptionPane.INFORMATION_MESSAGE
        );
    }

    // ------------------------------------------------------------------
    // Utilidades
    // ------------------------------------------------------------------

    // Muestra un mensaje de error.
    void error(String mensaje) {
        JOptionPane.showMessageDialog(
                this,
                mensaje,
                "Error",
                JOptionPane.ERROR_MESSAGE
        );
    }

    // Crea un botón con su acción, lo usan todas las ventanas.
    static JButton boton(String texto, ActionListener accion) {
        JButton b = new JButton(texto);
        b.addActionListener(accion);
        return b;
    }

    // Crea una opción de menú con su atajo de teclado (Ctrl+N o una tecla F).
    static JMenuItem opcion(
            String texto,
            int tecla,
            ActionListener accion
    ) {
        JMenuItem item = new JMenuItem(texto);

        item.addActionListener(accion);

        if (tecla == KeyEvent.VK_N) {
            item.setAccelerator(
                    KeyStroke.getKeyStroke(
                            tecla,
                            KeyEvent.CTRL_DOWN_MASK
                    )
            );
        } else if (tecla != 0) {
            item.setAccelerator(
                    KeyStroke.getKeyStroke(tecla, 0)
            );
        }

        return item;
    }
}
