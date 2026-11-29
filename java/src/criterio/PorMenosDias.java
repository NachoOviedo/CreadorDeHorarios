package criterio;

import java.util.HashSet;
import java.util.Set;

import modelo.Bloque;
import modelo.Combinacion;
import modelo.Dia;
import modelo.Grupo;

// Ordena de menos a más días distintos en los que hay que ir al TEC
public class PorMenosDias implements CriterioOrden {

    @Override
    public String getNombre() {
        return "Menos días en el TEC";
    }

    @Override
    public int compare(Combinacion a, Combinacion b) {
        return Integer.compare(contarDias(a), contarDias(b));
    }

    // Cuenta los días distintos de la combinación
    private int contarDias(Combinacion combinacion) {
        // Un Set no guarda repetidos, así que cada día cuenta una sola vez
        Set<Dia> dias = new HashSet<>();
        for (Grupo grupo : combinacion.getGrupos()) {
            for (Bloque bloque : grupo.getBloques()) {
                dias.add(bloque.getDia());
            }
        }
        return dias.size();
    }
}
