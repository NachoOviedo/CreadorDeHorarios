package criterio;

import java.time.Duration;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import modelo.Bloque;
import modelo.Combinacion;
import modelo.Dia;
import modelo.Grupo;

// Ordena de menos a más tiempo libre entre lecciones de un mismo día
public class PorMenosHuecos implements CriterioOrden {

    @Override
    public String getNombre() {
        return "Menos huecos";
    }

    @Override
    public int compare(Combinacion a, Combinacion b) {
        return Long.compare(minutosDeHuecos(a), minutosDeHuecos(b));
    }

    // Suma los minutos libres entre una lección y la siguiente, día por día
    private long minutosDeHuecos(Combinacion combinacion) {
        long total = 0;

        for (Dia dia : Dia.values()) {
            // Se juntan los bloques que caen en este día
            List<Bloque> delDia = new ArrayList<>();
            for (Grupo grupo : combinacion.getGrupos()) {
                for (Bloque bloque : grupo.getBloques()) {
                    if (bloque.getDia() == dia) {
                        delDia.add(bloque);
                    }
                }
            }

            // Se ordenan por hora de inicio para comparar cada bloque con el anterior
            delDia.sort(Comparator.comparing(Bloque::getHoraInicio));

            for (int i = 1; i < delDia.size(); i++) {
                LocalTime finAnterior = delDia.get(i - 1).getHoraFin();
                LocalTime inicio = delDia.get(i).getHoraInicio();
                // Si un bloque empieza justo cuando termina el otro, no hay hueco
                if (inicio.isAfter(finAnterior)) {
                    total += Duration.between(finAnterior, inicio).toMinutes();
                }
            }
        }
        return total;
    }
}
