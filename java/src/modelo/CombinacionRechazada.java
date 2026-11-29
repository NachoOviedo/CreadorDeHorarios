package modelo;

import java.util.List;

// Combinación que Prolog rechazó. Guarda la razón por la que no cumple.
public class CombinacionRechazada extends Combinacion {

    private final String razon;

    public CombinacionRechazada(List<Grupo> grupos, String razon) {
        super(grupos);
        this.razon = razon;
    }

    public String getRazon() {
        return razon;
    }

    @Override
    public boolean esValida() {
        return false;
    }

    @Override
    public String getEstado() {
        return "Rechazada: " + razon;
    }
}
