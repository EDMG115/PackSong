package packsong.ui;

import java.util.ArrayList;
import java.util.List;
import javax.swing.table.AbstractTableModel;
import packsong.modelo.Categoria;
import packsong.modelo.Producto;

/**
 * Modelo de la tabla "Productos de la compra" de la ventana principal.
 * Guarda la lista de productos capturados en el orden en que se agregaron.
 */
public class ModeloTablaProductos extends AbstractTableModel {

    private static final String[] COLUMNAS = {"#", "Nombre", "Categoría", "Peso (g)", "Frágil"};
    private final List<Producto> productos = new ArrayList<>();

    public void agregar(Producto p) {
        productos.add(p);
        int fila = productos.size() - 1;
        fireTableRowsInserted(fila, fila);
    }

    public void eliminar(int fila) {
        productos.remove(fila);
        fireTableDataChanged();
    }

    public void reemplazarTodo(List<Producto> nuevos) {
        productos.clear();
        productos.addAll(nuevos);
        fireTableDataChanged();
    }

    public void limpiar() {
        productos.clear();
        fireTableDataChanged();
    }

    public List<Producto> productos() {
        return List.copyOf(productos);
    }

    public int pesoTotal() {
        int total = 0;
        for (Producto p : productos) {
            total += p.peso();
        }
        return total;
    }

    @Override
    public int getRowCount() {
        return productos.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNAS.length;
    }

    @Override
    public String getColumnName(int columna) {
        return COLUMNAS[columna];
    }

    @Override
    public Class<?> getColumnClass(int columna) {
        return switch (columna) {
            case 0, 3 -> Integer.class;
            case 2 -> Categoria.class;
            default -> String.class;
        };
    }

    @Override
    public Object getValueAt(int fila, int columna) {
        Producto p = productos.get(fila);
        return switch (columna) {
            case 0 -> fila + 1;
            case 1 -> p.nombre();
            case 2 -> p.categoria();
            case 3 -> p.peso();
            default -> p.fragil() ? "Sí" : "No";
        };
    }
}
