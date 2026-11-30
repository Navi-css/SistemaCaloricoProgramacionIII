package sistemacalorico.negocio;

import sistemacalorico.estructuras.ColaPrioridad;
import sistemacalorico.modelo.AgrupadorSemanal;
import sistemacalorico.modelo.RegistroDiario;
import sistemacalorico.modelo.Reporte;
import sistemacalorico.modelo.Usuario;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;

// genera las alertas y las entrega por gravedad con una cola de prioridad
// critica: el peso objetivo da un imc menor a 16 o de 35 o mas
// alta: la ultima semana valida bajo menos del 0,5 %
// media: el ultimo dia con detalle no cumplio la meta
// baja: no tiene registro de hoy
public class GestorAlertas {

    // primero por nivel y si empatan por orden de llegada
    private static final Comparator<Alerta> POR_GRAVEDAD = new Comparator<Alerta>() {
        @Override
        public int compare(Alerta a, Alerta b) {
            if (a.getNivel().prioridad != b.getNivel().prioridad) {
                return Integer.compare(a.getNivel().prioridad, b.getNivel().prioridad);
            }
            return Long.compare(a.getSecuencia(), b.getSecuencia());
        }
    };

    private long secuencia;

    public ColaPrioridad<Alerta> generar(ArrayList<Usuario> usuarios) {
        ColaPrioridad<Alerta> cola = new ColaPrioridad<>(POR_GRAVEDAD);
        for (Usuario u : usuarios) {
            agregarAlertasDe(u, cola);
        }
        return cola;
    }

    public ColaPrioridad<Alerta> generar(Usuario u) {
        ColaPrioridad<Alerta> cola = new ColaPrioridad<>(POR_GRAVEDAD);
        agregarAlertasDe(u, cola);
        return cola;
    }

    // nivel de la alerta mas grave (1 a 4) o 5 si no tiene ninguna
    // el planificador lo usa como prioridad
    public int prioridadDe(Usuario u) {
        ColaPrioridad<Alerta> cola = generar(u);
        if (cola.estaVacia()) {
            return 5;
        }
        return cola.verPrimero().getNivel().prioridad;
    }

    public String formatear(ColaPrioridad<Alerta> cola) {
        if (cola.estaVacia()) {
            return "no hay alertas pendientes.\n";
        }
        StringBuilder sb = new StringBuilder("alertas en orden de prioridad:\n");
        for (Alerta a : cola.comoListaOrdenada()) {
            sb.append("  ").append(a.formatear()).append("\n");
        }
        return sb.toString();
    }

    private void agregarAlertasDe(Usuario u, ColaPrioridad<Alerta> cola) {
        double imc = u.calcularImcObjetivo();
        if (imc < 16.0 || imc >= 35.0) {
            String mensaje = String.format("el peso objetivo implica un imc de %.1f, %s. conviene consultar con un profesional.",
                    imc, Usuario.clasificarImc(imc));
            cola.insertar(new Alerta(Alerta.Nivel.CRITICA, u, mensaje, secuencia++));
        }

        ArrayList<AgrupadorSemanal.Semana> validas = AgrupadorSemanal.semanasValidas(u.getRegistros());
        if (validas.size() >= 2) {
            double anterior = validas.get(validas.size() - 2).promedioPeso();
            double actual = validas.get(validas.size() - 1).promedioPeso();
            double variacion = (anterior - actual) / anterior;
            if (variacion < Reporte.UMBRAL_VARIACION_SEMANAL) {
                String mensaje = String.format("la última semana bajó %.2f %%, por debajo del 0,5 %% esperado. conviene revisar el ajuste calórico.",
                        variacion * 100);
                cola.insertar(new Alerta(Alerta.Nivel.ALTA, u, mensaje, secuencia++));
            }
        }

        RegistroDiario ultimo = u.getUltimoRegistro();
        if (ultimo != null && ultimo.tieneDetalleAlimentos()) {
            RegistroDiario.ResultadoCumplimiento rc = ultimo.evaluarCumplimiento(u.getCaloriasActuales());
            if (!rc.cumple()) {
                cola.insertar(new Alerta(Alerta.Nivel.MEDIA, u, "el " + ultimo.getFecha() + " " + rc.formatear(), secuencia++));
            }
        }

        if (!u.tieneRegistroEn(LocalDate.now())) {
            cola.insertar(new Alerta(Alerta.Nivel.BAJA, u, "aún no registra el día de hoy.", secuencia++));
        }
    }
}
