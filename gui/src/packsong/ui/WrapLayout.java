package packsong.ui;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Insets;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;

/**
 * {@link FlowLayout} que, dentro de un {@link JScrollPane}, pasa los
 * componentes a la siguiente fila y crece hacia abajo. El FlowLayout normal
 * calcula su tamaño como si todo cupiera en una sola fila, por lo que los
 * paquetes que no caben quedarían ocultos.
 */
public class WrapLayout extends FlowLayout {

    public WrapLayout(int alineacion, int hgap, int vgap) {
        super(alineacion, hgap, vgap);
    }

    @Override
    public Dimension preferredLayoutSize(Container destino) {
        return tamanio(destino, true);
    }

    @Override
    public Dimension minimumLayoutSize(Container destino) {
        Dimension d = tamanio(destino, false);
        d.width -= getHgap() + 1;
        return d;
    }

    private Dimension tamanio(Container destino, boolean preferido) {
        synchronized (destino.getTreeLock()) {
            int anchoDestino = destino.getSize().width;
            Container c = destino;
            while (c.getSize().width == 0 && c.getParent() != null) {
                c = c.getParent();
            }
            anchoDestino = c.getSize().width;
            if (anchoDestino == 0) {
                anchoDestino = Integer.MAX_VALUE;
            }
            int hgap = getHgap();
            int vgap = getVgap();
            Insets ins = destino.getInsets();
            int anchoMax = anchoDestino - (ins.left + ins.right + hgap * 2);

            Dimension total = new Dimension(0, 0);
            int anchoFila = 0;
            int altoFila = 0;
            for (Component m : destino.getComponents()) {
                if (!m.isVisible()) {
                    continue;
                }
                Dimension d = preferido ? m.getPreferredSize() : m.getMinimumSize();
                if (anchoFila + d.width > anchoMax) {
                    agregarFila(total, anchoFila, altoFila);
                    anchoFila = 0;
                    altoFila = 0;
                }
                if (anchoFila != 0) {
                    anchoFila += hgap;
                }
                anchoFila += d.width;
                altoFila = Math.max(altoFila, d.height);
            }
            agregarFila(total, anchoFila, altoFila);
            total.width += ins.left + ins.right + hgap * 2;
            total.height += ins.top + ins.bottom + vgap * 2;

            Container scroll = SwingUtilities.getAncestorOfClass(JScrollPane.class, destino);
            if (scroll != null && destino.isValid()) {
                total.width -= hgap + 1;
            }
            return total;
        }
    }

    private void agregarFila(Dimension total, int anchoFila, int altoFila) {
        total.width = Math.max(total.width, anchoFila);
        if (total.height > 0) {
            total.height += getVgap();
        }
        total.height += altoFila;
    }
}
