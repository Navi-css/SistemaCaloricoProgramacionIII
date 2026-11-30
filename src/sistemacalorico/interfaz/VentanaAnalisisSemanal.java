package sistemacalorico.interfaz;

import sistemacalorico.estructuras.ColaPrioridad;
import sistemacalorico.modelo.AgrupadorSemanal;
import sistemacalorico.modelo.Reporte;
import sistemacalorico.modelo.Usuario;
import sistemacalorico.negocio.Alerta;
import sistemacalorico.negocio.SistemaCalorico;
import sistemacalorico.negocio.ValidacionException;
import sistemacalorico.planificacion.PoliticaPlanificacion;
import sistemacalorico.planificacion.ResultadoPlanificacion;
import sistemacalorico.planificacion.Tarea;

import javax.swing.*;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.table.DefaultTableModel;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;

// modulo 5: analisis semanal y ajuste calorico, con las alertas y la planificacion del lote
// el diseño esta en VentanaAnalisisSemanal.form
public class VentanaAnalisisSemanal extends JDialog implements ActionListener, ListSelectionListener, ChangeListener {

    public static final int PESTANA_SEMANAS = 0;
    public static final int PESTANA_ALERTAS = 1;
    public static final int PESTANA_PLANIFICACION = 2;

    // componentes del .form
    private JPanel panelPrincipal;
    private JTabbedPane pestanas;
    // pestaña semanas
    private JLabel lblMeta;
    private JTable tablaSemanas;
    private GraficoSemanas graficoSemanas;
    private JSpinner spSemana;
    private JButton btnAnalizar;
    private JButton btnAjuste;
    private JButton btnDeshacer;
    private JTextArea txtAnalisis;
    // pestaña alertas
    private JLabel lblExplicacion;
    private JTable tablaAlertas;
    private JButton btnRegenerar;
    // pestaña planificacion
    private JLabel lblAvisoPlan;
    private JPanel panelPlanificacion;
    private JList<String> listCola;
    private JTable tablaLote;
    private JComboBox<PoliticaPlanificacion> cmbPolitica;
    private JSpinner spQuantum;
    private JButton btnComparar;
    private JButton btnProcesar;
    private JLabel lblPolitica;
    private JTable tablaComparacion;
    private PanelGantt panelGantt;
    private JTextArea txtLote;

    private InterfazMejorada principal;
    private SistemaCalorico sistema;
    private boolean esAdmin;
    private Usuario usuario;

    private DefaultTableModel modeloSemanas;
    private DefaultTableModel modeloAlertas;
    private DefaultListModel<String> modeloCola = new DefaultListModel<>();
    private DefaultTableModel modeloLote;
    private DefaultTableModel modeloComparacion;
    private Reporte reporteActual;
    private int semanaActual;

