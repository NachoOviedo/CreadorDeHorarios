package cemestre.adaptador;

import cemestre.modelo.Combinacion;
import cemestre.modelo.CombinacionRechazada;
import cemestre.modelo.CombinacionValida;
import cemestre.modelo.Grupo;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

// Adapta resultado.json (módulo Prolog) a objetos Combinacion, sin validar nada
public class AdaptadorSalidaProlog implements FuenteDatos<List<Combinacion>> {

    private final Path archivo;
    private final Map<String, Grupo> catalogo;

    public AdaptadorSalidaProlog(Path archivo, Map<String, Grupo> catalogo) {
        this.archivo = archivo;
        this.catalogo = catalogo;
    }

    @Override
    public List<Combinacion> cargar() throws IOException {
        List<Combinacion> combinaciones = new ArrayList<>();
        try (Reader lector = Files.newBufferedReader(archivo, StandardCharsets.UTF_8)) {
            JsonObject raiz = JsonParser.parseReader(lector).getAsJsonObject();
            for (JsonElement elemento : raiz.getAsJsonArray("resultados")) {
                combinaciones.add(leerCombinacion(elemento.getAsJsonObject()));
            }
        }
        return combinaciones;
    }

    private Combinacion leerCombinacion(JsonObject datos) throws IOException {
        int id = datos.get("id").getAsInt();
        int creditos = datos.get("creditosTotales").getAsInt();
        List<Grupo> grupos = new ArrayList<>();
        for (JsonElement elemento : datos.getAsJsonArray("pares")) {
            JsonObject par = elemento.getAsJsonObject();
            String llave = AdaptadorCatalogoC.llave(par.get("curso").getAsString(),
                    par.get("grupo").getAsInt());
            Grupo grupo = catalogo.get(llave);
            if (grupo == null) {
                throw new IOException("El grupo " + llave + " no está en el catálogo");
            }
            grupos.add(grupo);
        }
        // Prolog ya decidió si cumple; aquí solo se elige la subclase
        if (datos.get("cumple").getAsBoolean()) {
            return new CombinacionValida(id, grupos, creditos);
        }
        return new CombinacionRechazada(id, grupos, creditos, datos.get("razon").getAsString());
    }
}
