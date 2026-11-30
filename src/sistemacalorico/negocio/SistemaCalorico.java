package sistemacalorico.negocio;

import sistemacalorico.estructuras.ArbolAVL;
import sistemacalorico.estructuras.Cola;
import sistemacalorico.modelo.AgrupadorSemanal;
import sistemacalorico.modelo.Alimento;
import sistemacalorico.modelo.NivelActividad;
import sistemacalorico.modelo.PlanAlimenticio;
import sistemacalorico.modelo.RegistroDiario;
import sistemacalorico.modelo.Reporte;
import sistemacalorico.modelo.Sexo;
import sistemacalorico.modelo.Usuario;
import sistemacalorico.modelo.ValidadorCedula;
import sistemacalorico.planificacion.Planificador;
import sistemacalorico.planificacion.PoliticaPlanificacion;
import sistemacalorico.planificacion.ResultadoPlanificacion;
import sistemacalorico.planificacion.Tarea;

import java.time.LocalDate;
import java.util.ArrayList;

// clase principal del negocio
// usuarios en un arbol avl por cedula, solicitudes de recalculo en una cola,
// historial para deshacer en una pila y alertas en una cola de prioridad
public class SistemaCalorico {

    private static final int EDAD_MINIMA = 10;
    private static final int EDAD_MAXIMA = 100;
    private static final double PESO_MINIMO = 30.0;
    private static final double PESO_MAXIMO = 250.0;
    private static final double ALTURA_MINIMA = 150.0;
    private static final double ALTURA_MAXIMA = 220.0;

    // quantum del round robin por defecto: una semana de registros
    public static final int QUANTUM_POR_DEFECTO = 7;

    // cuenta del administrador, puede ver a todos los usuarios
    public static final String CEDULA_ADMIN = "1710034065";
    public static final String CONTRASENA_ADMIN = "admin123";

    private ArbolAVL<String, Usuario> usuarios;
    private Usuario usuarioActivo;
    private Cola<Usuario> solicitudesRecalculo;
    private HistorialAcciones historial;
    private GestorAlertas gestorAlertas;

    public SistemaCalorico() {
        usuarios = new ArbolAVL<>();
        solicitudesRecalculo = new Cola<>();
        historial = new HistorialAcciones();
        gestorAlertas = new GestorAlertas();
    }

