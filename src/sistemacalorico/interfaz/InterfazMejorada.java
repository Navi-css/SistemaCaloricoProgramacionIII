package sistemacalorico.interfaz;

import sistemacalorico.modelo.Alimento;
import sistemacalorico.modelo.NivelActividad;
import sistemacalorico.modelo.PlanAlimenticio;
import sistemacalorico.modelo.RegistroDiario;
import sistemacalorico.modelo.Reporte;
import sistemacalorico.modelo.Sexo;
import sistemacalorico.modelo.Usuario;
import sistemacalorico.negocio.GestorPlan;
import sistemacalorico.negocio.SistemaCalorico;

import javax.swing.*;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.table.DefaultTableModel;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.text.ParseException;
import java.time.LocalDate;
import java.util.ArrayList;

// ventana principal del sistema, el diseño esta en InterfazMejorada.form
public class InterfazMejorada extends JFrame implements ActionListener, ListSelectionListener {

    // componentes del .form (intellij los crea solos)
    private JPanel panelPrincipal;
    private JList<Usuario> listUsuarios;
    private JLabel lblNombre;
    private JLabel lblEdad;
    private JLabel lblAltura;
    private JLabel lblPesoInicial;
    private JLabel lblPesoObjetivo;
    private JLabel lblCalorias;
    private JProgressBar barProgreso;
    private JButton btnAgregar;
    private JButton btnSeleccionar;
    private JButton btnActualizar;
    private JButton btnEliminar;
    private JButton btnRegistrar;
    private JButton btnAnalisis;
    private JButton btnAlertas;
    private JButton btnPlanificar;
    private JButton btnSustitutos;
    private JButton btnDeshacer;
    private JButton btnPerfil;
    private JButton btnHistorial;
    private JButton btnReporte;
    private JButton btnObjetivo;
    private JButton btnCrearPlan;
    private JButton btnEditarPlan;
    private JButton btnVerPlan;
    private JButton btnCompararPlan;
    private JTabbedPane tabs;
    private JTextArea txtLog;
    private JButton btnLimpiarLog;
    private JTable tablaHistorial;
    private JButton btnVerDetalle;
    private JButton btnVerificar;
    private JTable tablaPlan;
    private JTable tablaReporte;
    private GraficoPeso graficoPeso;

    // posicion de cada pestaña de abajo
    private static final int TAB_LOGS = 0;
    private static final int TAB_HISTORIAL = 1;
    private static final int TAB_PLAN = 2;
    private static final int TAB_REPORTE = 3;

    private static final String[] TIEMPOS = {"desayuno", "almuerzo", "cena"};

    private SistemaCalorico sistema;
    private GestorPlan gestorPlan;
    private boolean esAdmin;        // el administrador ve a todos los usuarios
    private Usuario usuarioPropio;  // si no es admin, este es su usuario

    private DefaultListModel<Usuario> modeloUsuarios = new DefaultListModel<>();
    private DefaultTableModel modeloHistorial;
    private DefaultTableModel modeloPlan;
    private DefaultTableModel modeloReporte;