    public VentanaAnalisisSemanal(InterfazMejorada principal, SistemaCalorico sistema, boolean esAdmin, Usuario usuario, int pestanaInicial) {
        super(principal, "análisis semanal y seguimiento" + (usuario != null ? " - " + usuario.getNombre() : ""), true);
        this.principal = principal;
        this.sistema = sistema;
        this.esAdmin = esAdmin;
        this.usuario = usuario;

        setContentPane(panelPrincipal);

        // pestaña semanas
        modeloSemanas = new DefaultTableModel(new Object[]{"semana", "desde", "hasta", "registros", "prom. peso", "variación", "estado"}, 0);
        tablaSemanas.setModel(modeloSemanas);
        tablaSemanas.setDefaultEditor(Object.class, null);
        tablaSemanas.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        spSemana.setModel(new SpinnerNumberModel(1, -99, 999, 1));
        btnAjuste.setEnabled(false);

        // pestaña alertas
        modeloAlertas = new DefaultTableModel(new Object[]{"orden", "nivel", "usuario", "detalle"}, 0);
        tablaAlertas.setModel(modeloAlertas);
        tablaAlertas.setDefaultEditor(Object.class, null);
        tablaAlertas.getColumnModel().getColumn(0).setMaxWidth(60);
        tablaAlertas.getColumnModel().getColumn(1).setMaxWidth(90);
        tablaAlertas.getColumnModel().getColumn(2).setPreferredWidth(140);
        tablaAlertas.getColumnModel().getColumn(2).setMaxWidth(180);
        tablaAlertas.getColumnModel().getColumn(3).setPreferredWidth(700);
        String quien = "se muestran solo las tuyas.";
        if (esAdmin) {
            quien = "se muestran las de todos los usuarios.";
        }
        lblExplicacion.setText("las alertas salen de una cola de prioridad: primero las críticas y, a igual nivel, en el orden en que se generaron. " + quien);

        // pestaña planificacion
        listCola.setModel(modeloCola);
        modeloLote = new DefaultTableModel(new Object[]{"llegada", "usuario", "ráfaga", "prioridad"}, 0);
        tablaLote.setModel(modeloLote);
        tablaLote.setDefaultEditor(Object.class, null);
        modeloComparacion = new DefaultTableModel(new Object[]{"política", "espera prom.", "retorno prom.", "respuesta prom.", "cambios"}, 0);
        tablaComparacion.setModel(modeloComparacion);
        tablaComparacion.setDefaultEditor(Object.class, null);
        tablaComparacion.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        for (PoliticaPlanificacion p : PoliticaPlanificacion.values()) {
            cmbPolitica.addItem(p);
        }
        cmbPolitica.setSelectedItem(PoliticaPlanificacion.SJF);
        spQuantum.setModel(new SpinnerNumberModel(SistemaCalorico.QUANTUM_POR_DEFECTO, 1, 60, 1));

        // listeners
        tablaSemanas.getSelectionModel().addListSelectionListener(this);
        btnAnalizar.addActionListener(this);
        btnAjuste.addActionListener(this);
        btnDeshacer.addActionListener(this);
        btnRegenerar.addActionListener(this);

        if (usuario == null) {
            lblMeta.setText("selecciona primero un usuario en la ventana principal.");
            spSemana.setEnabled(false);
            btnAnalizar.setEnabled(false);
        }

        // la planificacion la hace solo el administrador porque procesa a todos los usuarios
        if (esAdmin) {
            lblAvisoPlan.setVisible(false);
            cmbPolitica.addActionListener(this);
            spQuantum.addChangeListener(this);
            btnComparar.addActionListener(this);
            btnProcesar.addActionListener(this);
            tablaComparacion.getSelectionModel().addListSelectionListener(this);
        } else {
            panelPlanificacion.setVisible(false);
            lblAvisoPlan.setText("la planificación por lotes la ejecuta el administrador, porque procesa los reportes de todos los usuarios.");
        }

        refrescarSemanas();
        refrescarAlertas();
        refrescarLote();
        pestanas.setSelectedIndex(Math.max(0, Math.min(pestanaInicial, 2)));
        setSize(1180, 760);
        setLocationRelativeTo(principal);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        Object origen = e.getSource();
        if (origen == btnAnalizar) {
            analizar((Integer) spSemana.getValue());
        } else if (origen == btnAjuste) {
            aplicarAjuste();
        } else if (origen == btnDeshacer) {
            txtAnalisis.setText(sistema.deshacer());
            refrescarSemanas();
            refrescarAlertas();
            refrescarLote();
            principal.refrescarTodo();
        } else if (origen == btnRegenerar) {
            refrescarAlertas();
        } else if (origen == btnComparar) {
            comparar();
        } else if (origen == btnProcesar) {
            procesar();
        } else if (origen == cmbPolitica) {
            vistaPrevia();
        }
    }

    @Override
    public void valueChanged(ListSelectionEvent e) {
        if (e.getValueIsAdjusting()) {
            return;
        }
        if (e.getSource() == tablaSemanas.getSelectionModel()) {
            semanaSeleccionada();
        } else if (e.getSource() == tablaComparacion.getSelectionModel()) {
            // al elegir una fila de la comparacion se cambia la politica
            int fila = tablaComparacion.getSelectedRow();
            if (fila >= 0) {
                cmbPolitica.setSelectedIndex(fila);
            }
        }
    }

    // cuando cambia el quantum se actualiza el diagrama
    @Override
    public void stateChanged(ChangeEvent e) {
        vistaPrevia();
    }

    // pestaña 1: semanas y ajuste

