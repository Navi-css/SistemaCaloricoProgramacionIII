package sistemacalorico.modelo;

import sistemacalorico.estructuras.ArbolAVL;

import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;

// usuario del sistema con sus datos, su meta calorica y su historial
public class Usuario {

    private static final double DEFICIT_CALORICO = 500.0;
    private static final double SUPERAVIT_CALORICO = 500.0;
    private static final double CALORIAS_MINIMAS = 1200.0;
    private static final double MARGEN_MANTENER_PESO_KG = 1.0;
    private static final double ALTURA_REFERENCIA_CM = 170.0;
    private static final double AJUSTE_POR_CM_ALTURA = 0.003;
    // datos de la formula de devine para el peso ideal
    private static final double ALTURA_BASE_DEVINE_CM = 152.4;
    private static final double DEVINE_BASE_M = 50.0;
    private static final double DEVINE_BASE_F = 45.5;
    private static final double DEVINE_FACTOR_CM = 0.906;

    private String nombre;
    private String cedula;
    private String contrasena;
    private double pesoInicial;
    private double pesoObjetivo;
    private double altura; // en cm
    private LocalDate fechaNacimiento;
    private int edad;
    private Sexo sexo;
    private NivelActividad nivelActividad;
    private double caloriasMantenimiento;
    private double caloriasActuales;
    // historial en un arbol avl por fecha, asi sale ordenado y no se repiten dias
    private ArbolAVL<LocalDate, RegistroDiario> registros;
    private PlanAlimenticio planAlimenticio; // null hasta que se le cree uno

    public Usuario(String nombre, String cedula, String contrasena, double pesoInicial, double pesoObjetivo,
                   double altura, LocalDate fechaNacimiento, Sexo sexo, NivelActividad nivelActividad) {
        this.nombre = nombre;
        this.cedula = cedula;
        this.contrasena = contrasena;
        this.pesoInicial = pesoInicial;
        this.pesoObjetivo = pesoObjetivo;
        this.altura = altura;
        this.fechaNacimiento = fechaNacimiento;
        this.sexo = sexo;
        this.nivelActividad = nivelActividad;
        this.registros = new ArbolAVL<>();
        this.planAlimenticio = null;
        this.edad = calcularEdad(fechaNacimiento);
        this.caloriasMantenimiento = calcularCalorias();
        this.caloriasActuales = calcularCaloriasSegunObjetivo();
    }

    // bajar de peso: mantenimiento - 500, subir: mantenimiento + 500,
    // mantener (diferencia menor a 1 kg): se queda en mantenimiento
    private double calcularCaloriasSegunObjetivo() {
        double diferencia = pesoObjetivo - pesoInicial;
        double resultado;
        if (Math.abs(diferencia) < MARGEN_MANTENER_PESO_KG) {
            resultado = caloriasMantenimiento;
        } else if (diferencia > 0) {
            resultado = caloriasMantenimiento + SUPERAVIT_CALORICO;
        } else {
            resultado = caloriasMantenimiento - DEFICIT_CALORICO;
        }
        return Math.max(resultado, CALORIAS_MINIMAS);
    }

    // edad con la fecha de hoy
    public static int calcularEdad(LocalDate fechaNacimiento) {
        return Period.between(fechaNacimiento, LocalDate.now()).getYears();
    }

    // peso ideal con la formula de devine
    public double calcularPesoIdeal() {
        double alturaSobreBase = altura - ALTURA_BASE_DEVINE_CM;
        double base = DEVINE_BASE_F;
        if (sexo == Sexo.M) {
            base = DEVINE_BASE_M;
        }
        double pesoIdeal = base + DEVINE_FACTOR_CM * alturaSobreBase;
        return Math.round(pesoIdeal * 10.0) / 10.0;
    }

    // imc que tendria si llega a su peso objetivo
    public double calcularImcObjetivo() {
        double alturaM = altura / 100.0;
        return pesoObjetivo / (alturaM * alturaM);
    }

    // clasificacion del imc segun la oms
    public static String clasificarImc(double imc) {
        if (imc < 16.0) {
            return "delgadez severa";
        }
        if (imc < 17.0) {
            return "delgadez moderada";
        }
        if (imc < 18.5) {
            return "bajo peso";
        }
        if (imc < 25.0) {
            return "peso normal";
        }
        if (imc < 30.0) {
            return "sobrepeso";
        }
        if (imc < 35.0) {
            return "obesidad grado 1";
        }
        if (imc < 40.0) {
            return "obesidad grado 2";
        }
        return "obesidad grado 3";
    }

    // calorias de referencia segun edad, sexo y altura (valores oms/fao)
    public double calcularCaloriasIdeales() {
        double base;
        boolean hombre = sexo == Sexo.M;
        if (edad < 18) {
            base = hombre ? 2200 : 1900;
        } else if (edad <= 30) {
            base = hombre ? 2500 : 2000;
        } else if (edad <= 50) {
            base = hombre ? 2400 : 1900;
        } else if (edad <= 65) {
            base = hombre ? 2200 : 1800;
        } else {
            base = hombre ? 2000 : 1600;
        }
        double ajuste = 1.0 + (altura - ALTURA_REFERENCIA_CM) * AJUSTE_POR_CM_ALTURA;
        return Math.round(base * ajuste * 10.0) / 10.0;
    }

    // calorias de mantenimiento con harris-benedict revisada
    public double calcularCalorias() {
        double bmr;
        if (sexo == Sexo.M) {
            bmr = 88.362 + (13.397 * pesoInicial) + (4.799 * altura) - (5.677 * edad);
        } else {
            bmr = 447.593 + (9.247 * pesoInicial) + (3.098 * altura) - (4.330 * edad);
        }
        return Math.round(bmr * nivelActividad.getFactor() * 10.0) / 10.0;
    }

