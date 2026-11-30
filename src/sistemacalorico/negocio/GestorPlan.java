package sistemacalorico.negocio;

import sistemacalorico.modelo.Alimento;
import sistemacalorico.modelo.PlanAlimenticio;
import sistemacalorico.modelo.RegistroDiario;
import sistemacalorico.modelo.Usuario;

import java.time.LocalDate;
import java.util.ArrayList;

// maneja el plan alimenticio de cada usuario y revisa si se cumple
// cada cambio del plan se guarda en el historial para poder deshacerlo
public class GestorPlan {

    private static final int MAXIMO_SUGERENCIAS = 4;

    private ArrayList<Alimento> catalogo;
    private HistorialAcciones historial;
    private GrafoSustitucion grafoSustitucion;

    public GestorPlan() {
        this(new HistorialAcciones());
    }

    public GestorPlan(HistorialAcciones historial) {
        this.catalogo = Alimento.obtenerListaPredeterminada();
        this.historial = historial;
        this.grafoSustitucion = new GrafoSustitucion(catalogo);
    }

    public GrafoSustitucion getGrafoSustitucion() {
        return grafoSustitucion;
    }

    public ArrayList<Alimento> getCatalogo() {
        return catalogo;
    }

    // le asigna el plan al usuario
    public void establecerPlan(final Usuario u, PlanAlimenticio plan) {
        final PlanAlimenticio anterior = u.getPlanAlimenticio();
        u.setPlanAlimenticio(plan);
        historial.registrar("asignacion del plan de " + u.getNombre(), new Runnable() {
            @Override
            public void run() {
                u.setPlanAlimenticio(anterior);
            }
        });
    }

    public void agregarItemPlan(Usuario u, final int tiempoComida, Alimento alimento, double porciones) {
        final PlanAlimenticio plan = u.getPlanAlimenticio();
        if (plan == null) {
            throw new IllegalStateException("el usuario no tiene plan alimenticio.");
        }
        if (porciones <= 0) {
            throw new IllegalArgumentException("las porciones deben ser mayores que cero.");
        }
        plan.agregarItem(tiempoComida, alimento, porciones);
        historial.registrar("agregar " + alimento.getNombre() + " al plan de " + u.getNombre(), new Runnable() {
            @Override
            public void run() {
                plan.quitarUltimoItem(tiempoComida);
            }
        });
    }

    // quita un alimento del plan, deshacer lo devuelve a su posicion
    public PlanAlimenticio.ItemPlan quitarItemPlan(Usuario u, final int tiempoComida, final int indice) {
        final PlanAlimenticio plan = u.getPlanAlimenticio();
        if (plan == null) {
            return null;
        }
        final PlanAlimenticio.ItemPlan quitado = plan.quitarItem(tiempoComida, indice);
        if (quitado != null) {
            historial.registrar("quitar " + quitado.getAlimento().getNombre() + " del plan de " + u.getNombre(), new Runnable() {
                @Override
                public void run() {
                    plan.insertarItem(tiempoComida, indice, quitado);
                }
            });
        }
        return quitado;
    }

    // sustitutos para un alimento cuando hubo exceso (usa el grafo)
    public String sugerirSustitutos(Alimento alimento, double excesoKcal, double porciones) {
        return grafoSustitucion.formatearSugerencias(alimento, excesoKcal, porciones, MAXIMO_SUGERENCIAS);
    }

    public ArrayList<GrafoSustitucion.Sugerencia> sugerencias(Alimento alimento, double excesoKcal, double porciones) {
        return grafoSustitucion.sugerir(alimento, excesoKcal, porciones, MAXIMO_SUGERENCIAS);
    }

