package adaptador;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import modelo.Combinacion;
import modelo.Grupo;

public class CargadorDatos {

    public List<Combinacion> cargarDesdeArchivos(String rutaProlog, String rutaCatalogoC) throws IOException {
        Map<String, Grupo> grupos = new AdaptadorCatalogoC().cargar(rutaCatalogoC);
        AdaptadorSalidaProlog adaptadorProlog = new AdaptadorSalidaProlog(grupos);
        return adaptadorProlog.cargar(rutaProlog);
    }
}