    private void refrescarSemanas() {
        if (usuario == null) {
            return;
        }
        modeloSemanas.setRowCount(0);
        ArrayList<AgrupadorSemanal.Semana> semanas = AgrupadorSemanal.agrupar(usuario.getRegistros());
        int numeroValida = 0;
        double promedioAnterior = 0;
        for (AgrupadorSemanal.Semana s : semanas) {
            String variacion = "-";
            Object numero = "-";
            String estado;
            if (s.esValida()) {
                numeroValida++;
                numero = numeroValida;
                if (promedioAnterior > 0) {
                    variacion = String.format("%.3f %%", (promedioAnterior - s.promedioPeso()) / promedioAnterior * 100);
                }
                promedioAnterior = s.promedioPeso();
                estado = "válida";
            } else {
                int faltan = AgrupadorSemanal.MIN_REGISTROS_SEMANA_VALIDA - s.registros.size();
                estado = "incompleta, faltan " + faltan;
            }
            String desde = s.registros.get(0).getFecha().toString();
            String hasta = s.registros.get(s.registros.size() - 1).getFecha().toString();
            modeloSemanas.addRow(new Object[]{numero, desde, hasta, s.registros.size(),
                    String.format("%.2f kg", s.promedioPeso()), variacion, estado});
        }
        graficoSemanas.setSemanas(semanas);
        lblMeta.setText(String.format("%s - meta actual %.0f kcal - %d semana(s) válida(s) de %d - %d registros",
                usuario.getNombre(), usuario.getCaloriasActuales(), numeroValida, semanas.size(), usuario.cantidadRegistros()));
    }

    private void semanaSeleccionada() {
        int fila = tablaSemanas.getSelectedRow();
        if (fila < 0) {
            return;
        }
        Object n = modeloSemanas.getValueAt(fila, 0);
        if (n instanceof Integer) {
            spSemana.setValue(n);
            analizar((Integer) n);
        } else {
            txtAnalisis.setText("esta semana tiene menos de " + AgrupadorSemanal.MIN_REGISTROS_SEMANA_VALIDA
                    + " registros, por eso no entra al análisis. sus datos se conservan y cuentan en el historial.");
            btnAjuste.setEnabled(false);
        }
    }

