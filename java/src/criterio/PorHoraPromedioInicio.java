package criterio;

import modelo.Bloque;
import modelo.Combinacion;
import modelo.Grupo;

// Ordena por la hora promedio de inicio de las lecciones, de menor a mayor
// (primero las combinaciones que empiezan más temprano)
public class PorHoraPromedioInicio implements CriterioOrden {

    @Override
    public String getNombre() {
        return "Hora promedio de inicio";
    }

    @Override
    public int compare(Combinacion a, Combinacion b) {
        return Double.compare(promedioInicio(a), promedioInicio(b));
    }

    // Promedio de la hora de inicio de todos los bloques, en minutos desde las 00:00
    private double promedioInicio(Combinacion combinacion) {
        int suma = 0;
        int cantidad = 0;

        for (Grupo grupo : combinacion.getGrupos()) {
            for (Bloque bloque : grupo.getBloques()) {
                suma += bloque.getHoraInicio().toSecondOfDay() / 60;
                cantidad++;
            }
        }

        // Para no dividir entre cero si la combinación no tiene bloques
        if (cantidad == 0) {
            return 0;
        }
        return (double) suma / cantidad;
    }
}
