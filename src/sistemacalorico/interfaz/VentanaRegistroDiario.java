package sistemacalorico.interfaz;

import sistemacalorico.modelo.Alimento;
import sistemacalorico.modelo.PlanAlimenticio;
import sistemacalorico.modelo.RegistroDiario;
import sistemacalorico.modelo.Usuario;
import sistemacalorico.negocio.GestorPlan;
import sistemacalorico.negocio.SistemaCalorico;
import sistemacalorico.negocio.ValidacionException;

import javax.swing.*;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.event.TableModelEvent;
import javax.swing.event.TableModelListener;
import javax.swing.table.DefaultTableModel;
import java.awt.Color;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.time.LocalDate;
import java.util.ArrayList;

// modulo 4: registro diario y control de cumplimiento del plan
// el diseño esta en VentanaRegistroDiario.form
// el registro se guarda en el arbol avl del usuario, se apila en el historial para
// deshacer y el usuario entra a la cola de recalculo de reportes
public class VentanaRegistroDiario extends JDialog implements ActionListener, TableModelListener, ListSelectionListener {

    // componentes del .form
    private JPanel panelPrincipal;
    private JLabel lblSubtitulo;
    private JSpinner spFecha;
    private JTextField txtPeso;
    private JTable tablaPlan;
    private JButton btnMarcarTodo;
    private JComboBox<Alimento> cmbAlimento;
    private JSpinner spPorciones;
    private JButton btnAgregarCatalogo;
    private JTextField txtNombreLibre;
    private JTextField txtPorcionesLibre;
    private JTextField txtKcalLibre;
    private JButton btnAgregarLibre;
    private JList<Object> listExtras;
    private JButton btnQuitarExtra;
    private JLabel lblTotal;
    private JButton btnGuardar;
    private JButton btnDeshacer;
    private JButton btnCerrar;
    private JLabel lblArbol;
    private JTable tablaHistorial;
    private JTextArea txtResultado;

    private static final String[] TIEMPOS = {"desayuno", "almuerzo", "cena"};
    // columnas de la tabla del plan que se usan en el codigo
    private static final int COL_COMIO = 0;
    private static final int COL_PORC_REAL = 4;
    private static final int COL_KCAL = 5;

    private InterfazMejorada principal;
    private SistemaCalorico sistema;
    private GestorPlan gestorPlan;
    private Usuario usuario;

    private ArrayList<PlanAlimenticio.ItemPlan> itemsPlan = new ArrayList<>();
    private DefaultTableModel modeloPlan;
    private DefaultListModel<Object> modeloExtras = new DefaultListModel<>();
    private DefaultTableModel modeloHistorial;
    private boolean actualizandoTabla;      // para que el listener no se llame mientras se llena la tabla
    private boolean seleccionProgramatica;  // para no mostrar el detalle cuando la seleccion la hace el codigo