    public InterfazMejorada(SistemaCalorico sistema, GestorPlan gestorPlan, boolean esAdmin, Usuario usuarioPropio) {
        this.sistema = sistema;
        this.gestorPlan = gestorPlan;
        this.esAdmin = esAdmin;
        this.usuarioPropio = usuarioPropio;

        setContentPane(panelPrincipal);
        setTitle("sistema calórico - interfaz mejorada");
        setSize(1200, 860);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        listUsuarios.setModel(modeloUsuarios);
        listUsuarios.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        // las tablas son solo para ver, por eso no se pueden editar
        modeloHistorial = new DefaultTableModel(new Object[]{"fecha", "peso (kg)", "calorías (kcal)", "bloque semana", "detalle", "cumple plan"}, 0);
        tablaHistorial.setModel(modeloHistorial);
        tablaHistorial.setDefaultEditor(Object.class, null);
        modeloPlan = new DefaultTableModel(new Object[]{"tiempo de comida", "alimento", "porciones", "calorías (kcal)"}, 0);
        tablaPlan.setModel(modeloPlan);
        tablaPlan.setDefaultEditor(Object.class, null);
        modeloReporte = new DefaultTableModel(new Object[]{"semana", "prom. peso (kg)", "prom. anterior (kg)", "variación", "recomendación"}, 0);
        tablaReporte.setModel(modeloReporte);
        tablaReporte.setDefaultEditor(Object.class, null);

        JButton[] botones = {btnAgregar, btnSeleccionar, btnActualizar, btnEliminar, btnRegistrar, btnAnalisis,
                btnAlertas, btnPlanificar, btnSustitutos, btnDeshacer, btnPerfil, btnHistorial, btnReporte,
                btnObjetivo, btnCrearPlan, btnEditarPlan, btnVerPlan, btnCompararPlan, btnLimpiarLog,
                btnVerDetalle, btnVerificar};
        for (JButton b : botones) {
            b.addActionListener(this);
        }
        listUsuarios.addListSelectionListener(this);

        // un usuario normal no puede administrar a los demas usuarios
        if (!esAdmin) {
            btnAgregar.setEnabled(false);
            btnEliminar.setEnabled(false);
            btnSeleccionar.setEnabled(false);
            btnPlanificar.setEnabled(false);
        }

        refrescarLista();
        txtLog.append("se cargaron los datos de ejemplo.\n");

        // si no es admin se deja seleccionado su propio perfil
        if (!esAdmin) {
            int indice = sistema.getUsuarios().indexOf(usuarioPropio);
            sistema.setUsuarioActivo(indice);
            listUsuarios.setSelectedValue(usuarioPropio, true);
            actualizarPanelPerfil(usuarioPropio);
            refrescarHistorial();
            refrescarPlanTabla();
            graficoPeso.setUsuario(usuarioPropio);
        }
    }

    // aqui llegan todos los botones y se ve cual se presiono
    @Override
    public void actionPerformed(ActionEvent e) {
        Object origen = e.getSource();
        if (origen == btnAgregar) {
            agregarUsuario();
        } else if (origen == btnSeleccionar) {
            seleccionarUsuario();
        } else if (origen == btnActualizar) {
            actualizarPerfil();
        } else if (origen == btnEliminar) {
            eliminarUsuario();
        } else if (origen == btnRegistrar) {
            abrirRegistroDiario();
        } else if (origen == btnAnalisis) {
            abrirAnalisisSemanal();
        } else if (origen == btnAlertas) {
            verAlertas();
        } else if (origen == btnPlanificar) {
            planificarReportes();
        } else if (origen == btnSustitutos) {
            sugerirSustitutos();
        } else if (origen == btnDeshacer) {
            txtLog.append(sistema.deshacer() + "\n");
            refrescarTodo();
        } else if (origen == btnPerfil) {
            mostrarPerfil();
        } else if (origen == btnHistorial) {
            mostrarHistorial();
        } else if (origen == btnReporte) {
            reporteDeProgreso();
        } else if (origen == btnObjetivo) {
            consultarObjetivo();
        } else if (origen == btnCrearPlan) {
            crearPlan();
        } else if (origen == btnEditarPlan) {
            editarPlan();
        } else if (origen == btnVerPlan) {
            txtLog.append(gestorPlan.formatearPlan(sistema.getUsuarioActivoObj()) + "\n");
            refrescarPlanTabla();
            tabs.setSelectedIndex(TAB_PLAN);
        } else if (origen == btnCompararPlan) {
            txtLog.append(gestorPlan.compararConUsuario(sistema.getUsuarioActivoObj()) + "\n");
        } else if (origen == btnLimpiarLog) {
            txtLog.setText("");
        } else if (origen == btnVerDetalle) {
            verDetalleDelDia();
        } else if (origen == btnVerificar) {
            verificarCumplimiento();
        }
    }

    // cuando se elige un usuario de la lista se muestran sus datos
    @Override
    public void valueChanged(ListSelectionEvent e) {
        if (!e.getValueIsAdjusting()) {
            Usuario u = listUsuarios.getSelectedValue();
            actualizarPanelPerfil(u);
            refrescarHistorial();
            refrescarPlanTabla();
            graficoPeso.setUsuario(u);
        }
    }

    // usuarios

