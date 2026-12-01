package vista;

import java.awt.BorderLayout;
import javax.swing.JFrame;
import javax.swing.JSplitPane;

public class VentanaPrincipal extends JFrame {

    private final SelectorCriterio selectorCriterio;
    private final PanelLista panelLista;
    private final PanelHorario panelHorario;

    public VentanaPrincipal(String titulo) {
        super(titulo);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1180, 760);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(8, 8));

        selectorCriterio = new SelectorCriterio();
        panelLista = new PanelLista();
        panelHorario = new PanelHorario();

        add(selectorCriterio, BorderLayout.NORTH);

        JSplitPane splitPane = new JSplitPane(
                JSplitPane.HORIZONTAL_SPLIT, panelLista, panelHorario);
        splitPane.setDividerLocation(360);
        splitPane.setResizeWeight(0.3);

        add(splitPane, BorderLayout.CENTER);
    }

    public SelectorCriterio getSelectorCriterio() {
        return selectorCriterio;
    }

    public PanelLista getPanelLista() {
        return panelLista;
    }

    public PanelHorario getPanelHorario() {
        return panelHorario;
    }
}