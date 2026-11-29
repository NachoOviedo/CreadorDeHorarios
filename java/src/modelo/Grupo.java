package modelo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// Un grupo de un curso, con los bloques de horario en los que se imparte
public class Grupo {

    private final Curso curso;
    private final int numero;
    private final List<Bloque> bloques;

    public Grupo(Curso curso, int numero, List<Bloque> bloques) {
        this.curso = curso;
        this.numero = numero;
        // Se guarda una copia para que la lista de afuera no modifique la nuestra
        this.bloques = new ArrayList<>(bloques);
    }

    public Curso getCurso() {
        return curso;
    }

    public int getNumero() {
        return numero;
    }

    // Devuelve la lista sin permitir que la modifiquen desde afuera
    public List<Bloque> getBloques() {
        return Collections.unmodifiableList(bloques);
    }

    // Ejemplo: "CE1101 G1"
    @Override
    public String toString() {
        return curso.getCodigo() + " G" + numero;
    }
}
