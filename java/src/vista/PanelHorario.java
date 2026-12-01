package vista;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import modelo.Bloque;
import modelo.Combinacion;
import modelo.Dia;
import modelo.Grupo;

public class PanelHorario extends JPanel {

    private static final int HORA_INICIO_GRID = 7;
    private static final int HORA_FIN_GRID = 21;

    private final DefaultTableModel modeloTabla;
    private final JTable tablaHorario;

    public PanelHorario() {
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createTitledBorder("Horario semanal"));

        Dia[] dias = Dia.values();
        String[] columnas = new String[dias.length + 1];
        columnas[0] = "Hora";
        for (int i = 0; i < dias.length; i++) {
            columnas[i + 1] = dias[i].getNombre();
        }

        int numFilas = HORA_FIN_GRID - HORA_INICIO_GRID;
        modeloTabla = new DefaultTableModel(columnas, numFilas) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        for (int fila = 0; fila < numFilas; fila++) {
            int h1 = HORA_INICIO_GRID + fila;
            int h2 = h1 + 1;
            modeloTabla.setValueAt(
                    String.format("%02d:00 - %02d:00", h1, h2), fila, 0);
        }

        tablaHorario = new JTable(modeloTabla);
        tablaHorario.setRowHeight(52);
        tablaHorario.getTableHeader().setReorderingAllowed(false);
        tablaHorario.setDefaultRenderer(Object.class, new BloqueHorarioRenderer());

        add(new JScrollPane(tablaHorario), BorderLayout.CENTER);
    }

    public void mostrarCombinacion(Combinacion combinacion) {
        limpiarTabla();
        if (combinacion == null) {
            return;
        }

        Dia[] dias = Dia.values();
        for (Grupo grupo : combinacion.getGrupos()) {
            for (Bloque bloque : grupo.getBloques()) {
                int col = indiceDia(dias, bloque.getDia());
                if (col < 1) {
                    continue;
                }

                LocalTime inicio = bloque.getHoraInicio();
                LocalTime fin = bloque.getHoraFin();

                for (int fila = 0; fila < modeloTabla.getRowCount(); fila++) {
                    LocalTime slotInicio = LocalTime.of(HORA_INICIO_GRID + fila, 0);
                    LocalTime slotFin = slotInicio.plusHours(1);

                    // Se superpone si inicia antes de que termine el slot y termina después de que inicie
                    if (inicio.isBefore(slotFin) && fin.isAfter(slotInicio)) {
                        String textoBloque = String.format(
                                "<html><b>%s (G%d)</b><br/>%s<br/><small>%s-%s</small></html>",
                                grupo.getCurso().getCodigo(),
                                grupo.getNumero(),
                                grupo.getCurso().getNombre(),
                                inicio,
                                fin
                        );
                        Object actual = modeloTabla.getValueAt(fila, col);
                        if (actual == null || actual.toString().isEmpty()) {
                            modeloTabla.setValueAt(textoBloque, fila, col);
                        } else {
                            modeloTabla.setValueAt(actual + "<hr/>" + textoBloque, fila, col);
                        }
                    }
                }
            }
        }
    }

    private void limpiarTabla() {
        for (int fila = 0; fila < modeloTabla.getRowCount(); fila++) {
            for (int col = 1; col < modeloTabla.getColumnCount(); col++) {
                modeloTabla.setValueAt("", fila, col);
            }
        }
    }

    private int indiceDia(Dia[] dias, Dia objetivo) {
        for (int i = 0; i < dias.length; i++) {
            if (dias[i] == objetivo) {
                return i + 1; // Columna 0 es "Hora"
            }
        }
        return -1;
    }

    private static class BloqueHorarioRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);

            label.setVerticalAlignment(SwingConstants.TOP);
            if (column == 0) {
                label.setHorizontalAlignment(SwingConstants.CENTER);
                label.setFont(label.getFont().deriveFont(Font.BOLD, 11f));
                label.setBackground(new Color(240, 244, 248));
                label.setForeground(Color.DARK_GRAY);
            } else {
                label.setHorizontalAlignment(SwingConstants.LEFT);
                String texto = value != null ? value.toString() : "";
                if (!texto.isEmpty()) {
                    label.setBackground(new Color(214, 234, 248));
                    label.setForeground(new Color(21, 67, 96));
                } else {
                    label.setBackground(Color.WHITE);
                    label.setForeground(Color.BLACK);
                }
            }
            return label;
        }
    }
}