    private void analizar(int numeroSemana) {
        try {
            reporteActual = sistema.analizarSemana(usuario, numeroSemana);
            semanaActual = numeroSemana;
            txtAnalisis.setText(reporteActual.formatearAnalisisSemanal(numeroSemana, usuario.getCaloriasActuales()));
            txtAnalisis.setCaretPosition(0);
            // el boton de ajuste solo se activa si la recomendacion es reducir
            String recomendacion = reporteActual.getRecomendacion(numeroSemana, usuario.getCaloriasActuales());
            btnAjuste.setEnabled(recomendacion.startsWith("se recomienda reducir"));
        } catch (ValidacionException ex) {
            reporteActual = null;
            btnAjuste.setEnabled(false);
            txtAnalisis.setText("no se pudo analizar la semana " + numeroSemana + ".\nmotivo: " + ex.getMessage());
            JOptionPane.showMessageDialog(this, ex.getMessage(), "semana no disponible", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void aplicarAjuste() {
        if (reporteActual == null) {
            return;
        }
        double nuevas = usuario.getCaloriasActuales() * Reporte.FACTOR_REDUCCION_CALORICA;
        String pregunta = String.format("la semana %d bajó menos del 0,5 %%.%nla meta pasará de %.0f a %.0f kcal. puedes revertirlo con deshacer.%n¿aplicar el ajuste?",
                semanaActual, usuario.getCaloriasActuales(), nuevas);
        int r = JOptionPane.showConfirmDialog(this, pregunta, "confirmar ajuste calórico", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (r != JOptionPane.YES_OPTION) {
            return;
        }
        String salida = sistema.aplicarAjuste(usuario, reporteActual, semanaActual);
        txtAnalisis.append("\n" + salida + "\n");
        btnAjuste.setEnabled(false);
        refrescarSemanas();
        refrescarAlertas();
        refrescarLote();
        principal.refrescarTodo();
    }

    // pestaña 2: alertas

    private void refrescarAlertas() {
        modeloAlertas.setRowCount(0);
        ColaPrioridad<Alerta> cola;
        if (esAdmin || usuario == null) {
            cola = sistema.getGestorAlertas().generar(sistema.getUsuarios());
        } else {
            cola = sistema.getGestorAlertas().generar(usuario);
        }
        int orden = 1;
        for (Alerta a : cola.comoListaOrdenada()) {
            modeloAlertas.addRow(new Object[]{orden, a.getNivel().etiqueta, a.getUsuario().getNombre(), a.getMensaje()});
            orden++;
        }
        if (orden == 1) {
            modeloAlertas.addRow(new Object[]{"-", "-", "-", "no hay alertas pendientes."});
        }
    }

    // pestaña 3: planificacion del lote de reportes

    private void refrescarLote() {
        if (!esAdmin) {
            return;
        }
        modeloCola.clear();
        int i = 1;
        for (Usuario u : sistema.verSolicitudesPendientes()) {
            modeloCola.addElement(i + ". " + u.getNombre());
            i++;
        }
        if (modeloCola.isEmpty()) {
            modeloCola.addElement("sin solicitudes: el lote incluye a todos los usuarios");
        }
        modeloLote.setRowCount(0);
        for (Tarea t : sistema.construirTareas(sistema.usuariosDelLote(), null)) {
            modeloLote.addRow(new Object[]{t.getSecuencia() + 1, t.getDescripcion(), t.getRafaga(), t.getPrioridad()});
        }
        comparar();
    }

    private int quantum() {
        return (Integer) spQuantum.getValue();
    }

    // compara las cuatro politicas sobre el mismo lote sin ejecutarlo
    private void comparar() {
        try {
            ArrayList<ResultadoPlanificacion> resultados = sistema.compararPoliticas(quantum());
            modeloComparacion.setRowCount(0);
            for (ResultadoPlanificacion r : resultados) {
                String nombre = r.getPolitica().getEtiqueta();
                if (r.getPolitica() == PoliticaPlanificacion.ROUND_ROBIN) {
                    nombre += ", q = " + r.getQuantum();
                }
                modeloComparacion.addRow(new Object[]{nombre, String.format("%.1f", r.getEsperaPromedio()),
                        String.format("%.1f", r.getRetornoPromedio()), String.format("%.1f", r.getRespuestaPromedio()),
                        r.getCambiosDeContexto()});
            }
            vistaPrevia();
        } catch (IllegalArgumentException ex) {
            txtLote.setText("no se pudo comparar: " + ex.getMessage());
        }
    }

    // dibuja el gantt de la politica elegida
    private void vistaPrevia() {
        PoliticaPlanificacion p = (PoliticaPlanificacion) cmbPolitica.getSelectedItem();
        if (p == null) {
            return;
        }
        spQuantum.setEnabled(p == PoliticaPlanificacion.ROUND_ROBIN);
        lblPolitica.setText(p.getDescripcion());
        for (ResultadoPlanificacion r : sistema.compararPoliticas(quantum())) {
            if (r.getPolitica() == p) {
                panelGantt.setResultado(r);
            }
        }
    }

    private void procesar() {
        PoliticaPlanificacion p = (PoliticaPlanificacion) cmbPolitica.getSelectedItem();
        int pendientes = sistema.verSolicitudesPendientes().size();
        if (pendientes == 0) {
            pendientes = sistema.cantidadUsuarios();
        }
        String pregunta = String.format("se procesarán %d reporte(s) con la política %s.%nla cola de solicitudes quedará vacía.",
                pendientes, p.getEtiqueta());
        int r = JOptionPane.showConfirmDialog(this, pregunta, "procesar lote", JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (r != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            StringBuilder reportes = new StringBuilder();
            ResultadoPlanificacion resultado = sistema.procesarLote(p, quantum(), reportes);
            txtLote.setText(resultado.formatear() + "\nreportes generados en ese orden:\n\n" + reportes);
            txtLote.setCaretPosition(0);
            refrescarLote();
            panelGantt.setResultado(resultado);
            principal.refrescarTodo();
        } catch (IllegalArgumentException ex) {
            txtLote.setText("no se pudo procesar el lote: " + ex.getMessage());
            JOptionPane.showMessageDialog(this, ex.getMessage(), "planificación", JOptionPane.WARNING_MESSAGE);
        }
    }
}
