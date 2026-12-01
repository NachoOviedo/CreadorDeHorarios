import controlador.ControladorPrincipal;
import java.time.LocalTime;
import java.util.List;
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
        SwingUtilities.invokeLater(() -> {
            VentanaPrincipal ventana = new VentanaPrincipal("CEmestre - Constructor de Horarios (Etapa 4)");
            new ControladorPrincipal(datosEjemplo(), ventana);
            ventana.setVisible(true);
        });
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

        Combinacion valida = new CombinacionValida(List.of(g1, g2));
        Combinacion rechazada = new CombinacionRechazada(
                List.of(g1),
                "Excede el límite de créditos por área según política académica"
        );

        return List.of(valida, rechazada);
    }
}