package adaptador;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import modelo.Bloque;
import modelo.Combinacion;
import modelo.CombinacionRechazada;
import modelo.CombinacionValida;
import modelo.Curso;
import modelo.Dia;
import modelo.Grupo;

public class AdaptadorSalidaProlog implements FuenteDatos<List<Combinacion>> {

    private static final Pattern P_ITEM_RESULTADO = Pattern.compile(
            "\\{[^{}]*\"cumple\"\\s*:\\s*(true|false)[^{}]*\"pares\"\\s*:\\s*\\[(.*?)\\][^{}]*\"razon\"\\s*:\\s*\"([^\"]*)\"[^{}]*\\}",
            Pattern.DOTALL
    );

    private static final Pattern P_PAR_CURSO_GRUPO = Pattern.compile(
            "\\{\\s*\"curso\"\\s*:\\s*\"([^\"]+)\"\\s*,\\s*\"grupo\"\\s*:\\s*\"?(\\d+)\"?\\s*\\}",
            Pattern.DOTALL
    );

    private static final Pattern P_COMBINACION = Pattern.compile(
            "\"creditos\"\\s*:\\s*(\\d+)\\s*,\\s*\"choques\"\\s*:\\s*(\\d+)\\s*,\\s*\"cursos\"\\s*:\\s*\\[[^\\]]*\\]\\s*,\\s*\"horario\"\\s*:\\s*\\[(.*?)\\]\\s*\\}",
            Pattern.DOTALL
    );

    private static final Pattern P_BLOQUE_HORARIO = Pattern.compile(
            "\\{\\s*\"curso\"\\s*:\\s*\"([^\"]+)\"\\s*,\\s*\"grupo\"\\s*:\\s*\"?(\\d+)\"?(?:\\s*,\\s*\"profesor\"\\s*:\\s*\"([^\"]*)\")?\\s*,\\s*\"dia\"\\s*:\\s*\"([^\"]+)\"\\s*,\\s*\"inicio\"\\s*:\\s*\"(\\d{3,4})\"\\s*,\\s*\"fin\"\\s*:\\s*\"(\\d{3,4})\"\\s*\\}",
            Pattern.DOTALL
    );

    private final Map<String, Grupo> catalogoGrupos;

    public AdaptadorSalidaProlog(Map<String, Grupo> catalogoGrupos) {
        this.catalogoGrupos = catalogoGrupos != null ? catalogoGrupos : Collections.emptyMap();
    }

    @Override
    public List<Combinacion> cargar(String rutaArchivo) throws IOException {
        List<Combinacion> resultado = new ArrayList<>();
        Path path = Path.of(rutaArchivo);
        if (!Files.exists(path)) {
            throw new IOException("No se encontró el archivo de salida de Prolog: " + rutaArchivo);
        }

        String contenido = Files.readString(path, StandardCharsets.UTF_8).trim();
        if (contenido.startsWith("[") || contenido.startsWith("{")) {
            resultado.addAll(parsearJsonResultado(contenido));
            if (!resultado.isEmpty()) {
                return resultado;
            }
        }

        for (String linea : Files.readAllLines(path, StandardCharsets.UTF_8)) {
            String limpia = linea.trim();
            if (limpia.isEmpty() || limpia.startsWith("#")) {
                continue;
            }
            String[] campos = limpia.split("\\|", 3);
            if (campos.length < 2) {
                continue;
            }
            String estado = campos[0].trim().toUpperCase();
            List<Grupo> grupos = parsearGrupos(campos[1].trim());
            if (estado.startsWith("VALID")) {
                resultado.add(new CombinacionValida(grupos));
            } else if (estado.startsWith("RECHAZ")) {
                String razon = campos.length >= 3 && !campos[2].isBlank()
                        ? repararMojibake(campos[2].trim())
                        : "No cumple políticas académicas evaluadas en Prolog";
                resultado.add(new CombinacionRechazada(grupos, razon));
            }
        }

        return resultado;
    }

    private List<Combinacion> parsearJsonResultado(String json) {
        List<Combinacion> lista = new ArrayList<>();

        Matcher mItem = P_ITEM_RESULTADO.matcher(json);
        while (mItem.find()) {
            boolean cumple = Boolean.parseBoolean(mItem.group(1));
            String paresJson = mItem.group(2);
            String razon = repararMojibake(mItem.group(3).trim());

            List<Grupo> grupos = extraerGruposDesdePares(paresJson);
            if (grupos.isEmpty()) {
                continue;
            }

            if (cumple) {
                lista.add(new CombinacionValida(grupos));
            } else {
                lista.add(new CombinacionRechazada(
                        grupos,
                        razon.isEmpty() ? "No cumple políticas académicas evaluadas en Prolog" : razon
                ));
            }
        }

        if (!lista.isEmpty()) {
            return lista;
        }

        Matcher mComb = P_COMBINACION.matcher(json);
        while (mComb.find()) {
            int choques = Integer.parseInt(mComb.group(2));
            String horarioJson = mComb.group(3);
            List<Grupo> grupos = extraerGruposDesdeHorario(horarioJson);

            if (grupos.isEmpty()) {
                continue;
            }

            if (choques == 0) {
                lista.add(new CombinacionValida(grupos));
            } else {
                lista.add(new CombinacionRechazada(
                        grupos,
                        "Presenta " + choques + " choque(s) de horario según Prolog"
                ));
            }
        }

        return lista;
    }