    private void agregarUsuario() {
        JTextField tfNombre = new JTextField();
        JTextField tfCedula = new JTextField();
        JPasswordField tfContrasena = new JPasswordField();
        JTextField tfPesoIni = new JTextField();
        JTextField tfPesoObj = new JTextField();
        JTextField tfAltura = new JTextField();
        JSpinner spFecha = new JSpinner();
        Utilidades.configurarSpinnerFecha(spFecha, LocalDate.of(1990, 1, 1));
        JComboBox<String> cbSexo = new JComboBox<>(new String[]{"m", "f"});
        JComboBox<String> cbNivel = new JComboBox<>(NivelActividad.etiquetas());

        JPanel p = new JPanel(new GridLayout(0, 2, 6, 6));
        p.add(new JLabel("nombre:"));
        p.add(tfNombre);
        p.add(new JLabel("cédula:"));
        p.add(tfCedula);
        p.add(new JLabel("contraseña:"));
        p.add(tfContrasena);
        p.add(new JLabel("peso inicial (kg):"));
        p.add(tfPesoIni);
        p.add(new JLabel("peso objetivo (kg):"));
        p.add(tfPesoObj);
        p.add(new JLabel("altura (cm):"));
        p.add(tfAltura);
        p.add(new JLabel("fecha nacimiento (aaaa-mm-dd):"));
        p.add(spFecha);
        p.add(new JLabel("sexo:"));
        p.add(cbSexo);
        p.add(new JLabel("nivel actividad:"));
        p.add(cbNivel);

        // se vuelve a mostrar el formulario (con lo ya escrito) mientras la fecha no sea valida
        while (true) {
            int res = JOptionPane.showConfirmDialog(this, p, "crear usuario", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (res != JOptionPane.OK_OPTION) {
                return;
            }
            try {
                spFecha.commitEdit();
            } catch (ParseException pe) {
                JOptionPane.showMessageDialog(this, "la fecha de nacimiento no es válida. usa el formato aaaa-mm-dd con un mes (1-12) y un día reales.",
                        "fecha inválida", JOptionPane.ERROR_MESSAGE);
                continue;
            }
            try {
                String nombre = tfNombre.getText().trim();
                String cedula = tfCedula.getText().trim();
                String contrasena = new String(tfContrasena.getPassword());
                double pesoIni = Utilidades.parsearDecimal(tfPesoIni.getText());
                double pesoObj = Utilidades.parsearDecimal(tfPesoObj.getText());
                double altura = Utilidades.parsearDecimal(tfAltura.getText());
                LocalDate fecha = Utilidades.fechaDe(spFecha);
                Sexo sexo = Sexo.desdeTexto((String) cbSexo.getSelectedItem());
                NivelActividad nivel = NivelActividad.desdeTexto((String) cbNivel.getSelectedItem());
                String salida = sistema.agregarUsuario(nombre, cedula, contrasena, pesoIni, pesoObj, altura, fecha, sexo, nivel);
                txtLog.append(salida + "\n");
                refrescarLista();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "datos inválidos.", "error", JOptionPane.ERROR_MESSAGE);
            }
            return;
        }
    }

    private void seleccionarUsuario() {
        int indice = listUsuarios.getSelectedIndex();
        if (indice < 0) {
            JOptionPane.showMessageDialog(this, "selecciona un usuario.", "atención", JOptionPane.WARNING_MESSAGE);
            return;
        }
        sistema.setUsuarioActivo(indice);
        txtLog.append("usuario activo: " + sistema.getUsuarioActivoObj().getNombre() + "\n");
    }

