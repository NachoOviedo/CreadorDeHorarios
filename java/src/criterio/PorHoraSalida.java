package criterio;

import java.time.LocalTime;

import modelo.Bloque;
import modelo.Combinacion;
import modelo.Grupo;

// Criterio propio del grupo: ordena por la hora más tarde a la que se sale del TEC
// en la semana, de menor a mayor (primero las que terminan más temprano)
public class PorHoraSalida implements CriterioOrden {

    @Override
    public String getNombre() {
        return "Hora de salida más temprana";
    }

    @Override
    public int compare(Combinacion a, Combinacion b) {
        return ultimaSalida(a).compareTo(ultimaSalida(b));
    }

    // Busca la hora de fin más tarde entre todos los bloques
    private LocalTime ultimaSalida(Combinacion combinacion) {
        LocalTime ultima = LocalTime.MIN; // 00:00
        for (Grupo grupo : combinacion.getGrupos()) {
            for (Bloque bloque : grupo.getBloques()) {
                if (bloque.getHoraFin().isAfter(ultima)) {
                    ultima = bloque.getHoraFin();
                }
            }
        }
        return ultima;
    }
}
