package modelo;

// Un curso del plan de estudios
public class Curso {

    private final String codigo;
    private final String nombre;
    private final int creditos;

    public Curso(String codigo, String nombre, int creditos) {
        this.codigo = codigo;
        this.nombre = nombre;
        this.creditos = creditos;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public int getCreditos() {
        return creditos;
    }

    // Ejemplo: "CE1101 - Introducción a la Programación"
    @Override
    public String toString() {
        return codigo + " - " + nombre;
    }
}