    public VentanaRegistroDiario(InterfazMejorada principal, SistemaCalorico sistema, GestorPlan gestorPlan, Usuario usuario) {
        super(principal, "registro diario - " + usuario.getNombre(), true);
        this.principal = principal;
        this.sistema = sistema;
        this.gestorPlan = gestorPlan;
        this.usuario = usuario;

        setContentPane(panelPrincipal);
        lblSubtitulo.setText(String.format("%s - meta diaria %.0f kcal - margen de cumplimiento de ±%.0f kcal",
                usuario.getNombre(), usuario.getCaloriasActuales(), RegistroDiario.ResultadoCumplimiento.TOLERANCIA_KCAL));

        Utilidades.configurarSpinnerFecha(spFecha, LocalDate.now());
        spPorciones.setModel(new SpinnerNumberModel(1.0, 0.5, 20.0, 0.5));
        txtPorcionesLibre.setText("1");

        // en la tabla del plan la primera columna es un check y solo se editan "comió" y "porciones reales"
        modeloPlan = new DefaultTableModel(new Object[]{"comió", "tiempo", "alimento", "porciones plan", "porciones reales", "kcal"}, 0) {
            @Override
            public Class<?> getColumnClass(int columna) {
                if (columna == COL_COMIO) {
                    return Boolean.class;
                }
                return String.class;
            }

            @Override
            public boolean isCellEditable(int fila, int columna) {
                return columna == COL_COMIO || columna == COL_PORC_REAL;
            }
        };
        modeloPlan.addTableModelListener(this);
        tablaPlan.setModel(modeloPlan);
        tablaPlan.getColumnModel().getColumn(COL_COMIO).setMaxWidth(60);

        for (Alimento a : gestorPlan.getCatalogo()) {
            cmbAlimento.addItem(a);
        }
        listExtras.setModel(modeloExtras);

        modeloHistorial = new DefaultTableModel(new Object[]{"fecha", "peso", "kcal", "detalle", "cumple"}, 0);
        tablaHistorial.setModel(modeloHistorial);
        tablaHistorial.setDefaultEditor(Object.class, null);
        tablaHistorial.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tablaHistorial.getSelectionModel().addListSelectionListener(this);

        btnMarcarTodo.addActionListener(this);
        btnAgregarCatalogo.addActionListener(this);
        btnAgregarLibre.addActionListener(this);
        btnQuitarExtra.addActionListener(this);
        btnGuardar.addActionListener(this);
        btnDeshacer.addActionListener(this);
        btnCerrar.addActionListener(this);
        getRootPane().setDefaultButton(btnGuardar);

        cargarPlan();
        refrescarHistorial();
        txtResultado.setText("completa la fecha, el peso y marca lo que comiste. el total se calcula solo.\n"
                + "al guardar se verifica el cumplimiento del plan y, si hay exceso, se proponen sustitutos.");
        setSize(1180, 760);
        setLocationRelativeTo(principal);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        Object origen = e.getSource();
        if (origen == btnMarcarTodo) {
            for (int r = 0; r < modeloPlan.getRowCount(); r++) {
                modeloPlan.setValueAt(Boolean.TRUE, r, COL_COMIO);
            }
        } else if (origen == btnAgregarCatalogo) {
            agregarDelCatalogo();
        } else if (origen == btnAgregarLibre) {
            agregarLibre();
        } else if (origen == btnQuitarExtra) {
            int i = listExtras.getSelectedIndex();
            if (i >= 0) {
                modeloExtras.remove(i);
                recalcularTotal();
            }
        } else if (origen == btnGuardar) {
            guardar();
        } else if (origen == btnDeshacer) {
            deshacer();
        } else if (origen == btnCerrar) {
            dispose();
        }
    }

    // cada vez que se marca un alimento o se cambian las porciones se recalcula el total
    @Override
    public void tableChanged(TableModelEvent e) {
        if (actualizandoTabla) {
            return;
        }
        int c = e.getColumn();
        if (c == COL_COMIO || c == COL_PORC_REAL || c == TableModelEvent.ALL_COLUMNS) {
            recalcularTotal();
        }
    }

    // al elegir un dia del historial se muestra su detalle
    @Override
    public void valueChanged(ListSelectionEvent e) {
        if (!e.getValueIsAdjusting()) {
            mostrarDetalleSeleccionado();
        }
    }

    private void cargarPlan() {
        actualizandoTabla = true;
        modeloPlan.setRowCount(0);
        itemsPlan.clear();
        PlanAlimenticio plan = usuario.getPlanAlimenticio();
        if (plan != null) {
            for (int t = 0; t < TIEMPOS.length; t++) {
                for (PlanAlimenticio.ItemPlan item : plan.obtenerLista(t)) {
                    itemsPlan.add(item);
                    String porciones = String.format("%.1f", item.getPorciones());
                    modeloPlan.addRow(new Object[]{Boolean.FALSE, TIEMPOS[t], item.getAlimento().getNombre(), porciones, porciones, "0"});
                }
            }
        }
        actualizandoTabla = false;
        recalcularTotal();
    }

    private void agregarDelCatalogo() {
        Alimento a = (Alimento) cmbAlimento.getSelectedItem();
        double porciones = ((Number) spPorciones.getValue()).doubleValue();
        modeloExtras.addElement(new RegistroDiario.ItemConsumido(a, porciones));
        recalcularTotal();
    }

    private void agregarLibre() {
        String nombre = txtNombreLibre.getText().trim();
        if (nombre.isEmpty()) {
            mostrarError("escribe el nombre del alimento libre.");
            return;
        }
        double porciones;
        double kcal;
        try {
            porciones = Utilidades.parsearDecimal(txtPorcionesLibre.getText());
            kcal = Utilidades.parsearDecimal(txtKcalLibre.getText());
        } catch (NumberFormatException ex) {
            mostrarError("las porciones y las calorías del alimento libre deben ser números.");
            return;
        }
        if (porciones <= 0 || kcal < 0) {
            mostrarError("las porciones deben ser mayores que cero y las calorías no pueden ser negativas.");
            return;
        }
        modeloExtras.addElement(new RegistroDiario.ExtraLibre(nombre, porciones, kcal));
        txtNombreLibre.setText("");
        txtKcalLibre.setText("");
        txtPorcionesLibre.setText("1");
        recalcularTotal();
    }

