package sistemacalorico.interfaz;

import sistemacalorico.negocio.GestorPlan;
import sistemacalorico.negocio.SistemaCalorico;

import javax.swing.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

// ventana de inicio de sesion, el diseño esta en VentanaLogin.form
public class VentanaLogin extends JFrame implements ActionListener {

    // componentes del .form
    private JPanel panelPrincipal;
    private JTextField txtCedula;
    private JPasswordField txtContrasena;
    private JLabel lblError;
    private JButton btnEntrar;

    private SistemaCalorico sistema;
    private GestorPlan gestorPlan;

    public VentanaLogin(SistemaCalorico sistema, GestorPlan gestorPlan) {
        this.sistema = sistema;
        this.gestorPlan = gestorPlan;

        setContentPane(panelPrincipal);
        setTitle("sistema calórico - iniciar sesión");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        btnEntrar.addActionListener(this);
        txtContrasena.addActionListener(this); // para entrar con enter desde la contraseña

        pack();
        setResizable(false);
        setLocationRelativeTo(null);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        iniciarSesion();
    }

    // si la cedula y la contraseña estan bien se abre la ventana principal
    // el mensaje de error no dice cual de las dos fallo, para no dar pistas
    private void iniciarSesion() {
        String cedula = txtCedula.getText().trim();
        String contrasena = new String(txtContrasena.getPassword());
        SistemaCalorico.ResultadoLogin resultado = sistema.autenticar(cedula, contrasena);
        if (resultado == null) {
            lblError.setText("cédula o contraseña incorrectas.");
            return;
        }
        dispose();
        InterfazMejorada ventana = new InterfazMejorada(sistema, gestorPlan, resultado.esAdmin, resultado.usuario);
        ventana.setVisible(true);
    }
}