    private List<Grupo> extraerGruposDesdePares(String paresJson) {
        Map<String, Grupo> gruposOrdenados = new LinkedHashMap<>();
        Matcher mPar = P_PAR_CURSO_GRUPO.matcher(paresJson);
        while (mPar.find()) {
            String codigo = mPar.group(1).trim().toUpperCase();
            int numGrupo = Integer.parseInt(mPar.group(2).trim());
            String clave = AdaptadorCatalogoC.claveGrupo(codigo, numGrupo);

            if (catalogoGrupos.containsKey(clave)) {
                gruposOrdenados.putIfAbsent(clave, catalogoGrupos.get(clave));
            } else {
                gruposOrdenados.putIfAbsent(
                        clave,
                        new Grupo(
                                new Curso(codigo, "Curso " + codigo, 4),
                                numGrupo,
                                List.of(new Bloque(Dia.LUNES, LocalTime.of(8, 0), LocalTime.of(9, 50)))
                        )
                );
            }
        }
        return new ArrayList<>(gruposOrdenados.values());
    }

    private List<Grupo> extraerGruposDesdeHorario(String horarioJson) {
        Map<String, Grupo> gruposOrdenados = new LinkedHashMap<>();
        Map<String, List<Bloque>> bloquesPorGrupo = new LinkedHashMap<>();

        Matcher mBloque = P_BLOQUE_HORARIO.matcher(horarioJson);
        while (mBloque.find()) {
            String codigo = mBloque.group(1).trim().toUpperCase();
            int numGrupo = Integer.parseInt(mBloque.group(2).trim());
            Dia dia = parsearDia(mBloque.group(4).trim());
            LocalTime inicio = parsearHora(mBloque.group(5).trim());
            LocalTime fin = parsearHora(mBloque.group(6).trim());

            String clave = AdaptadorCatalogoC.claveGrupo(codigo, numGrupo);
            if (catalogoGrupos.containsKey(clave)) {
                gruposOrdenados.putIfAbsent(clave, catalogoGrupos.get(clave));
            } else {
                bloquesPorGrupo
                        .computeIfAbsent(clave, k -> new ArrayList<>())
                        .add(new Bloque(dia, inicio, fin));
                gruposOrdenados.putIfAbsent(
                        clave,
                        new Grupo(
                                new Curso(codigo, "Curso " + codigo, 4),
                                numGrupo,
                                bloquesPorGrupo.get(clave)
                        )
                );
            }
        }

        return new ArrayList<>(gruposOrdenados.values());
    }

    private Dia parsearDia(String diaStr) {
        return switch (diaStr.toUpperCase()) {
            case "L", "LUNES" -> Dia.LUNES;
            case "K", "MARTES" -> Dia.MARTES;
            case "M", "MIERCOLES", "MIÉRCOLES" -> Dia.MIERCOLES;
            case "J", "JUEVES" -> Dia.JUEVES;
            case "V", "VIERNES" -> Dia.VIERNES;
            case "S", "SABADO", "SÁBADO" -> Dia.SABADO;
            default -> Dia.LUNES;
        };
    }

    private LocalTime parsearHora(String hhmm) {
        String normalizada = hhmm.length() == 3 ? "0" + hhmm : hhmm;
        int hora = Integer.parseInt(normalizada.substring(0, 2));
        int minuto = Integer.parseInt(normalizada.substring(2, 4));
        return LocalTime.of(hora, minuto);
    }

    private String repararMojibake(String texto) {
        if (texto == null || texto.isEmpty()) {
            return "";
        }
        try {
            byte[] bytes = texto.getBytes(StandardCharsets.ISO_8859_1);
            String corregido = new String(bytes, StandardCharsets.UTF_8);
            return corregido.contains("\uFFFD") ? texto : corregido;
        } catch (Exception e) {
            return texto;
        }
    }

    private List<Grupo> parsearGrupos(String listaGruposStr) {
        List<Grupo> grupos = new ArrayList<>();
        if (listaGruposStr.isEmpty()) {
            return grupos;
        }
        for (String item : listaGruposStr.split(";")) {
            String token = item.trim();
            if (token.isEmpty()) {
                continue;
            }
            String[] partes = token.split(":", 2);
            String codigo = partes[0].trim().toUpperCase();
            int numGrupo = 1;
            if (partes.length >= 2) {
                numGrupo = Integer.parseInt(partes[1].split("@")[0].trim());
            }
            String clave = AdaptadorCatalogoC.claveGrupo(codigo, numGrupo);
            if (catalogoGrupos.containsKey(clave)) {
                grupos.add(catalogoGrupos.get(clave));
            } else {
                grupos.add(new Grupo(
                        new Curso(codigo, "Curso " + codigo, 4),
                        numGrupo,
                        List.of(new Bloque(Dia.LUNES, LocalTime.of(8, 0), LocalTime.of(9, 50)))
                ));
            }
        }
        return grupos;
    }
}