    // datos de ejemplo para probar el programa
    public void cargarDatosIniciales() {
        Usuario carlos = new Usuario("carlos mendoza", "0926687856", "carlos123", 85.0, 75.0, 175.0,
                LocalDate.of(1998, 3, 15), Sexo.M, NivelActividad.MODERADO);
        cargarSerie(carlos, new double[]{85.0, 84.8, 84.9, 84.7, 84.5, 84.6, 84.4, 84.2, 84.0, 83.9, 83.8, 83.7, 83.6, 83.5},
                new double[]{2050, 1980, 2030, 1970, 2000, 1920, 2010, 2000, 1960, 2020, 1980, 2000, 1950, 2010});

        Usuario laura = new Usuario("laura jimenez", "1713175071", "laura123", 68.0, 60.0, 162.0,
                LocalDate.of(2001, 2, 20), Sexo.F, NivelActividad.LIGERO);
        cargarSerie(laura, new double[]{68.0, 67.9, 67.8, 67.8, 67.7, 67.6, 67.5},
                new double[]{1600, 1580, 1620, 1590, 1610, 1580, 1600});

        Usuario andres = new Usuario("andres paredes", "1704567815", "andres123", 95.0, 80.0, 180.0,
                LocalDate.of(1990, 7, 11), Sexo.M, NivelActividad.SEDENTARIO);
        cargarSerie(andres, new double[]{95.0, 94.9, 94.9, 94.8, 94.7, 94.7, 94.6, 94.6, 94.5, 94.5,
                94.4, 94.4, 94.3, 94.3, 94.3, 94.2, 94.2, 94.2, 94.1, 94.1, 94.1}, null);

        Usuario maria = new Usuario("maria torres", "1710982347", "maria123", 58.0, 54.0, 160.0,
                LocalDate.of(1995, 9, 3), Sexo.F, NivelActividad.ACTIVO);
        cargarSerie(maria, new double[]{58.0, 57.9, 57.9}, null);

        Usuario sofia = new Usuario("sofia vega", "1723450910", "sofia123", 72.0, 42.0, 165.0,
                LocalDate.of(1988, 1, 25), Sexo.F, NivelActividad.LIGERO);
        cargarSerie(sofia, new double[]{72.0, 71.9, 71.8, 71.7, 71.6, 71.5, 71.4, 71.3, 71.2, 71.1}, null);

        // planes de ejemplo, maria se queda sin plan para probar la validacion
        carlos.setPlanAlimenticio(planDe(new String[][]{
                {"0", "huevo", "2"}, {"0", "pan", "2"}, {"0", "leche", "1"}, {"0", "platano", "1"},
                {"1", "arroz", "2"}, {"1", "pollo", "2"}, {"1", "ensalada", "2"},
                {"2", "pasta", "2"}, {"2", "carne", "2"}, {"2", "manzana", "2"}}));
        andres.setPlanAlimenticio(planDe(new String[][]{
                {"0", "huevo", "2"}, {"0", "pan", "2"}, {"0", "leche", "1"},
                {"1", "arroz", "2"}, {"1", "pollo", "2"}, {"1", "ensalada", "2"},
                {"2", "atun", "2"}, {"2", "pasta", "1.5"}, {"2", "manzana", "1"}, {"2", "ensalada", "2"}}));
        String[][] planLigero = {
                {"0", "huevo", "1"}, {"0", "pan", "1"}, {"0", "leche", "1"}, {"0", "platano", "1"},
                {"1", "arroz", "1.5"}, {"1", "pollo", "1.5"}, {"1", "ensalada", "2"},
                {"2", "atun", "1.5"}, {"2", "pasta", "1"}, {"2", "manzana", "1"}, {"2", "queso", "0.5"}};
        laura.setPlanAlimenticio(planDe(planLigero));
        sofia.setPlanAlimenticio(planDe(planLigero));

        Usuario[] todos = {carlos, laura, andres, maria, sofia};
        for (Usuario u : todos) {
            usuarios.insertar(u.getCedula(), u);
        }

        // solicitudes de recalculo pendientes en el orden en que llegaron
        Usuario[] ordenSolicitudes = {andres, carlos, sofia, laura, maria};
        for (Usuario u : ordenSolicitudes) {
            solicitarRecalculo(u);
        }

        usuarioActivo = carlos;
    }

    // arma un plan con filas {comida, alimento, porciones}
    private PlanAlimenticio planDe(String[][] filas) {
        ArrayList<Alimento> catalogo = Alimento.obtenerListaPredeterminada();
        PlanAlimenticio plan = new PlanAlimenticio();
        for (String[] f : filas) {
            for (Alimento a : catalogo) {
                if (a.getNombre().equals(f[1])) {
                    plan.agregarItem(Integer.parseInt(f[0]), a, Double.parseDouble(f[2]));
                    break;
                }
            }
        }
        return plan;
    }

    // registros desde el 1 de abril de 2026, uno por dia
    private void cargarSerie(Usuario u, double[] pesos, double[] calorias) {
        LocalDate inicio = LocalDate.of(2026, 4, 1);
        for (int i = 0; i < pesos.length; i++) {
            double kcal = u.getCaloriasActuales();
            if (calorias != null) {
                kcal = calorias[i];
            }
            u.agregarRegistro(new RegistroDiario(inicio.plusDays(i), pesos[i], kcal));
        }
    }

    // usuarios

