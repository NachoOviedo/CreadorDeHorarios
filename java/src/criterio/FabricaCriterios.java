package criterio;

import java.util.ArrayList;
import java.util.List;

// Patrón Factory: crea el criterio de orden a partir de su nombre.
// Así la interfaz solo trabaja con el nombre que escoge el usuario y no necesita
// conocer las clases concretas. Para agregar un criterio nuevo basta con crear
// la clase y agregarla en crearTodos().
public class FabricaCriterios {

    // Crea un criterio nuevo según el nombre (el mismo que devuelve getNombre())
    public static CriterioOrden crear(String nombre) {
        for (CriterioOrden criterio : crearTodos()) {
            if (criterio.getNombre().equals(nombre)) {
                return criterio;
            }
        }
        throw new IllegalArgumentException("No existe el criterio: " + nombre);
    }

    // Nombres de todos los criterios, para llenar el selector de la interfaz
    public static List<String> getNombres() {
        List<String> nombres = new ArrayList<>();
        for (CriterioOrden criterio : crearTodos()) {
            nombres.add(criterio.getNombre());
        }
        return nombres;
    }

    // Lista con un objeto de cada criterio disponible
    private static List<CriterioOrden> crearTodos() {
        List<CriterioOrden> criterios = new ArrayList<>();
        criterios.add(new PorMenosDias());
        criterios.add(new PorMenosHuecos());
        criterios.add(new PorHoraPromedioInicio());
        criterios.add(new PorHoraSalida());
        return criterios;
    }
}