    // devuelve false si ya habia un registro con esa fecha
    public boolean agregarRegistro(RegistroDiario registro) {
        return registros.insertar(registro.getFecha(), registro);
    }

    public RegistroDiario eliminarRegistro(LocalDate fecha) {
        return registros.eliminar(fecha);
    }

    public RegistroDiario buscarRegistro(LocalDate fecha) {
        return registros.buscar(fecha);
    }

    public boolean tieneRegistroEn(LocalDate fecha) {
        return registros.contiene(fecha);
    }

    public RegistroDiario getPrimerRegistro() {
        return registros.minimo();
    }

    public RegistroDiario getUltimoRegistro() {
        return registros.maximo();
    }

    public int cantidadRegistros() {
        return registros.tamanio();
    }

    public int alturaHistorial() {
        return registros.altura();
    }

    // registros entre dos fechas en orden
    public ArrayList<RegistroDiario> registrosEntre(LocalDate desde, LocalDate hasta) {
        return registros.rango(desde, hasta);
    }

    public String formatearPerfil() {
        StringBuilder sb = new StringBuilder();
        sb.append("perfil de usuario\n");
        sb.append("nombre            : ").append(nombre).append("\n");
        sb.append(String.format("peso inicial      : %.1f kg%n", pesoInicial));
        sb.append(String.format("peso objetivo     : %.1f kg%n", pesoObjetivo));
        sb.append(String.format("altura            : %.0f cm%n", altura));
        sb.append("fecha nacimiento  : ").append(fechaNacimiento).append("\n");
        sb.append("edad calculada    : ").append(edad).append(" anos\n");
        sb.append("sexo              : ").append(sexo.getEtiqueta()).append("\n");
        sb.append("nivel actividad   : ").append(nivelActividad.getEtiqueta()).append("\n");
        sb.append(String.format("cal. mantenimiento: %.0f kcal/dia%n", caloriasMantenimiento));
        sb.append(String.format("cal. actuales     : %.0f kcal/dia%n", caloriasActuales));
        sb.append("registros diarios : ").append(registros.tamanio()).append("\n");
        sb.append("datos de referencia:\n");
        sb.append(String.format("peso ideal aprox. : %.1f kg%n", calcularPesoIdeal()));
        sb.append(String.format("cal. ideales ref. : %.0f kcal/dia%n", calcularCaloriasIdeales()));
        return sb.toString();
    }

    public String formatearHistorial() {
        StringBuilder sb = new StringBuilder();
        sb.append("historial de registros - ").append(nombre).append("\n");
        ArrayList<RegistroDiario> lista = registros.enOrden();
        if (lista.isEmpty()) {
            sb.append("no hay registros diarios para este usuario.\n");
            return sb.toString();
        }
        for (int i = 0; i < lista.size(); i++) {
            sb.append("dia ").append(String.format("%3d", (i + 1))).append(": ");
            sb.append(lista.get(i).formatear()).append("\n");
        }
        sb.append("total de registros: ").append(lista.size()).append("\n");
        return sb.toString();
    }

    public String getNombre() {
        return nombre;
    }

    public String getCedula() {
        return cedula;
    }

    public double getPesoInicial() {
        return pesoInicial;
    }

    public double getPesoObjetivo() {
        return pesoObjetivo;
    }

    public double getAltura() {
        return altura;
    }

    public int getEdad() {
        return edad;
    }

    public LocalDate getFechaNacimiento() {
        return fechaNacimiento;
    }

    public Sexo getSexo() {
        return sexo;
    }

    public NivelActividad getNivelActividad() {
        return nivelActividad;
    }

    public double getCaloriasMantenimiento() {
        return caloriasMantenimiento;
    }

    public double getCaloriasActuales() {
        return caloriasActuales;
    }

    // historial ordenado por fecha (recorrido en orden del arbol)
    public ArrayList<RegistroDiario> getRegistros() {
        return registros.enOrden();
    }

    public PlanAlimenticio getPlanAlimenticio() {
        return planAlimenticio;
    }

    public boolean tienePlanAlimenticio() {
        return planAlimenticio != null;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    // vuelve a poner los valores anteriores, lo usa deshacer
    public void restaurarObjetivo(double pesoObjetivo, NivelActividad nivel, double caloriasMantenimiento, double caloriasActuales) {
        this.pesoObjetivo = pesoObjetivo;
        this.nivelActividad = nivel;
        this.caloriasMantenimiento = caloriasMantenimiento;
        this.caloriasActuales = caloriasActuales;
    }

    // la contrasena se guarda en texto plano, solo se compara
    public boolean verificarContrasena(String intento) {
        return contrasena != null && contrasena.equals(intento);
    }

    public void setPlanAlimenticio(PlanAlimenticio planAlimenticio) {
        this.planAlimenticio = planAlimenticio;
    }

    // al cambiar el objetivo se recalculan las calorias
    public void setPesoObjetivo(double pesoObjetivo) {
        this.pesoObjetivo = pesoObjetivo;
        this.caloriasActuales = calcularCaloriasSegunObjetivo();
    }

    public void setNivelActividad(NivelActividad nivelActividad) {
        this.nivelActividad = nivelActividad;
        this.caloriasMantenimiento = calcularCalorias();
        this.caloriasActuales = calcularCaloriasSegunObjetivo();
    }

    // nunca baja de 1200 kcal
    public void setCaloriasActuales(double caloriasActuales) {
        this.caloriasActuales = Math.max(caloriasActuales, CALORIAS_MINIMAS);
    }

    // asi se ve el usuario en la lista de la ventana
    @Override
    public String toString() {
        return nombre + " - " + String.format("%.0f", caloriasActuales) + " kcal - " + registros.tamanio() + " registros";
    }
}
