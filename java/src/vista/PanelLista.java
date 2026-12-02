package vista;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.event.ListSelectionListener;
import modelo.Combinacion;
import modelo.CombinacionRechazada;

public class PanelLista extends JPanel {

    private final DefaultListModel<Combinacion> modeloLista;
    private final JList<Combinacion> listaCombinaciones;
    private final JTextArea areaDetalle;

    public PanelLista() {
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createTitledBorder("Combinaciones"));

        modeloLista = new DefaultListModel<>();
        listaCombinaciones = new JList<>(modeloLista);
        listaCombinaciones.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        listaCombinaciones.setCellRenderer(new CombinacionRenderer());

        JScrollPane scrollLista = new JScrollPane(listaCombinaciones);
        add(scrollLista, BorderLayout.CENTER);

        areaDetalle = new JTextArea(4, 28);
        areaDetalle.setEditable(false);
        areaDetalle.setLineWrap(true);
        areaDetalle.setWrapStyleWord(true);
        areaDetalle.setBorder(BorderFactory.createTitledBorder("Detalle / Motivo"));
        add(areaDetalle, BorderLayout.SOUTH);
    }

    public void setCombinaciones(List<Combinacion> combinaciones) {
        Combinacion anterior = listaCombinaciones.getSelectedValue();
        modeloLista.clear();
        for (Combinacion c : combinaciones) {
            modeloLista.addElement(c);
        }

        if (!modeloLista.isEmpty()) {
            int idx = modeloLista.indexOf(anterior);
            listaCombinaciones.setSelectedIndex(idx >= 0 ? idx : 0);
            actualizarDetalle(listaCombinaciones.getSelectedValue());
        } else {
            areaDetalle.setText("No hay combinaciones para mostrar con el filtro actual.");
        }
    }

    public Combinacion getCombinacionSeleccionada() {
        return listaCombinaciones.getSelectedValue();
    }

    public void addSeleccionListener(ListSelectionListener listener) {
        listaCombinaciones.addListSelectionListener(listener);
    }

    public void actualizarDetalle(Combinacion combinacion) {
        if (combinacion == null) {
            areaDetalle.setText("");
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Créditos: ").append(combinacion.getCreditosTotales()).append("\n");
        sb.append("Estado: ").append(combinacion.getEstado());
        if (combinacion instanceof CombinacionRechazada rechazada) {
            sb.append("\nRazón de rechazo: ").append(rechazada.getRazon());
        }
        areaDetalle.setText(sb.toString());
    }

    private static class CombinacionRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(
                JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
            JLabel label = (JLabel) super.getListCellRendererComponent(
                    list, value, index, isSelected, cellHasFocus);

            if (value instanceof Combinacion comb) {
                label.setText(comb.toString());
                if (!isSelected) {
                    if (comb.esValida()) {
                        label.setBackground(new Color(232, 248, 238));
                        label.setForeground(new Color(20, 90, 50));
                    } else {
                        label.setBackground(new Color(253, 237, 236));
                        label.setForeground(new Color(120, 40, 31));
                    }
                }
            }
            return label;
        }
    }
}