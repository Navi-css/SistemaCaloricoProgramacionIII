package sistemacalorico.interfaz;

import sistemacalorico.negocio.GestorPlan;
import sistemacalorico.negocio.SistemaCalorico;

import javax.swing.UIManager;

public class Main {

    public static void main(String[] args) {
        // para que las ventanas se vean como las de windows
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            System.out.println("no se pudo cambiar el diseño de la ventana");
        }

        SistemaCalorico sistema = new SistemaCalorico();
        // el gestor del plan usa el mismo historial para que deshacer tambien revierta el plan
        GestorPlan gestorPlan = new GestorPlan(sistema.getHistorial());
        sistema.cargarDatosIniciales();

        VentanaLogin login = new VentanaLogin(sistema, gestorPlan);
        login.setVisible(true);
    }
}
