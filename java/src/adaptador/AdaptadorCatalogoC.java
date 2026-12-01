package adaptador;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import modelo.Bloque;
import modelo.Curso;
import modelo.Dia;
import modelo.Grupo;

public class AdaptadorCatalogoC implements FuenteDatos {

    private static final Pattern P_CODIGO = Pattern.compile("\"codigo\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern P_NOMBRE = Pattern.compile("\"nombre\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern P_CREDITOS = Pattern.compile("\"creditos\"\\s*:\\s*(\\d+)");
    private static final Pattern P_NUMERO_GRUPO = Pattern.compile("\"(?:numero|grupo)\"\\s*:\\s*\"?(\\d+)\"?");

    private static final Pattern P_DIA = Pattern.compile("\"dia\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern P_INICIO = Pattern.compile("\"(?:inicio|horaInicio|desde)\"\\s*:\\s*\"?([^\",}\\s]+)\"?");
    private static final Pattern P_FIN = Pattern.compile("\"(?:fin|horaFin|hasta)\"\\s*:\\s*\"?([^\",}\\s]+)\"?");

    @Override
    public Map<String, Grupo> cargar(String rutaArchivo) throws IOException {
        Map<String, Grupo> gruposPorClave = new HashMap<>();
        Path path = Path.of(rutaArchivo);
        if (!Files.exists(path)) {
            throw new IOException("No se encontró el catálogo de C: " + rutaArchivo);
        }

        String contenido = Files.readString(path, StandardCharsets.UTF_8).trim();

        // 1. Arreglo "cursos" o JSON raíz en forma de arreglo [...]
        String arregloCursos = extraerArregloPorClave(contenido, "cursos");
        if (arregloCursos.isEmpty() && contenido.startsWith("[") && contenido.endsWith("]")) {
            arregloCursos = contenido.substring(1, contenido.length() - 1);
        }

        if (!arregloCursos.isEmpty()) {
            for (String objCurso : dividirObjetosNivelSuperior(arregloCursos)) {
                String codigo = extraerPrimerGrupo(P_CODIGO, objCurso);
                if (codigo.isEmpty()) {
                    continue;
                }
                String nombre = repararMojibake(extraerPrimerGrupo(P_NOMBRE, objCurso));
                String credStr = extraerPrimerGrupo(P_CREDITOS, objCurso);
                int creditos = credStr.isEmpty() ? 4 : Integer.parseInt(credStr);

                Curso curso = new Curso(codigo, nombre.isEmpty() ? "Curso " + codigo : nombre, creditos);

                String arregloGrupos = extraerArregloPorClave(objCurso, "grupos");
                List<String> objetosGrupo = dividirObjetosNivelSuperior(arregloGrupos);
                if (objetosGrupo.isEmpty()) {
                    List<Bloque> bloquesDirectos = extraerBloquesDesdeFragmento(objCurso);
                    if (!bloquesDirectos.isEmpty()) {
                        gruposPorClave.put(claveGrupo(codigo, 1), new Grupo(curso, 1, bloquesDirectos));
                    }
                    continue;
                }

                for (String objGrupo : objetosGrupo) {
                    String numStr = extraerPrimerGrupo(P_NUMERO_GRUPO, objGrupo);
                    int numGrupo = numStr.isEmpty() ? 1 : Integer.parseInt(numStr);

                    String arregloClases = extraerArregloPorClave(objGrupo, "clases");
                    if (arregloClases.isEmpty()) {
                        arregloClases = extraerArregloPorClave(objGrupo, "bloques");
                    }
                    if (arregloClases.isEmpty()) {
                        arregloClases = extraerArregloPorClave(objGrupo, "horario");
                    }

                    List<Bloque> bloques = extraerBloquesDesdeFragmento(
                            arregloClases.isEmpty() ? objGrupo : arregloClases
                    );
                    gruposPorClave.put(claveGrupo(codigo, numGrupo), new Grupo(curso, numGrupo, bloques));
                }
            }
        }

        if (!gruposPorClave.isEmpty()) {
            return gruposPorClave;
        }

        // 2. Fallback para formato de líneas separadas por |
        for (String linea : Files.readAllLines(path, StandardCharsets.UTF_8)) {
            String limpia = linea.trim();
            if (limpia.isEmpty() || limpia.startsWith("#")) {
                continue;
            }
            String[] partes = limpia.split("\\|");
            if (partes.length >= 4 && partes[0].equalsIgnoreCase("CURSO")) {
                String codigo = partes[1].trim();
                String nombre = partes[2].trim();
                int creditos = Integer.parseInt(partes[3].trim());
                int numGrupo = partes.length >= 5 ? Integer.parseInt(partes[4].trim()) : 1;
                Curso curso = new Curso(codigo, nombre, creditos);

                List<Bloque> bloques = new ArrayList<>();
                if (partes.length >= 6 && !partes[5].isBlank()) {
                    for (String bStr : partes[5].split(",")) {
                        Bloque bloque = parsearBloque(bStr.trim());
                        if (bloque != null) {
                            bloques.add(bloque);
                        }
                    }
                }
                gruposPorClave.put(claveGrupo(codigo, numGrupo), new Grupo(curso, numGrupo, bloques));
            }
        }

        return gruposPorClave;
    }