    public String agregarUsuario(String nombre, String cedula, String contrasena, double pesoInicial, double pesoObjetivo,
                                 double altura, LocalDate fechaNacimiento, Sexo sexo, NivelActividad nivelActividad) {
        if (nombre == null || nombre.trim().isEmpty()) {
            return "error: el nombre no puede estar vacio.";
        }
        String errorCedula = ValidadorCedula.obtenerError(cedula);
        if (errorCedula != null) {
            return "error: " + errorCedula;
        }
        if (contrasena == null || contrasena.isEmpty()) {
            return "error: la contrasena no puede estar vacia.";
        }
        if (cedula.trim().equals(CEDULA_ADMIN)) {
            return "error: esa cedula esta reservada para la cuenta de administrador.";
        }
        if (usuarios.contiene(cedula.trim())) {
            return "error: ya existe un usuario con la cedula " + cedula.trim() + ".";
        }
        if (pesoInicial < PESO_MINIMO || pesoInicial > PESO_MAXIMO) {
            return "el peso inicial de " + pesoInicial + " kg esta fuera del rango permitido de "
                    + (int) PESO_MINIMO + " a " + (int) PESO_MAXIMO + " kg.";
        }
        if (pesoObjetivo < PESO_MINIMO || pesoObjetivo > PESO_MAXIMO) {
            return "el peso objetivo de " + pesoObjetivo + " kg esta fuera del rango permitido de "
                    + (int) PESO_MINIMO + " a " + (int) PESO_MAXIMO + " kg.";
        }
        if (altura < ALTURA_MINIMA || altura > ALTURA_MAXIMA) {
            return "la altura de " + altura + " cm esta fuera del rango permitido de "
                    + (int) ALTURA_MINIMA + " a " + (int) ALTURA_MAXIMA + " cm.";
        }
        int edad = Usuario.calcularEdad(fechaNacimiento);
        if (edad < EDAD_MINIMA || edad > EDAD_MAXIMA) {
            return "la edad calculada de " + edad + " anos esta fuera del rango permitido de "
                    + EDAD_MINIMA + " a " + EDAD_MAXIMA + ".";
        }
        final Usuario nuevo = new Usuario(nombre, cedula.trim(), contrasena, pesoInicial, pesoObjetivo, altura,
                fechaNacimiento, sexo, nivelActividad);
        usuarios.insertar(nuevo.getCedula(), nuevo);
        historial.registrar("alta del usuario " + nuevo.getNombre(), new Runnable() {
            @Override
            public void run() {
                usuarios.eliminar(nuevo.getCedula());
                if (usuarioActivo == nuevo) {
                    usuarioActivo = null;
                }
            }
        });
        String resultado = "perfil registrado correctamente.";
        String alertaImc = evaluarRealismoImcObjetivo(nuevo);
        if (alertaImc != null) {
            resultado += "\n" + alertaImc;
        }
        return resultado;
    }

    // avisa si el peso objetivo da un imc que no es saludable
    private String evaluarRealismoImcObjetivo(Usuario u) {
        double imc = u.calcularImcObjetivo();
        if (imc < 16.0 || imc >= 35.0) {
            return String.format(
                    "advertencia: el peso objetivo de %.1f kg implica un imc de %.1f, %s, lo cual podria no ser saludable. "
                            + "se recomienda consultar con un profesional de la salud antes de continuar.",
                    u.getPesoObjetivo(), imc, Usuario.clasificarImc(imc));
        }
        return null;
    }

    public Usuario buscarUsuarioPorCedula(String cedula) {
        if (cedula == null) {
            return null;
        }
        return usuarios.buscar(cedula.trim());
    }

    // resultado del inicio de sesion
    public static class ResultadoLogin {
        public Usuario usuario; // null si es el administrador
        public boolean esAdmin;

        public ResultadoLogin(Usuario usuario, boolean esAdmin) {
            this.usuario = usuario;
            this.esAdmin = esAdmin;
        }
    }

    // devuelve null si la cedula o la contrasena estan mal
    public ResultadoLogin autenticar(String cedula, String contrasena) {
        if (cedula == null || contrasena == null) {
            return null;
        }
        String c = cedula.trim();
        if (c.equals(CEDULA_ADMIN) && contrasena.equals(CONTRASENA_ADMIN)) {
            return new ResultadoLogin(null, true);
        }
        Usuario u = usuarios.buscar(c);
        if (u != null && u.verificarContrasena(contrasena)) {
            return new ResultadoLogin(u, false);
        }
        return null;
    }