    // el alimento que mas calorias aporto ese dia, es el que conviene reemplazar
    public RegistroDiario.ItemConsumido itemMasCalorico(RegistroDiario registro) {
        RegistroDiario.ItemConsumido mayor = null;
        ArrayList<RegistroDiario.ItemConsumido> todos = new ArrayList<>(registro.getItemsDelPlanConsumidos());
        todos.addAll(registro.getItemsExtra());
        for (RegistroDiario.ItemConsumido it : todos) {
            if (mayor == null || it.calcularCalorias() > mayor.calcularCalorias()) {
                mayor = it;
            }
        }
        return mayor;
    }

    public String formatearPlan(Usuario u) {
        if (u == null) {
            return "no hay usuario activo seleccionado.";
        }
        if (!u.tienePlanAlimenticio()) {
            return "este usuario no tiene un plan activo. crea uno primero.";
        }
        return u.getPlanAlimenticio().formatearPlan();
    }

    // compara las calorias del plan con las que le tocan al usuario
    public String compararConUsuario(Usuario u) {
        if (u == null) {
            return "no hay usuario activo seleccionado.";
        }
        if (!u.tienePlanAlimenticio()) {
            return "este usuario no tiene un plan activo. crea uno primero.";
        }

        double calPlan = u.getPlanAlimenticio().calcularTotalCalorias();
        double calUsuario = u.getCaloriasActuales();
        double diferencia = calPlan - calUsuario;

        StringBuilder sb = new StringBuilder();
        sb.append("comparacion del plan con las calorias del usuario\n");
        sb.append("usuario              : ").append(u.getNombre()).append("\n");
        sb.append(String.format("calorias del plan    : %.0f kcal%n", calPlan));
        sb.append(String.format("calorias diarias rec.: %.0f kcal%n", calUsuario));
        sb.append(String.format("diferencia           : %+.0f kcal%n", diferencia));

        if (Math.abs(diferencia) <= 100) {
            sb.append("el plan esta muy ajustado a tu objetivo calorico.\n");
        } else if (diferencia > 0) {
            sb.append(String.format("el plan supera tu objetivo en %.0f kcal. considera reducir porciones.%n", diferencia));
        } else {
            sb.append(String.format("el plan esta %.0f kcal por debajo de tu objetivo. puedes agregar una porcion extra.%n", Math.abs(diferencia)));
        }
        return sb.toString();
    }

    // revisa si un registro cumplio la meta del usuario
    public RegistroDiario.ResultadoCumplimiento verificarCumplimiento(Usuario u, RegistroDiario registro) {
        if (u == null || registro == null) {
            return null;
        }
        return registro.evaluarCumplimiento(u.getCaloriasActuales());
    }

    // lo mismo pero buscando el registro por fecha en el arbol
    public RegistroDiario.ResultadoCumplimiento verificarCumplimiento(Usuario u, LocalDate fecha) {
        if (u == null || fecha == null) {
            return null;
        }
        RegistroDiario r = u.buscarRegistro(fecha);
        if (r == null) {
            return null;
        }
        return verificarCumplimiento(u, r);
    }

    // texto del cumplimiento y, si hubo exceso, los sustitutos sugeridos
    public String formatearCumplimiento(Usuario u, RegistroDiario registro) {
        RegistroDiario.ResultadoCumplimiento resultado = verificarCumplimiento(u, registro);
        if (resultado == null) {
            return "no se pudo verificar el cumplimiento: falta usuario o registro.";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("verificacion del plan alimenticio - ").append(registro.getFecha()).append("\n");
        sb.append(resultado.formatear()).append("\n");
        if (resultado.seExcedio()) {
            RegistroDiario.ItemConsumido mayor = itemMasCalorico(registro);
            if (mayor != null) {
                sb.append(sugerirSustitutos(mayor.getAlimento(), resultado.getExceso(), mayor.getPorciones()));
            }
        }
        return sb.toString();
    }

    public PlanAlimenticio getPlanActivo(Usuario u) {
        if (u == null) {
            return null;
        }
        return u.getPlanAlimenticio();
    }

    public boolean tienePlanActivo(Usuario u) {
        return u != null && u.tienePlanAlimenticio();
    }
}