    private List<Bloque> extraerBloquesDesdeFragmento(String fragmento) {
        List<Bloque> bloques = new ArrayList<>();
        List<String> objetosBloque = dividirObjetosNivelSuperior(fragmento);
        List<String> candidatos = objetosBloque.isEmpty() ? List.of(fragmento) : objetosBloque;

        for (String obj : candidatos) {
            String diaStr = extraerPrimerGrupo(P_DIA, obj);
            String inicioStr = extraerPrimerGrupo(P_INICIO, obj);
            String finStr = extraerPrimerGrupo(P_FIN, obj);
            if (!diaStr.isEmpty() && !inicioStr.isEmpty() && !finStr.isEmpty()) {
                Dia dia = parsearDia(diaStr);
                if (dia != null) {
                    bloques.add(new Bloque(dia, parsearHora(inicioStr), parsearHora(finStr)));
                }
            }
        }
        return bloques;
    }

    private String extraerArregloPorClave(String json, String clave) {
        Matcher m = Pattern.compile("\"" + Pattern.quote(clave) + "\"\\s*:\\s*\\[").matcher(json);
        if (!m.find()) {
            return "";
        }
        int inicioCorchete = m.end() - 1;
        int finCorchete = encontrarCierre(json, inicioCorchete, '[', ']');
        if (finCorchete <= inicioCorchete) {
            return "";
        }
        return json.substring(inicioCorchete + 1, finCorchete);
    }

    private List<String> dividirObjetosNivelSuperior(String contenidoArreglo) {
        List<String> objetos = new ArrayList<>();
        if (contenidoArreglo == null || contenidoArreglo.isEmpty()) {
            return objetos;
        }
        int i = 0;
        boolean enCadena = false;
        boolean escapado = false;

        while (i < contenidoArreglo.length()) {
            char c = contenidoArreglo.charAt(i);
            if (enCadena) {
                if (escapado) {
                    escapado = false;
                } else if (c == '\\') {
                    escapado = true;
                } else if (c == '"') {
                    enCadena = false;
                }
                i++;
                continue;
            }
            if (c == '"') {
                enCadena = true;
                i++;
                continue;
            }
            if (c == '{') {
                int fin = encontrarCierre(contenidoArreglo, i, '{', '}');
                if (fin > i) {
                    objetos.add(contenidoArreglo.substring(i, fin + 1));
                    i = fin + 1;
                    continue;
                }
            }
            i++;
        }
        return objetos;
    }

    private int encontrarCierre(String texto, int inicio, char apertura, char cierre) {
        int nivel = 0;
        boolean enCadena = false;
        boolean escapado = false;

        for (int i = inicio; i < texto.length(); i++) {
            char c = texto.charAt(i);
            if (enCadena) {
                if (escapado) {
                    escapado = false;
                } else if (c == '\\') {
                    escapado = true;
                } else if (c == '"') {
                    enCadena = false;
                }
                continue;
            }
            if (c == '"') {
                enCadena = true;
            } else if (c == apertura) {
                nivel++;
            } else if (c == cierre) {
                nivel--;
                if (nivel == 0) {
                    return i;
                }
            }
        }
        return -1;
    }

    private String extraerPrimerGrupo(Pattern patron, String texto) {
        Matcher m = patron.matcher(texto);
        return m.find() ? m.group(1).trim() : "";
    }

    private Bloque parsearBloque(String texto) {
        String[] partes = texto.split("[@:]", 2);
        if (partes.length < 2) {
            return null;
        }
        Dia dia = parsearDia(partes[0]);
        String[] horas = partes[1].split("-");
        if (dia == null || horas.length != 2) {
            return null;
        }
        return new Bloque(dia, parsearHora(horas[0].trim()), parsearHora(horas[1].trim()));
    }

    private LocalTime parsearHora(String raw) {
        String limp = raw.trim();
        if (limp.contains(":")) {
            String[] hms = limp.split(":");
            int h = Integer.parseInt(hms[0].trim());
            int m = Integer.parseInt(hms[1].trim());
            return LocalTime.of(h, m);
        }
        String normalizada = limp.length() == 3 ? "0" + limp : limp;
        int hora = Integer.parseInt(normalizada.substring(0, 2));
        int minuto = Integer.parseInt(normalizada.substring(2, 4));
        return LocalTime.of(hora, minuto);
    }

    private Dia parsearDia(String raw) {
        String normalizado = raw.trim().toUpperCase()
                .replace("Á", "A").replace("É", "E").replace("Í", "I")
                .replace("Ó", "O").replace("Ú", "U");
        switch (normalizado) {
            case "L":
                return Dia.LUNES;
            case "K":
                return Dia.MARTES;
            case "M":
                return Dia.MIERCOLES;
            case "J":
                return Dia.JUEVES;
            case "V":
                return Dia.VIERNES;
            case "S":
                return Dia.SABADO;
            default:
                for (Dia d : Dia.values()) {
                    if (d.name().equals(normalizado) || d.getNombre().toUpperCase().startsWith(normalizado)) {
                        return d;
                    }
                }
                return null;
        }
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

    public static String claveGrupo(String codigoCurso, int numeroGrupo) {
        return codigoCurso.trim().toUpperCase() + "#" + numeroGrupo;
    }
}