    public String actualizarUsuario(final Usuario u, double pesoObjetivo, NivelActividad nivelActividad) {
        if (pesoObjetivo < PESO_MINIMO || pesoObjetivo > PESO_MAXIMO) {
            return "el peso objetivo de " + pesoObjetivo + " kg esta fuera del rango permitido de "
                    + (int) PESO_MINIMO + " a " + (int) PESO_MAXIMO + " kg.";
        }
        // se guardan los valores de antes para poder deshacer
        final double objAnterior = u.getPesoObjetivo();
        final NivelActividad nivelAnterior = u.getNivelActividad();
        final double mantAnterior = u.getCaloriasMantenimiento();
        final double actAnterior = u.getCaloriasActuales();
        u.setPesoObjetivo(pesoObjetivo);
        u.setNivelActividad(nivelActividad);
        historial.registrar("actualizacion del perfil de " + u.getNombre(), new Runnable() {
            @Override
            public void run() {
                u.restaurarObjetivo(objAnterior, nivelAnterior, mantAnterior, actAnterior);
            }
        });
        solicitarRecalculo(u);
        String resultado = String.format("perfil actualizado correctamente.%nnuevas calorias de mantenimiento: %.0f kcal | actuales: %.0f kcal",
                u.getCaloriasMantenimiento(), u.getCaloriasActuales());
        String alertaImc = evaluarRealismoImcObjetivo(u);
        if (alertaImc != null) {
            resultado += "\n" + alertaImc;
        }
        return resultado;
    }

    public String eliminarUsuario(final Usuario u) {
        Usuario quitado = usuarios.eliminar(u.getCedula());
        if (quitado == null) {
            return "el usuario ya no existe en el sistema.";
        }
        final boolean eraActivo = usuarioActivo == u;
        if (eraActivo) {
            usuarioActivo = usuarios.minimo();
        }
        historial.registrar("eliminacion del usuario " + u.getNombre(), new Runnable() {
            @Override
            public void run() {
                usuarios.insertar(u.getCedula(), u);
                if (eraActivo) {
                    usuarioActivo = u;
                }
            }
        });
        return "usuario " + u.getNombre() + " eliminado correctamente.";
    }

    // modulo 4: registro diario

    // el dia 1 se registra solo cuando se le crea el primer plan al usuario
    public void registrarPrimerDia(final Usuario u) {
        final RegistroDiario r = new RegistroDiario(LocalDate.now(), u.getPesoInicial(), u.getCaloriasActuales());
        if (u.agregarRegistro(r)) {
            historial.registrar("registro automatico del dia 1 de " + u.getNombre(), new Runnable() {
                @Override
                public void run() {
                    u.eliminarRegistro(r.getFecha());
                }
            });
            solicitarRecalculo(u);
        }
    }

    // reglas para aceptar un registro nuevo
    public void validarNuevoRegistro(Usuario u, LocalDate fecha, double pesoDia) throws ValidacionException {
        if (u == null) {
            throw new ValidacionException("no hay un usuario seleccionado.");
        }
        if (fecha == null) {
            throw new ValidacionException("la fecha del registro es obligatoria.");
        }
        if (!u.tienePlanAlimenticio()) {
            throw new ValidacionException(u.getNombre() + " todavía no tiene un plan alimenticio asignado. "
                    + "crea su plan primero: el primer día de seguimiento se registra automáticamente.");
        }
        if (fecha.isBefore(u.getFechaNacimiento())) {
            throw new ValidacionException("la fecha del registro " + fecha + " no puede ser anterior a la fecha de nacimiento del usuario, "
                    + u.getFechaNacimiento() + ".");
        }
        if (fecha.isBefore(LocalDate.now())) {
            throw new ValidacionException("la fecha del registro " + fecha + " no puede ser anterior a hoy, "
                    + LocalDate.now() + ". solo se permiten registros de hoy o de fechas futuras.");
        }
        RegistroDiario primero = u.getPrimerRegistro();
        if (primero != null && fecha.isBefore(primero.getFecha())) {
            throw new ValidacionException("la fecha del registro " + fecha + " no puede ser anterior al primer día de seguimiento del usuario, "
                    + primero.getFecha() + ".");
        }
        if (u.tieneRegistroEn(fecha)) {
            throw new ValidacionException("ya existe un registro para la fecha " + fecha + ".");
        }
        if (Double.isNaN(pesoDia) || pesoDia < PESO_MINIMO || pesoDia > PESO_MAXIMO) {
            throw new ValidacionException("el peso del día, " + pesoDia + " kg, está fuera del rango permitido de "
                    + (int) PESO_MINIMO + " a " + (int) PESO_MAXIMO + " kg.");
        }
    }

