import adaptador.CargadorDatos;
import controlador.ControladorPrincipal;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.util.List;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import modelo.Bloque;
import modelo.Combinacion;
import modelo.CombinacionRechazada;
import modelo.CombinacionValida;
import modelo.Curso;
import modelo.Dia;
import modelo.Grupo;
import vista.VentanaPrincipal;

public class Main {

    public static void main(String[] args) {
        String rutaProlog = obtenerArgumento(args, "--prolog", "Output/resultado.json");
         String rutaCatalogo = obtenerArgumento(args, "--catalogo", "Output/catalogoExp.json");

        SwingUtilities.invokeLater(() -> {
            List<Combinacion> combinaciones;
            if (Files.exists(Path.of(rutaProlog))) {
                try {
                    combinaciones = new CargadorDatos().cargarDesdeArchivos(rutaProlog, rutaCatalogo);
                } catch (IOException ex) {
                    JOptionPane.showMessageDialog(
                            null,
                            "No se pudo leer " + rutaProlog + ": " + ex.getMessage()
                                    + "\nSe cargarán datos de ejemplo.",
                            "Advertencia de integración",
                            JOptionPane.WARNING_MESSAGE
                    );
                    combinaciones = datosEjemplo();
                }
            } else {
                combinaciones = datosEjemplo();
            }

            VentanaPrincipal ventana = new VentanaPrincipal("CEmestre - Constructor de Horarios (Etapa 4)");
            new ControladorPrincipal(combinaciones, ventana);
            ventana.setVisible(true);
        });
    }

    private static String obtenerArgumento(String[] args, String clave, String defecto) {
        for (int i = 0; i < args.length - 1; i++) {
            if (args[i].equals(clave)) {
                return args[i + 1];
            }
        }
        return defecto;
    }

    private static List<Combinacion> datosEjemplo() {
        Curso ce1106 = new Curso("CE1106", "Paradigmas de Programación", 4);
        Curso ma0101 = new Curso("MA0101", "Cálculo y Álgebra Lineal", 4);

        Grupo g1 = new Grupo(ce1106, 1, List.of(
                new Bloque(Dia.LUNES, LocalTime.of(7, 30), LocalTime.of(9, 20)),
                new Bloque(Dia.JUEVES, LocalTime.of(7, 30), LocalTime.of(9, 20))
        ));
        Grupo g2 = new Grupo(ma0101, 2, List.of(
                new Bloque(Dia.LUNES, LocalTime.of(9, 30), LocalTime.of(11, 20)),
                new Bloque(Dia.JUEVES, LocalTime.of(13, 0), LocalTime.of(14, 50))
        ));

        return List.of(
                new CombinacionValida(List.of(g1, g2)),
                new CombinacionRechazada(List.of(g1), "Excede el límite de créditos por área según política académica")
        );
    }
}