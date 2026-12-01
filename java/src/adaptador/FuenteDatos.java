package adaptador;

import java.io.IOException;

public interface FuenteDatos<T> {
    T cargar(String rutaArchivo) throws IOException;
}