    // registra un dia con el detalle de lo que se comio
    public RegistroDiario registrarDia(Usuario u, LocalDate fecha, double pesoDia,
                                       ArrayList<RegistroDiario.ItemConsumido> itemsDelPlanConsumidos,
                                       ArrayList<RegistroDiario.ItemConsumido> itemsExtra,
                                       ArrayList<RegistroDiario.ExtraLibre> extrasLibres) throws ValidacionException {
        validarNuevoRegistro(u, fecha, pesoDia);
        if (itemsDelPlanConsumidos.isEmpty() && itemsExtra.isEmpty() && extrasLibres.isEmpty()) {
            throw new ValidacionException("marca al menos un alimento del plan o agrega un extra: un día sin consumo no se puede evaluar.");
        }
        for (RegistroDiario.ItemConsumido it : itemsDelPlanConsumidos) {
            if (it.getPorciones() <= 0) {
                throw new ValidacionException("las porciones de " + it.getAlimento().getNombre() + " deben ser mayores que cero.");
            }
        }
        for (RegistroDiario.ItemConsumido it : itemsExtra) {
            if (it.getPorciones() <= 0) {
                throw new ValidacionException("las porciones de " + it.getAlimento().getNombre() + " deben ser mayores que cero.");
            }
        }
        for (RegistroDiario.ExtraLibre ex : extrasLibres) {
            if (ex.getNombre() == null || ex.getNombre().trim().isEmpty()) {
                throw new ValidacionException("el alimento libre necesita un nombre.");
            }
            if (ex.getPorciones() <= 0 || ex.getCaloriasPorPorcion() < 0) {
                throw new ValidacionException("el alimento libre " + ex.getNombre() + " tiene porciones o calorías inválidas.");
            }
        }
        RegistroDiario r = new RegistroDiario(fecha, pesoDia, itemsDelPlanConsumidos, itemsExtra, extrasLibres);
        guardarRegistro(u, r);
        return r;
    }

    // registro sencillo solo con el total de calorias
    public String registrarDiario(Usuario u, LocalDate fecha, double pesoDia, double calorias) {
        try {
            validarNuevoRegistro(u, fecha, pesoDia);
            if (calorias < 0) {
                throw new ValidacionException("las calorias no pueden ser negativas.");
            }
        } catch (ValidacionException e) {
            return "error: " + e.getMessage();
        }
        guardarRegistro(u, new RegistroDiario(fecha, pesoDia, calorias));
        return "registro del dia guardado exitosamente.";
    }

    public String registrarDiarioConDetalle(Usuario u, LocalDate fecha, double pesoDia,
                                            ArrayList<RegistroDiario.ItemConsumido> itemsDelPlanConsumidos,
                                            ArrayList<RegistroDiario.ItemConsumido> itemsExtra,
                                            ArrayList<RegistroDiario.ExtraLibre> extrasLibres) {
        try {
            registrarDia(u, fecha, pesoDia, itemsDelPlanConsumidos, itemsExtra, extrasLibres);
            return "registro del dia guardado exitosamente, con el detalle de alimentos consumidos.";
        } catch (ValidacionException e) {
            return "error: " + e.getMessage();
        }
    }

    private void guardarRegistro(final Usuario u, final RegistroDiario r) {
        u.agregarRegistro(r);
        historial.registrar("registro del " + r.getFecha() + " de " + u.getNombre(), new Runnable() {
            @Override
            public void run() {
                u.eliminarRegistro(r.getFecha());
            }
        });
        solicitarRecalculo(u);
    }

    // modulo 5: analisis semanal y ajuste

    public int contarSemanasValidas(Usuario u) {
        return AgrupadorSemanal.semanasValidas(u.getRegistros()).size();
    }

