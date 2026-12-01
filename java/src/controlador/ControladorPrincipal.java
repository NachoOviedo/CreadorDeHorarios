package controlador;

import criterio.CriterioOrden;
import criterio.FabricaCriterios;
import java.util.ArrayList;
import java.util.List;
import modelo.Combinacion;
import vista.SelectorCriterio;
import vista.VentanaPrincipal;

public class ControladorPrincipal {

    private final List<Combinacion> todasLasCombinaciones;
    private final VentanaPrincipal vista;

    public ControladorPrincipal(List<Combinacion> combinaciones, VentanaPrincipal vista) {
        this.todasLasCombinaciones = new ArrayList<>(combinaciones);
        this.vista = vista;
        configurarEventos();
        refrescarVista();
    }

    private void configurarEventos() {
        vista.getSelectorCriterio().addCambioListener(e -> refrescarVista());

        vista.getPanelLista().addSeleccionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                Combinacion seleccionada = vista.getPanelLista().getCombinacionSeleccionada();
                vista.getPanelLista().actualizarDetalle(seleccionada);
                vista.getPanelHorario().mostrarCombinacion(seleccionada);
            }
        });
    }

    public void refrescarVista() {
        SelectorCriterio.FiltroEstado filtro = vista.getSelectorCriterio().getFiltroSeleccionado();
        List<Combinacion> filtradas = new ArrayList<>();

        for (Combinacion c : todasLasCombinaciones) {
            if (filtro == SelectorCriterio.FiltroEstado.TODAS
                    || (filtro == SelectorCriterio.FiltroEstado.VALIDAS && c.esValida())
                    || (filtro == SelectorCriterio.FiltroEstado.RECHAZADAS && !c.esValida())) {
                filtradas.add(c);
            }
        }

        String nombreCriterio = vista.getSelectorCriterio().getCriterioSeleccionado();
        if (nombreCriterio != null) {
            CriterioOrden criterio = FabricaCriterios.crear(nombreCriterio);
            filtradas.sort(criterio);
        }

        vista.getPanelLista().setCombinaciones(filtradas);
        vista.getPanelHorario().mostrarCombinacion(vista.getPanelLista().getCombinacionSeleccionada());
    }
}