    // suma lo marcado del plan con sus porciones reales mas los extras y lo compara con la meta
    private void recalcularTotal() {
        double total = 0;
        boolean hayErrores = false;
        actualizandoTabla = true;
        for (int r = 0; r < modeloPlan.getRowCount(); r++) {
            String kcalTexto = "0";
            if (Boolean.TRUE.equals(modeloPlan.getValueAt(r, COL_COMIO))) {
                try {
                    double porciones = Utilidades.parsearDecimal(String.valueOf(modeloPlan.getValueAt(r, COL_PORC_REAL)));
                    double kcal = itemsPlan.get(r).getAlimento().getCaloriasPorPorcion() * porciones;
                    total += kcal;
                    kcalTexto = String.format("%.0f", kcal);
                } catch (NumberFormatException ex) {
                    kcalTexto = "revisar";
                    hayErrores = true;
                }
            }
            if (!kcalTexto.equals(modeloPlan.getValueAt(r, COL_KCAL))) {
                modeloPlan.setValueAt(kcalTexto, r, COL_KCAL);
            }
        }
        actualizandoTabla = false;
        for (int i = 0; i < modeloExtras.size(); i++) {
            Object o = modeloExtras.get(i);
            if (o instanceof RegistroDiario.ItemConsumido) {
                total += ((RegistroDiario.ItemConsumido) o).calcularCalorias();
            } else if (o instanceof RegistroDiario.ExtraLibre) {
                total += ((RegistroDiario.ExtraLibre) o).calcularCalorias();
            }
        }

        double meta = usuario.getCaloriasActuales();
        double diferencia = total - meta;
        String estado;
        Color color;
        if (Math.abs(diferencia) <= RegistroDiario.ResultadoCumplimiento.TOLERANCIA_KCAL) {
            estado = "dentro del margen";
            color = new Color(46, 125, 50);
        } else if (diferencia > 0) {
            estado = String.format("excede la meta en %.0f kcal", diferencia);
            color = new Color(198, 40, 40);
        } else {
            estado = String.format("faltan %.0f kcal para la meta", -diferencia);
            color = new Color(230, 120, 0);
        }
        String aviso = "";
        if (hayErrores) {
            aviso = " - hay porciones por revisar";
        }
        lblTotal.setText(String.format("total del día: %.0f kcal de %.0f kcal - %s%s", total, meta, estado, aviso));
        lblTotal.setForeground(color);
    }

    private void guardar() {
        LocalDate fecha;
        double peso;
        try {
            fecha = Utilidades.fechaDe(spFecha);
        } catch (IllegalArgumentException ex) {
            mostrarError("la fecha no es válida. usa el formato aaaa-mm-dd con un mes y un día reales.");
            return;
        }
        try {
            peso = Utilidades.parsearDecimal(txtPeso.getText());
        } catch (NumberFormatException ex) {
            mostrarError("escribe el peso del día como número, por ejemplo 72,5.");
            txtPeso.requestFocusInWindow();
            return;
        }

        // lo que se marco del plan
        ArrayList<RegistroDiario.ItemConsumido> delPlan = new ArrayList<>();
        for (int r = 0; r < modeloPlan.getRowCount(); r++) {
            if (!Boolean.TRUE.equals(modeloPlan.getValueAt(r, COL_COMIO))) {
                continue;
            }
            Alimento a = itemsPlan.get(r).getAlimento();
            try {
                double porciones = Utilidades.parsearDecimal(String.valueOf(modeloPlan.getValueAt(r, COL_PORC_REAL)));
                delPlan.add(new RegistroDiario.ItemConsumido(a, porciones));
            } catch (NumberFormatException ex) {
                mostrarError("las porciones reales de " + a.getNombre() + " deben ser un número.");
                return;
            }
        }
        // los extras se separan en los del catalogo y los libres
        ArrayList<RegistroDiario.ItemConsumido> extrasCatalogo = new ArrayList<>();
        ArrayList<RegistroDiario.ExtraLibre> extrasLibres = new ArrayList<>();
        for (int i = 0; i < modeloExtras.size(); i++) {
            Object o = modeloExtras.get(i);
            if (o instanceof RegistroDiario.ItemConsumido) {
                extrasCatalogo.add((RegistroDiario.ItemConsumido) o);
            } else {
                extrasLibres.add((RegistroDiario.ExtraLibre) o);
            }
        }

        try {
            RegistroDiario r = sistema.registrarDia(usuario, fecha, peso, delPlan, extrasCatalogo, extrasLibres);
            String texto = String.format("registro guardado: %s, %.1f kg, %.0f kcal.%n%n", r.getFecha(), r.getPesoDia(), r.getCaloriasConsumidas());
            texto += gestorPlan.formatearCumplimiento(usuario, r);
            texto += String.format("%nhistorial: %d registros en el árbol, altura %d. el usuario quedó en la cola de recálculo.",
                    usuario.cantidadRegistros(), usuario.alturaHistorial());
            txtResultado.setText(texto);
            txtResultado.setCaretPosition(0);
            limpiarFormulario(fecha.plusDays(1));
            refrescarHistorial();
            seleccionarFecha(r.getFecha());
            principal.refrescarTodo();
        } catch (ValidacionException ex) {
            txtResultado.setText("no se guardó el registro.\nmotivo: " + ex.getMessage());
            mostrarError(ex.getMessage());
        }
    }

