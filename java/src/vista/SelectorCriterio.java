package vista;

import criterio.FabricaCriterios;
import java.awt.FlowLayout;
import java.awt.event.ActionListener;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;

public class SelectorCriterio extends JPanel {

    public enum FiltroEstado {
        TODAS("Todas las combinaciones"),
        VALIDAS("Solo válidas"),
        RECHAZADAS("Solo rechazadas");

        private final String etiqueta;

        FiltroEstado(String etiqueta) {
            this.etiqueta = etiqueta;
        }

        @Override
        public String toString() {
            return etiqueta;
        }
    }

    private final JComboBox<String> comboCriterio;
    private final JComboBox<FiltroEstado> comboFiltro;

    public SelectorCriterio() {
        setLayout(new FlowLayout(FlowLayout.LEFT, 10, 6));

        add(new JLabel("Ordenar por:"));
        comboCriterio = new JComboBox<>();
        for (String nombre : FabricaCriterios.getNombres()) {
            comboCriterio.addItem(nombre);
        }
        add(comboCriterio);

        add(new JLabel("Mostrar:"));
        comboFiltro = new JComboBox<>(FiltroEstado.values());
        add(comboFiltro);
    }

    public String getCriterioSeleccionado() {
        return (String) comboCriterio.getSelectedItem();
    }

    public FiltroEstado getFiltroSeleccionado() {
        return (FiltroEstado) comboFiltro.getSelectedItem();
    }

    public void addCambioListener(ActionListener listener) {
        comboCriterio.addActionListener(listener);
        comboFiltro.addActionListener(listener);
    }
}