    private void actualizarPerfil() {
        Usuario u = sistema.getUsuarioActivoObj();
        if (u == null) {
            txtLog.append("no hay usuario activo.\n");
            return;
        }
        JTextField tfPesoObj = new JTextField(String.valueOf(u.getPesoObjetivo()));
        JComboBox<String> cbNivel = new JComboBox<>(NivelActividad.etiquetas());
        cbNivel.setSelectedItem(u.getNivelActividad().getEtiqueta());
        JPanel p = new JPanel(new GridLayout(0, 2, 6, 6));
        p.add(new JLabel("peso objetivo (kg):"));
        p.add(tfPesoObj);
        p.add(new JLabel("nivel actividad:"));
        p.add(cbNivel);
        int res = JOptionPane.showConfirmDialog(this, p, "actualizar perfil de " + u.getNombre(), JOptionPane.OK_CANCEL_OPTION);
        if (res != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            double pesoObj = Utilidades.parsearDecimal(tfPesoObj.getText());
            NivelActividad nivel = NivelActividad.desdeTexto((String) cbNivel.getSelectedItem());
            txtLog.append(sistema.actualizarUsuario(u, pesoObj, nivel) + "\n");
            refrescarLista();
            actualizarPanelPerfil(u);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "datos inválidos.", "error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void eliminarUsuario() {
        Usuario u = listUsuarios.getSelectedValue();
        if (u == null) {
            JOptionPane.showMessageDialog(this, "selecciona un usuario.", "atención", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int confirmar = JOptionPane.showConfirmDialog(this, "¿eliminar a " + u.getNombre() + "? puedes revertirlo con deshacer última acción.",
                "confirmar eliminación", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirmar == JOptionPane.YES_OPTION) {
            txtLog.append(sistema.eliminarUsuario(u) + "\n");
            refrescarLista();
            refrescarHistorial();
            graficoPeso.setUsuario(sistema.getUsuarioActivoObj());
        }
    }

    private void mostrarPerfil() {
        Usuario u = sistema.getUsuarioActivoObj();
        if (u == null) {
            txtLog.append("no hay usuario activo.\n");
            return;
        }
        txtLog.append(u.formatearPerfil() + "\n");
    }

    // modulos 4 y 5

    private void abrirRegistroDiario() {
        Usuario u = sistema.getUsuarioActivoObj();
        if (u == null) {
            txtLog.append("no hay usuario activo.\n");
            return;
        }
        // sin plan no se puede registrar, el dia 1 se crea solo al guardar el primer plan
        if (!u.tienePlanAlimenticio()) {
            JOptionPane.showMessageDialog(this,
                    u.getNombre() + " todavía no tiene un plan alimenticio asignado.\n"
                            + "crea su plan primero: el primer día de seguimiento se registra automáticamente\n"
                            + "con su peso inicial en cuanto se guarda el plan.",
                    "falta plan alimenticio", JOptionPane.WARNING_MESSAGE);
            return;
        }
        VentanaRegistroDiario ventana = new VentanaRegistroDiario(this, sistema, gestorPlan, u);
        ventana.setVisible(true);
    }

    private void abrirAnalisisSemanal() {
        Usuario u = sistema.getUsuarioActivoObj();
        if (u == null) {
            txtLog.append("no hay usuario activo.\n");
            return;
        }
        VentanaAnalisisSemanal ventana = new VentanaAnalisisSemanal(this, sistema, esAdmin, u, VentanaAnalisisSemanal.PESTANA_SEMANAS);
        ventana.setVisible(true);
    }

    private void verAlertas() {
        Usuario u = usuarioPropio;
        Usuario soloEste = usuarioPropio;
        if (esAdmin) {
            u = sistema.getUsuarioActivoObj();
            soloEste = null; // el admin ve las alertas de todos
        }
        txtLog.append(sistema.formatearAlertas(soloEste) + "\n");
        VentanaAnalisisSemanal ventana = new VentanaAnalisisSemanal(this, sistema, esAdmin, u, VentanaAnalisisSemanal.PESTANA_ALERTAS);
        ventana.setVisible(true);
    }

    private void planificarReportes() {
        VentanaAnalisisSemanal ventana = new VentanaAnalisisSemanal(this, sistema, esAdmin, sistema.getUsuarioActivoObj(),
                VentanaAnalisisSemanal.PESTANA_PLANIFICACION);
        ventana.setVisible(true);
    }

    // consulta el grafo de sustitucion: dijkstra propone alimentos mas ligeros
    private void sugerirSustitutos() {
        ArrayList<Alimento> catalogo = gestorPlan.getCatalogo();
        JComboBox<Alimento> cbAlimento = new JComboBox<>();
        for (Alimento a : catalogo) {
            cbAlimento.addItem(a);
        }
        cbAlimento.setSelectedIndex(3);
        JTextField tfPorciones = new JTextField("1");
        JTextField tfExceso = new JTextField("150");
        JPanel p = new JPanel(new GridLayout(0, 2, 6, 6));
        p.add(new JLabel("alimento a reemplazar:"));
        p.add(cbAlimento);
        p.add(new JLabel("porciones consumidas:"));
        p.add(tfPorciones);
        p.add(new JLabel("exceso a cubrir en kcal:"));
        p.add(tfExceso);
        int res = JOptionPane.showConfirmDialog(this, p, "sugerir sustitutos", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            double porciones = Utilidades.parsearDecimal(tfPorciones.getText());
            double exceso = Utilidades.parsearDecimal(tfExceso.getText());
            if (porciones <= 0 || exceso < 0) {
                JOptionPane.showMessageDialog(this, "las porciones deben ser mayores que cero y el exceso no puede ser negativo.",
                        "error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            Alimento elegido = (Alimento) cbAlimento.getSelectedItem();
            txtLog.append(gestorPlan.sugerirSustitutos(elegido, exceso, porciones) + "\n");
            tabs.setSelectedIndex(TAB_LOGS);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "porciones y exceso deben ser números.", "error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // historial y reportes

    private void mostrarHistorial() {
        Usuario u = sistema.getUsuarioActivoObj();
        if (u == null) {
            txtLog.append("no hay usuario activo.\n");
            return;
        }
        txtLog.append(u.formatearHistorial() + "\n");
        refrescarHistorial();
        tabs.setSelectedIndex(TAB_HISTORIAL);
    }

    private void reporteDeProgreso() {
        Usuario u = sistema.getUsuarioActivoObj();
        if (u == null) {
            txtLog.append("no hay usuario activo.\n");
            return;
        }
        String s = JOptionPane.showInputDialog(this, "número de semanas a incluir:", "4");
        if (s == null) {
            return;
        }
        try {
            int numSemanas = Integer.parseInt(s.trim());
            Reporte rep = sistema.generarReporte(u, numSemanas);
            txtLog.append(rep.formatearReporte() + "\n");
            refrescarReporteTabla(rep);
            tabs.setSelectedIndex(TAB_REPORTE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "número inválido.", "error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void consultarObjetivo() {
        Usuario u = sistema.getUsuarioActivoObj();
        if (u == null) {
            txtLog.append("no hay usuario activo.\n");
            return;
        }
        Reporte rep = new Reporte(u);
        txtLog.append(rep.formatearConsultaObjetivo() + "\n");
    }

    // muestra todo lo que se comio el dia seleccionado en el historial
    private void verDetalleDelDia() {
        Usuario u = sistema.getUsuarioActivoObj();
        int fila = tablaHistorial.getSelectedRow();
        if (u == null || fila < 0 || fila >= u.getRegistros().size()) {
            JOptionPane.showMessageDialog(this, "selecciona primero un día en la tabla de historial.", "sin selección",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        RegistroDiario r = u.getRegistros().get(fila);
        if (!r.tieneDetalleAlimentos()) {
            JOptionPane.showMessageDialog(this, "este día no tiene un desglose de alimentos (se guardó solo con el total de calorías).",
                    "sin detalle", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        JOptionPane.showMessageDialog(this, r.formatear(), "desglose del " + r.getFecha(), JOptionPane.PLAIN_MESSAGE);
    }

    // revisa si el dia seleccionado cumplio la meta de calorias
    private void verificarCumplimiento() {
        Usuario u = sistema.getUsuarioActivoObj();
        int fila = tablaHistorial.getSelectedRow();
        if (u == null || fila < 0 || fila >= u.getRegistros().size()) {
            JOptionPane.showMessageDialog(this, "selecciona primero un día en la tabla de historial.", "sin selección",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        RegistroDiario r = u.getRegistros().get(fila);
        String resultado = gestorPlan.formatearCumplimiento(u, r);
        int tipo = JOptionPane.INFORMATION_MESSAGE;
        RegistroDiario.ResultadoCumplimiento rc = gestorPlan.verificarCumplimiento(u, r);
        if (rc != null && !rc.cumple()) {
            tipo = JOptionPane.WARNING_MESSAGE;
        }
        JOptionPane.showMessageDialog(this, resultado, "cumplimiento del " + r.getFecha(), tipo);
    }

    // plan alimenticio

    // pide alimento por alimento para desayuno, almuerzo y cena
    private void crearPlan() {
        Usuario u = sistema.getUsuarioActivoObj();
        if (u == null) {
            txtLog.append("no hay usuario activo. selecciona un usuario antes de crear su plan.\n");
            return;
        }
        PlanAlimenticio nuevoPlan = new PlanAlimenticio();
        ArrayList<Alimento> catalogo = gestorPlan.getCatalogo();
        String meta = String.format("meta calorica de %s: %.0f kcal/dia%n%n", u.getNombre(), u.getCaloriasActuales());

        for (int t = 0; t < TIEMPOS.length; t++) {
            boolean tieneAlMenosUno = false;
            while (true) {
                String mensaje = meta + Alimento.formatearLista(catalogo) + "\nelige un alimento para " + TIEMPOS[t] + " (número)";
                if (tieneAlMenosUno) {
                    mensaje += ", o 0 para terminar:";
                } else {
                    mensaje += ":";
                }
                String entrada = JOptionPane.showInputDialog(this, mensaje, "plan - " + TIEMPOS[t], JOptionPane.PLAIN_MESSAGE);
                if (entrada == null) {
                    txtLog.append("creación de plan cancelada.\n");
                    return;
                }
                try {
                    int opcion = Integer.parseInt(entrada.trim());
                    if (opcion == 0 && tieneAlMenosUno) {
                        break;
                    }
                    if (opcion < 1 || opcion > catalogo.size()) {
                        JOptionPane.showMessageDialog(this, "elige un número entre 1 y " + catalogo.size() + ".", "error", JOptionPane.ERROR_MESSAGE);
                        continue;
                    }
                    String porcionesTxt = JOptionPane.showInputDialog(this, "cantidad de porciones (ej: 1.5):", "1");
                    if (porcionesTxt == null) {
                        continue;
                    }
                    double porciones = Utilidades.parsearDecimal(porcionesTxt);
                    if (porciones <= 0) {
                        JOptionPane.showMessageDialog(this, "las porciones deben ser mayores a 0.", "error", JOptionPane.ERROR_MESSAGE);
                        continue;
                    }
                    nuevoPlan.agregarItem(t, catalogo.get(opcion - 1), porciones);
                    tieneAlMenosUno = true;
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, "entrada inválida.", "error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }

        boolean esPrimerPlan = !u.tienePlanAlimenticio();
        gestorPlan.establecerPlan(u, nuevoPlan);
        txtLog.append("plan guardado correctamente para " + u.getNombre() + ".\n");
        txtLog.append(gestorPlan.compararConUsuario(u) + "\n");

        // el dia 1 se registra cuando el usuario recibe su primer plan
        if (esPrimerPlan && u.cantidadRegistros() == 0) {
            sistema.registrarPrimerDia(u);
            refrescarHistorial();
            txtLog.append("se registró el primer día de seguimiento con el peso inicial del perfil.\n");
        }
        refrescarLista();
        refrescarPlanTabla();
        tabs.setSelectedIndex(TAB_PLAN);
    }

    private void editarPlan() {
        Usuario u = sistema.getUsuarioActivoObj();
        if (u == null) {
            txtLog.append("no hay usuario activo. selecciona un usuario antes de editar su plan.\n");
            return;
        }
        if (!u.tienePlanAlimenticio()) {
            txtLog.append("este usuario no tiene un plan todavía. usa crear plan alimenticio primero.\n");
            return;
        }
        PlanAlimenticio plan = u.getPlanAlimenticio();
        ArrayList<Alimento> catalogo = gestorPlan.getCatalogo();
        String[] opcionesMenu = {"agregar alimento", "quitar alimento", "terminar edición"};

        while (true) {
            String resumen = String.format("meta calórica de %s: %.0f kcal/día%ntotal actual del plan: %.0f kcal (diferencia: %+.0f kcal)%n%n%s",
                    u.getNombre(), u.getCaloriasActuales(), plan.calcularTotalCalorias(),
                    plan.calcularTotalCalorias() - u.getCaloriasActuales(), plan.formatearPlan());
            int accion = JOptionPane.showOptionDialog(this, resumen, "editar plan - " + u.getNombre(),
                    JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, opcionesMenu, opcionesMenu[0]);
            if (accion == JOptionPane.CLOSED_OPTION || accion == 2) {
                break;
            }
            int tiempo = JOptionPane.showOptionDialog(this, "¿en qué tiempo de comida?", "tiempo de comida",
                    JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, TIEMPOS, TIEMPOS[0]);
            if (tiempo < 0) {
                continue;
            }
            if (accion == 0) {
                agregarAlPlan(u, tiempo, catalogo);
            } else {
                quitarDelPlan(u, plan, tiempo);
            }
            refrescarPlanTabla();
        }

        txtLog.append("edición del plan de " + u.getNombre() + " finalizada.\n");
        txtLog.append(gestorPlan.compararConUsuario(u) + "\n");
        refrescarPlanTabla();
        tabs.setSelectedIndex(TAB_PLAN);
    }

    private void agregarAlPlan(Usuario u, int tiempo, ArrayList<Alimento> catalogo) {
        String mensaje = Alimento.formatearLista(catalogo) + "\nelige un alimento para " + TIEMPOS[tiempo] + " (número):";
        String entrada = JOptionPane.showInputDialog(this, mensaje, "agregar a " + TIEMPOS[tiempo], JOptionPane.PLAIN_MESSAGE);
        if (entrada == null) {
            return;
        }
        try {
            int opcion = Integer.parseInt(entrada.trim());
            if (opcion < 1 || opcion > catalogo.size()) {
                JOptionPane.showMessageDialog(this, "elige un número entre 1 y " + catalogo.size() + ".", "error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            String porcionesTxt = JOptionPane.showInputDialog(this, "cantidad de porciones (ej: 1.5):", "1");
            if (porcionesTxt == null) {
                return;
            }
            double porciones = Utilidades.parsearDecimal(porcionesTxt);
            if (porciones <= 0) {
                JOptionPane.showMessageDialog(this, "las porciones deben ser mayores a 0.", "error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            Alimento elegido = catalogo.get(opcion - 1);
            gestorPlan.agregarItemPlan(u, tiempo, elegido, porciones);
            txtLog.append("se agregó " + elegido.getNombre() + " (" + porciones + " porciones) a " + TIEMPOS[tiempo] + " de " + u.getNombre() + ".\n");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "entrada inválida.", "error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void quitarDelPlan(Usuario u, PlanAlimenticio plan, int tiempo) {
        ArrayList<PlanAlimenticio.ItemPlan> items = plan.obtenerLista(tiempo);
        if (items.isEmpty()) {
            JOptionPane.showMessageDialog(this, "no hay alimentos en " + TIEMPOS[tiempo] + " para quitar.", "sin alimentos",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String lista = "alimentos en " + TIEMPOS[tiempo] + ":\n";
        for (int i = 0; i < items.size(); i++) {
            PlanAlimenticio.ItemPlan it = items.get(i);
            lista += String.format("  %2d. %-12s  %.1f porcion(es)  ->  %.0f kcal%n",
                    (i + 1), it.getAlimento().getNombre(), it.getPorciones(), it.calcularCalorias());
        }
        String entrada = JOptionPane.showInputDialog(this, lista + "\n¿cuál quitar? (número):", "quitar de " + TIEMPOS[tiempo],
                JOptionPane.PLAIN_MESSAGE);
        if (entrada == null) {
            return;
        }
        try {
            int opcion = Integer.parseInt(entrada.trim());
            if (opcion < 1 || opcion > items.size()) {
                JOptionPane.showMessageDialog(this, "elige un número entre 1 y " + items.size() + ".", "error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            String nombreQuitado = items.get(opcion - 1).getAlimento().getNombre();
            gestorPlan.quitarItemPlan(u, tiempo, opcion - 1);
            txtLog.append("se quitó " + nombreQuitado + " de " + TIEMPOS[tiempo] + " de " + u.getNombre() + ".\n");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "entrada inválida.", "error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // refrescos de la ventana

    // el admin ve a todos los usuarios, un usuario normal solo se ve a si mismo
    private void refrescarLista() {
        modeloUsuarios.clear();
        if (esAdmin) {
            for (Usuario u : sistema.getUsuarios()) {
                modeloUsuarios.addElement(u);
            }
        } else {
            modeloUsuarios.addElement(usuarioPropio);
        }
    }

    private void refrescarHistorial() {
        modeloHistorial.setRowCount(0);
        Usuario u = sistema.getUsuarioActivoObj();
        if (u == null) {
            return;
        }
        for (RegistroDiario r : u.getRegistros()) {
            RegistroDiario.ResultadoCumplimiento rc = gestorPlan.verificarCumplimiento(u, r);
            String cumple;
            if (rc == null) {
                cumple = "n/d";
            } else if (rc.cumple()) {
                cumple = "sí";
            } else if (rc.seExcedio()) {
                cumple = String.format("no (exceso %.0f kcal)", rc.getExceso());
            } else {
                cumple = String.format("no (faltó %.0f kcal)", rc.getFaltante());
            }
            String detalle = "sin detalle";
            if (r.tieneDetalleAlimentos()) {
                detalle = "sí (ver botón)";
            }
            modeloHistorial.addRow(new Object[]{r.getFecha().toString(), String.format("%.1f", r.getPesoDia()),
                    String.format("%.0f", r.getCaloriasConsumidas()), r.obtenerBloqueSemana(), detalle, cumple});
        }
    }

    private void refrescarPlanTabla() {
        modeloPlan.setRowCount(0);
        PlanAlimenticio plan = gestorPlan.getPlanActivo(sistema.getUsuarioActivoObj());
        if (plan == null) {
            return;
        }
        agregarFilasPlan("desayuno", plan.getDesayuno());
        agregarFilasPlan("almuerzo", plan.getAlmuerzo());
        agregarFilasPlan("cena", plan.getCena());
        modeloPlan.addRow(new Object[]{"", "", "total", String.format("%.0f", plan.calcularTotalCalorias())});
    }

    private void agregarFilasPlan(String tiempo, ArrayList<PlanAlimenticio.ItemPlan> items) {
        for (PlanAlimenticio.ItemPlan item : items) {
            modeloPlan.addRow(new Object[]{tiempo, item.getAlimento().getNombre(),
                    String.format("%.1f", item.getPorciones()), String.format("%.0f", item.calcularCalorias())});
        }
    }

    private void refrescarReporteTabla(Reporte reporte) {
        modeloReporte.setRowCount(0);
        for (Reporte.FilaSemanal fila : reporte.obtenerFilasResumen()) {
            String anterior = "n/a";
            if (fila.tienePromedioAnterior()) {
                anterior = String.format("%.2f", fila.getPromedioAnterior());
            }
            modeloReporte.addRow(new Object[]{fila.getNumeroSemana(), String.format("%.2f", fila.getPromedioPeso()),
                    anterior, fila.getVariacionTexto(), fila.getRecomendacionCorta()});
        }
    }

    // lo llaman las ventanas de los modulos cada vez que guardan, ajustan o deshacen algo
    public void refrescarTodo() {
        refrescarLista();
        Usuario activo = sistema.getUsuarioActivoObj();
        if (activo != null && modeloUsuarios.contains(activo)) {
            listUsuarios.setSelectedValue(activo, true);
        }
        actualizarPanelPerfil(activo);
        refrescarHistorial();
        refrescarPlanTabla();
        graficoPeso.setUsuario(activo);
    }

    private void actualizarPanelPerfil(Usuario u) {
        if (u == null) {
            lblNombre.setText("-");
            lblEdad.setText("-");
            lblAltura.setText("-");
            lblPesoInicial.setText("-");
            lblPesoObjetivo.setText("-");
            lblCalorias.setText("-");
            barProgreso.setValue(0);
            barProgreso.setString("-");
            return;
        }
        lblNombre.setText(u.getNombre());
        lblEdad.setText(String.valueOf(u.getEdad()));
        lblAltura.setText(String.format("%.0f cm", u.getAltura()));
        lblPesoInicial.setText(String.format("%.1f kg", u.getPesoInicial()));
        lblPesoObjetivo.setText(String.format("%.1f kg", u.getPesoObjetivo()));
        lblCalorias.setText(String.format("%.0f kcal", u.getCaloriasActuales()));
        // avance = lo que ya bajo (o subio) frente a lo que tiene que bajar
        double total = Math.abs(u.getPesoInicial() - u.getPesoObjetivo());
        double ultimoPeso = u.getPesoInicial();
        if (u.getUltimoRegistro() != null) {
            ultimoPeso = u.getUltimoRegistro().getPesoDia();
        }
        double avance = Math.abs(u.getPesoInicial() - ultimoPeso);
        int porcentaje = 0;
        if (total > 0) {
            porcentaje = (int) Math.min(100, Math.round((avance / total) * 100));
        }
        barProgreso.setValue(porcentaje);
        barProgreso.setString(porcentaje + "%");
    }
}
