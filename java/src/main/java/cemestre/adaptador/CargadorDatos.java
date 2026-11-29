package cemestre.adaptador;

import cemestre.modelo.Combinacion;
import cemestre.modelo.Grupo;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

// Punto de entrada de la carga: une el catálogo de C con la salida de Prolog
public class CargadorDatos {

    public List<Combinacion> cargar(Path catalogo, Path resultado) throws IOException {
        Map<String, Grupo> grupos = new AdaptadorCatalogoC(catalogo).cargar();
        return new AdaptadorSalidaProlog(resultado, grupos).cargar();
    }
}
