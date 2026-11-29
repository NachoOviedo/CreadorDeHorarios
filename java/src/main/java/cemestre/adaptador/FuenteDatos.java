package cemestre.adaptador;

import java.io.IOException;

// Interfaz común (patrón Adapter): cada adaptador convierte un archivo en objetos de Java
public interface FuenteDatos<T> {
    T cargar() throws IOException;
}
