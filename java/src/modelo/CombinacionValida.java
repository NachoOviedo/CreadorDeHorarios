package modelo;

import java.util.List;

// Combinación que cumplió todas las reglas de Prolog
public class CombinacionValida extends Combinacion {

    public CombinacionValida(List<Grupo> grupos) {
        super(grupos);
    }

    @Override
    public boolean esValida() {
        return true;
    }

    @Override
    public String getEstado() {
        return "Válida";
    }
}
