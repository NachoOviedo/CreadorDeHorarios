package modelo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// Clase base de las combinaciones de horario.
// Una combinación es un conjunto de grupos (uno por curso) que viene de Prolog.
// Puede ser válida o rechazada, por eso es abstracta y tiene dos subclases.
public abstract class Combinacion {

    private final List<Grupo> grupos;

    protected Combinacion(List<Grupo> grupos) {
        this.grupos = new ArrayList<>(grupos);
    }

    // Devuelve la lista sin permitir que la modifiquen desde afuera
    public List<Grupo> getGrupos() {
        return Collections.unmodifiableList(grupos);
    }

    // Suma los créditos de todos los cursos de la combinación
    public int getCreditosTotales() {
        int total = 0;
        for (Grupo grupo : grupos) {
            total += grupo.getCurso().getCreditos();
        }
        return total;
    }

    // Cada subclase dice si es válida o no
    public abstract boolean esValida();

    // Cada subclase dice cómo se muestra su estado
    public abstract String getEstado();

    // Texto que se muestra en la lista.
    // Ejemplo: "CE1101 G1, MA0101 G2 | 7 créditos | Válida"
    @Override
    public String toString() {
        StringBuilder texto = new StringBuilder();
        for (int i = 0; i < grupos.size(); i++) {
            if (i > 0) {
                texto.append(", ");
            }
            texto.append(grupos.get(i));
        }
        texto.append(" | ").append(getCreditosTotales()).append(" créditos | ");
        texto.append(getEstado());
        return texto.toString();
    }
}
