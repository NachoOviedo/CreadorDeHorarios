package modelo;

// Días de la semana en los que hay lecciones.
// Están en orden, así que se pueden comparar (LUNES va antes que MARTES).
public enum Dia {
    LUNES("Lunes"),
    MARTES("Martes"),
    MIERCOLES("Miércoles"),
    JUEVES("Jueves"),
    VIERNES("Viernes"),
    SABADO("Sábado");

    private final String nombre;

    Dia(String nombre) {
        this.nombre = nombre;
    }

    // Nombre con tilde para mostrar en pantalla
    public String getNombre() {
        return nombre;
    }
}
