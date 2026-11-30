package sistemacalorico.planificacion;

import sistemacalorico.estructuras.Cola;
import sistemacalorico.estructuras.ColaPrioridad;

import java.util.ArrayList;
import java.util.Comparator;

// planificador del lote de reportes, simula el tiempo en unidades de proceso
// fifo: cola normal, sin expropiacion
// sjf: primero la rafaga mas corta, sin expropiacion
// prioridad: primero la alerta mas grave, sin expropiacion
// round robin: turnos de quantum unidades, la que no termina vuelve al final
public class Planificador {

    private Planificador() {
    }

    // ordena por llegada y si empatan por el orden en que se crearon
    private static final Comparator<Tarea> POR_LLEGADA = new Comparator<Tarea>() {
        @Override
        public int compare(Tarea a, Tarea b) {
            if (a.getLlegada() != b.getLlegada()) {
                return Integer.compare(a.getLlegada(), b.getLlegada());
            }
            return Integer.compare(a.getSecuencia(), b.getSecuencia());
        }
    };

    private static final Comparator<Tarea> POR_RAFAGA = new Comparator<Tarea>() {
        @Override
        public int compare(Tarea a, Tarea b) {
            if (a.getRafaga() != b.getRafaga()) {
                return Integer.compare(a.getRafaga(), b.getRafaga());
            }
            return POR_LLEGADA.compare(a, b);
        }
    };

    private static final Comparator<Tarea> POR_PRIORIDAD = new Comparator<Tarea>() {
        @Override
        public int compare(Tarea a, Tarea b) {
            if (a.getPrioridad() != b.getPrioridad()) {
                return Integer.compare(a.getPrioridad(), b.getPrioridad());
            }
            return POR_LLEGADA.compare(a, b);
        }
    };

    // planifica y ejecuta las acciones de cada tarea cuando termina
    public static ResultadoPlanificacion ejecutar(ArrayList<Tarea> tareas, PoliticaPlanificacion politica, int quantum) {
        return planificar(tareas, politica, quantum, true);
    }

    // solo simula, sirve para comparar las politicas
    public static ResultadoPlanificacion simular(ArrayList<Tarea> tareas, PoliticaPlanificacion politica, int quantum) {
        return planificar(tareas, politica, quantum, false);
    }

    private static ResultadoPlanificacion planificar(ArrayList<Tarea> originales, PoliticaPlanificacion politica,
                                                     int quantum, boolean ejecutarAcciones) {
        if (politica == null) {
            throw new IllegalArgumentException("debe elegir una politica de planificacion.");
        }
        if (politica == PoliticaPlanificacion.ROUND_ROBIN && quantum <= 0) {
            throw new IllegalArgumentException("el quantum debe ser mayor que cero.");
        }
        ResultadoPlanificacion resultado = new ResultadoPlanificacion(politica, quantum);

        // las llegadas se ordenan por instante de llegada
        ColaPrioridad<Tarea> llegadas = new ColaPrioridad<>(POR_LLEGADA);
        for (Tarea t : originales) {
            llegadas.insertar(t.copia());
        }

        if (politica == PoliticaPlanificacion.FIFO) {
            fifo(llegadas, resultado, ejecutarAcciones);
        } else if (politica == PoliticaPlanificacion.SJF) {
            noExpropiativo(llegadas, POR_RAFAGA, resultado, ejecutarAcciones);
        } else if (politica == PoliticaPlanificacion.PRIORIDAD) {
            noExpropiativo(llegadas, POR_PRIORIDAD, resultado, ejecutarAcciones);
        } else {
            roundRobin(llegadas, quantum, resultado, ejecutarAcciones);
        }
        return resultado;
    }

    // fifo: la primera que llega es la primera que se atiende
    private static void fifo(ColaPrioridad<Tarea> llegadas, ResultadoPlanificacion r, boolean ejecutar) {
        Cola<Tarea> listos = new Cola<>();
        int t = 0;
        while (!llegadas.estaVacia() || !listos.estaVacia()) {
            while (!llegadas.estaVacia() && llegadas.verPrimero().getLlegada() <= t) {
                listos.encolar(llegadas.extraer());
            }
            if (listos.estaVacia()) {
                t = llegadas.verPrimero().getLlegada();
                continue;
            }
            Tarea actual = listos.desencolar();
            t = correrHastaTerminar(actual, t, r, ejecutar);
        }
    }

    // sjf y prioridad: la cola de listos es un monticulo con el criterio
    private static void noExpropiativo(ColaPrioridad<Tarea> llegadas, Comparator<Tarea> criterio,
                                       ResultadoPlanificacion r, boolean ejecutar) {
        ColaPrioridad<Tarea> listos = new ColaPrioridad<>(criterio);
        int t = 0;
        while (!llegadas.estaVacia() || !listos.estaVacia()) {
            while (!llegadas.estaVacia() && llegadas.verPrimero().getLlegada() <= t) {
                listos.insertar(llegadas.extraer());
            }
            if (listos.estaVacia()) {
                t = llegadas.verPrimero().getLlegada();
                continue;
            }
            Tarea actual = listos.extraer();
            t = correrHastaTerminar(actual, t, r, ejecutar);
        }
    }

    private static int correrHastaTerminar(Tarea actual, int t, ResultadoPlanificacion r, boolean ejecutar) {
        actual.primerInicio = t;
        r.agregarSegmento(actual, t, t + actual.restante);
        t = t + actual.restante;
        actual.restante = 0;
        actual.fin = t;
        r.registrarFinalizacion(actual);
        if (ejecutar) {
            actual.ejecutarAccion();
        }
        return t;
    }

    private static void roundRobin(ColaPrioridad<Tarea> llegadas, int quantum, ResultadoPlanificacion r, boolean ejecutar) {
        Cola<Tarea> listos = new Cola<>();
        int t = 0;
        while (!llegadas.estaVacia() || !listos.estaVacia()) {
            while (!llegadas.estaVacia() && llegadas.verPrimero().getLlegada() <= t) {
                listos.encolar(llegadas.extraer());
            }
            if (listos.estaVacia()) {
                t = llegadas.verPrimero().getLlegada();
                continue;
            }
            Tarea actual = listos.desencolar();
            if (actual.primerInicio < 0) {
                actual.primerInicio = t;
            }
            int tramo = Math.min(quantum, actual.restante);
            r.agregarSegmento(actual, t, t + tramo);
            t = t + tramo;
            actual.restante = actual.restante - tramo;
            // las que llegaron durante el turno entran antes que la que se corto
            while (!llegadas.estaVacia() && llegadas.verPrimero().getLlegada() <= t) {
                listos.encolar(llegadas.extraer());
            }
            if (actual.restante > 0) {
                listos.encolar(actual);
            } else {
                actual.fin = t;
                r.registrarFinalizacion(actual);
                if (ejecutar) {
                    actual.ejecutarAccion();
                }
            }
        }
    }
}
