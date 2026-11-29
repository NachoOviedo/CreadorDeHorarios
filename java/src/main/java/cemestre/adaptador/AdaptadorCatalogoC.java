package cemestre.adaptador;

import cemestre.modelo.Bloque;
import cemestre.modelo.Curso;
import cemestre.modelo.Dia;
import cemestre.modelo.Grupo;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// Adapta catalogoExp.json (módulo C) a un mapa de grupos buscable por curso y número
public class AdaptadorCatalogoC implements FuenteDatos<Map<String, Grupo>> {

    private final Path archivo;

    public AdaptadorCatalogoC(Path archivo) {
        this.archivo = archivo;
    }

    // Llave que une los dos archivos
    static String llave(String codigo, int numero) {
        return codigo + "-" + numero;
    }

    @Override
    public Map<String, Grupo> cargar() throws IOException {
        Map<String, Grupo> grupos = new HashMap<>();
        try (Reader lector = Files.newBufferedReader(archivo, StandardCharsets.UTF_8)) {
            JsonObject raiz = JsonParser.parseReader(lector).getAsJsonObject();
            for (JsonElement elementoCurso : raiz.getAsJsonArray("cursos")) {
                JsonObject c = elementoCurso.getAsJsonObject();
                Curso curso = new Curso(c.get("codigo").getAsString(),
                        c.get("nombre").getAsString(),
                        c.get("creditos").getAsInt());
                for (JsonElement elementoGrupo : c.getAsJsonArray("grupos")) {
                    JsonObject g = elementoGrupo.getAsJsonObject();
                    int numero = g.get("numero").getAsInt();
                    grupos.put(llave(curso.getCodigo(), numero),
                            new Grupo(curso, numero, leerBloques(g)));
                }
            }
        }
        return grupos;
    }

    private List<Bloque> leerBloques(JsonObject grupo) {
        List<Bloque> bloques = new ArrayList<>();
        for (JsonElement elemento : grupo.getAsJsonArray("clases")) {
            JsonObject clase = elemento.getAsJsonObject();
            bloques.add(new Bloque(leerDia(clase.get("dia").getAsString()),
                    clase.get("inicio").getAsInt(),
                    clase.get("fin").getAsInt()));
        }
        return bloques;
    }

    // "miércoles" -> Dia.MIERCOLES (quita tildes y pasa a mayúsculas)
    private Dia leerDia(String texto) {
        String sinTildes = Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return Dia.valueOf(sinTildes.toUpperCase(Locale.ROOT));
    }
}