    private void deshacer() {
        txtResultado.setText(sistema.deshacer());
        cargarPlan();
        refrescarHistorial();
        principal.refrescarTodo();
    }

    private void limpiarFormulario(LocalDate siguienteFecha) {
        txtPeso.setText("");
        modeloExtras.clear();
        Utilidades.fijarFecha(spFecha, siguienteFecha);
        actualizandoTabla = true;
        for (int r = 0; r < modeloPlan.getRowCount(); r++) {
            modeloPlan.setValueAt(Boolean.FALSE, r, COL_COMIO);
            modeloPlan.setValueAt(String.format("%.1f", itemsPlan.get(r).getPorciones()), r, COL_PORC_REAL);
        }
        actualizandoTabla = false;
        recalcularTotal();
    }

    private void refrescarHistorial() {
        modeloHistorial.setRowCount(0);
        for (RegistroDiario r : usuario.getRegistros()) {
            RegistroDiario.ResultadoCumplimiento rc = gestorPlan.verificarCumplimiento(usuario, r);
            String cumple;
            if (rc == null) {
                cumple = "n/d";
            } else if (rc.cumple()) {
                cumple = "sí";
            } else if (rc.seExcedio()) {
                cumple = String.format("no, exceso %.0f", rc.getExceso());
            } else {
                cumple = String.format("no, faltó %.0f", rc.getFaltante());
            }
            String detalle = "total";
            if (r.tieneDetalleAlimentos()) {
                detalle = "sí";
            }
            modeloHistorial.addRow(new Object[]{r.getFecha().toString(), String.format("%.1f", r.getPesoDia()),
                    String.format("%.0f", r.getCaloriasConsumidas()), detalle, cumple});
        }
        String primero = "-";
        String ultimo = "-";
        if (usuario.getPrimerRegistro() != null) {
            primero = usuario.getPrimerRegistro().getFecha().toString();
            ultimo = usuario.getUltimoRegistro().getFecha().toString();
        }
        lblArbol.setText(String.format("%d registros - altura del árbol %d - primero %s - último %s",
                usuario.cantidadRegistros(), usuario.alturaHistorial(), primero, ultimo));
    }

    private void seleccionarFecha(LocalDate fecha) {
        for (int r = 0; r < modeloHistorial.getRowCount(); r++) {
            if (fecha.toString().equals(modeloHistorial.getValueAt(r, 0))) {
                seleccionProgramatica = true;
                tablaHistorial.setRowSelectionInterval(r, r);
                seleccionProgramatica = false;
                tablaHistorial.scrollRectToVisible(tablaHistorial.getCellRect(r, 0, true));
                return;
            }
        }
    }

    // busca en el arbol el dia elegido y muestra su detalle y su cumplimiento
    private void mostrarDetalleSeleccionado() {
        int fila = tablaHistorial.getSelectedRow();
        if (fila < 0 || seleccionProgramatica) {
            return;
        }
        LocalDate fecha = LocalDate.parse(String.valueOf(modeloHistorial.getValueAt(fila, 0)));
        RegistroDiario r = usuario.buscarRegistro(fecha);
        if (r == null) {
            return;
        }
        txtResultado.setText(r.formatear() + "\n\n" + gestorPlan.formatearCumplimiento(usuario, r));
        txtResultado.setCaretPosition(0);
    }

    private void mostrarError(String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, "revisa los datos", JOptionPane.WARNING_MESSAGE);
    }
}
