package criterio;

import java.util.Comparator;

import modelo.Combinacion;

// Patrón Strategy: cada criterio es una forma distinta de ordenar combinaciones.
// Como extiende Comparator, se puede usar directo en lista.sort(criterio),
// y para cambiar de criterio solo hay que pasar otro objeto.
public interface CriterioOrden extends Comparator<Combinacion> {

    // Nombre que se muestra en el selector de la interfaz
    String getNombre();
}