    // analisis de la semana valida numero numeroSemana
    public Reporte analizarSemana(Usuario u, int numeroSemana) throws ValidacionException {
        if (u == null) {
            throw new ValidacionException("no hay un usuario seleccionado.");
        }
        ArrayList<AgrupadorSemanal.Semana> validas = AgrupadorSemanal.semanasValidas(u.getRegistros());
        if (validas.isEmpty()) {
            throw new ValidacionException(u.getNombre() + " todavía no tiene ninguna semana con al menos "
                    + AgrupadorSemanal.MIN_REGISTROS_SEMANA_VALIDA + " registros.");
        }
        if (numeroSemana < 1 || numeroSemana > validas.size()) {
            throw new ValidacionException("la semana " + numeroSemana + " no existe. " + u.getNombre()
                    + " tiene " + validas.size() + " semana(s) válida(s).");
        }
        AgrupadorSemanal.Semana semana = validas.get(numeroSemana - 1);
        double promedioAnterior = 0;
        if (numeroSemana > 1) {
            promedioAnterior = validas.get(numeroSemana - 2).promedioPeso();
        }
        Reporte reporte = new Reporte(u);
        reporte.agregarGrupo(numeroSemana, semana.registros, promedioAnterior);
        return reporte;
    }

    // igual que analizarSemana pero devuelve null en vez de lanzar la excepcion
    public Reporte calcularAnalisisSemanal(Usuario u, int numeroSemana) {
        try {
            return analizarSemana(u, numeroSemana);
        } catch (ValidacionException e) {
            return null;
        }
    }

    // si la semana bajo menos del 0,5 % se reducen las calorias un 5 %
    public String aplicarAjuste(final Usuario u, Reporte reporte, int numeroSemana) {
        double promedioActual = reporte.getPromedioPeso(numeroSemana);
        double promedioAnterior = reporte.getPromedioAnterior(numeroSemana);

        if (promedioAnterior <= 0) {
            return "no hay semana anterior para comparar.\nmanten tus calorias actuales: "
                    + String.format("%.0f", u.getCaloriasActuales()) + " kcal.";
        }

        double variacion = (promedioAnterior - promedioActual) / promedioAnterior;
        if (variacion >= Reporte.UMBRAL_VARIACION_SEMANAL) {
            return "vas bien. manten tus calorias actuales: "
                    + String.format("%.0f", u.getCaloriasActuales()) + " kcal.";
        }

        final double anteriores = u.getCaloriasActuales();
        u.setCaloriasActuales(anteriores * Reporte.FACTOR_REDUCCION_CALORICA);
        historial.registrar("ajuste calorico de " + u.getNombre(), new Runnable() {
            @Override
            public void run() {
                u.setCaloriasActuales(anteriores);
            }
        });
        solicitarRecalculo(u);
        return "se recomienda reducir tus calorias diarias a "
                + String.format("%.0f", u.getCaloriasActuales()) + " kcal, un 5 % menos.\ncalorias actualizadas correctamente en el perfil.";
    }

    // reporte con las primeras numSemanas semanas validas
    public Reporte generarReporte(Usuario u, int numSemanas) {
        Reporte reporte = new Reporte(u);
        double promedioAnterior = 0;
        int n = 0;
        for (AgrupadorSemanal.Semana s : AgrupadorSemanal.semanasValidas(u.getRegistros())) {
            if (n >= numSemanas) {
                break;
            }
            n++;
            reporte.agregarGrupo(n, s.registros, promedioAnterior);
            promedioAnterior = s.promedioPeso();
        }
        return reporte;
    }

    // cola de solicitudes y planificacion del lote

    // pone al usuario en la cola si todavia no esta
    public void solicitarRecalculo(Usuario u) {
        if (!solicitudesRecalculo.contiene(u)) {
            solicitudesRecalculo.encolar(u);
        }
    }

    public ArrayList<Usuario> verSolicitudesPendientes() {
        return solicitudesRecalculo.comoLista();
    }

    // una tarea por usuario, todas llegan en 0 y la secuencia guarda el orden de la cola
    // rafaga = registros del usuario, prioridad = su alerta mas grave
    public ArrayList<Tarea> construirTareas(ArrayList<Usuario> enOrden, final StringBuilder salida) {
        ArrayList<Tarea> tareas = new ArrayList<>();
        int seq = 0;
        for (final Usuario u : enOrden) {
            int rafaga = Math.max(1, u.cantidadRegistros());
            int prioridad = gestorAlertas.prioridadDe(u);
            Runnable accion = null;
            if (salida != null) {
                accion = new Runnable() {
                    @Override
                    public void run() {
                        salida.append(generarReporte(u, Integer.MAX_VALUE).formatearReporte());
                    }
                };
            }
            tareas.add(new Tarea(u.getCedula(), u.getNombre(), 0, rafaga, prioridad, seq, accion));
            seq++;
        }
        return tareas;
    }

