package modelo;

import java.time.LocalTime;

// Un tramo de horario: un día con su hora de inicio y su hora de fin
public class Bloque {

    private final Dia dia;
    private final LocalTime horaInicio;
    private final LocalTime horaFin;

    public Bloque(Dia dia, LocalTime horaInicio, LocalTime horaFin) {
        this.dia = dia;
        this.horaInicio = horaInicio;
        this.horaFin = horaFin;
    }

    public Dia getDia() {
        return dia;
    }

    public LocalTime getHoraInicio() {
        return horaInicio;
    }

    public LocalTime getHoraFin() {
        return horaFin;
    }

    // Ejemplo: "Lunes 07:30-10:20"
    @Override
    public String toString() {
        return dia.getNombre() + " " + horaInicio + "-" + horaFin;
    }
}