    // si no hay solicitudes el lote incluye a todos los usuarios
    public ArrayList<Usuario> usuariosDelLote() {
        ArrayList<Usuario> pendientes = solicitudesRecalculo.comoLista();
        if (pendientes.isEmpty()) {
            return usuarios.enOrden();
        }
        return pendientes;
    }

    // compara las cuatro politicas sin ejecutar el lote
    public ArrayList<ResultadoPlanificacion> compararPoliticas(int quantum) {
        ArrayList<Tarea> tareas = construirTareas(usuariosDelLote(), null);
        ArrayList<ResultadoPlanificacion> resultados = new ArrayList<>();
        for (PoliticaPlanificacion p : PoliticaPlanificacion.values()) {
            resultados.add(Planificador.simular(tareas, p, quantum));
        }
        return resultados;
    }

    public static String formatearComparacion(ArrayList<ResultadoPlanificacion> resultados) {
        StringBuilder sb = new StringBuilder("comparacion de politicas sobre el mismo lote:\n");
        sb.append(String.format("%-12s %10s %10s %10s %10s%n", "politica", "espera", "retorno", "respuesta", "cambios"));
        for (ResultadoPlanificacion r : resultados) {
            sb.append(String.format("%-12s %10.2f %10.2f %10.2f %10d%n", r.getPolitica().getEtiqueta(),
                    r.getEsperaPromedio(), r.getRetornoPromedio(), r.getRespuestaPromedio(), r.getCambiosDeContexto()));
        }
        return sb.toString();
    }

    // procesa el lote con la politica elegida y vacia la cola de solicitudes
    public ResultadoPlanificacion procesarLote(PoliticaPlanificacion politica, int quantum, StringBuilder reportes) {
        ArrayList<Usuario> lote = usuariosDelLote();
        ArrayList<Tarea> tareas = construirTareas(lote, reportes);
        ResultadoPlanificacion r = Planificador.ejecutar(tareas, politica, quantum);
        while (!solicitudesRecalculo.estaVacia()) {
            solicitudesRecalculo.desencolar();
        }
        return r;
    }

    public String procesarLote(PoliticaPlanificacion politica, int quantum) {
        StringBuilder reportes = new StringBuilder();
        ResultadoPlanificacion r = procesarLote(politica, quantum, reportes);
        return r.formatear() + "\n" + reportes;
    }

    // alertas, historial y getters

    public String formatearAlertas(Usuario soloEste) {
        if (soloEste == null) {
            return gestorAlertas.formatear(gestorAlertas.generar(usuarios.enOrden()));
        }
        return gestorAlertas.formatear(gestorAlertas.generar(soloEste));
    }

    public GestorAlertas getGestorAlertas() {
        return gestorAlertas;
    }

    public HistorialAcciones getHistorial() {
        return historial;
    }

    public String deshacer() {
        return historial.deshacerUltima();
    }

    public String mostrarUsuarios() {
        ArrayList<Usuario> lista = usuarios.enOrden();
        if (lista.isEmpty()) {
            return "no hay usuarios registrados.";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lista.size(); i++) {
            sb.append(String.format("%2d. ", i + 1)).append(lista.get(i)).append("\n");
        }
        return sb.toString();
    }

    // usuarios ordenados por cedula
    public ArrayList<Usuario> getUsuarios() {
        return usuarios.enOrden();
    }

    public int cantidadUsuarios() {
        return usuarios.tamanio();
    }

    public int alturaIndiceUsuarios() {
        return usuarios.altura();
    }

    public Usuario getUsuarioActivoObj() {
        return usuarioActivo;
    }

    public void setUsuarioActivo(Usuario u) {
        this.usuarioActivo = u;
    }

    // el indice es la posicion en getUsuarios(), igual que en la lista de la ventana
    public void setUsuarioActivo(int indice) {
        ArrayList<Usuario> lista = usuarios.enOrden();
        if (indice >= 0 && indice < lista.size()) {
            usuarioActivo = lista.get(indice);
        } else {
            usuarioActivo = null;
        }
    }
}
