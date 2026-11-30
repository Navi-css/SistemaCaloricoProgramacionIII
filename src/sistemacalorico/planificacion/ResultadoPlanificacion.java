package sistemacalorico.planificacion;

import java.util.ArrayList;

// resultado de planificar un lote: tramos de ejecucion, orden en que
// terminaron las tareas y los promedios
public class ResultadoPlanificacion {

    // tramo de tiempo en que se atendio una tarea
    public static class Segmento {
        public Tarea tarea;
        public int inicio;
        public int fin;

        Segmento(Tarea tarea, int inicio, int fin) {
            this.tarea = tarea;
            this.inicio = inicio;
            this.fin = fin;
        }
    }

    private PoliticaPlanificacion politica;
    private int quantum;
    private ArrayList<Segmento> segmentos = new ArrayList<>();
    private ArrayList<Tarea> ordenFinalizacion = new ArrayList<>();

    ResultadoPlanificacion(PoliticaPlanificacion politica, int quantum) {
        this.politica = politica;
        this.quantum = quantum;
    }

    void agregarSegmento(Tarea t, int inicio, int fin) {
        // si la misma tarea sigue sin pausa se une con el tramo anterior
        if (!segmentos.isEmpty()) {
            Segmento ultimo = segmentos.get(segmentos.size() - 1);
            if (ultimo.tarea == t && ultimo.fin == inicio) {
                segmentos.set(segmentos.size() - 1, new Segmento(t, ultimo.inicio, fin));
                return;
            }
        }
        segmentos.add(new Segmento(t, inicio, fin));
    }

    void registrarFinalizacion(Tarea t) {
        ordenFinalizacion.add(t);
    }

    public PoliticaPlanificacion getPolitica() {
        return politica;
    }

    public int getQuantum() {
        return quantum;
    }

    public ArrayList<Segmento> getSegmentos() {
        return segmentos;
    }

    public ArrayList<Tarea> getOrdenFinalizacion() {
        return ordenFinalizacion;
    }

    public double getEsperaPromedio() {
        if (ordenFinalizacion.isEmpty()) {
            return 0;
        }
        double suma = 0;
        for (Tarea t : ordenFinalizacion) {
            suma += t.getEspera();
        }
        return suma / ordenFinalizacion.size();
    }

    public double getRetornoPromedio() {
        if (ordenFinalizacion.isEmpty()) {
            return 0;
        }
        double suma = 0;
        for (Tarea t : ordenFinalizacion) {
            suma += t.getRetorno();
        }
        return suma / ordenFinalizacion.size();
    }

    public double getRespuestaPromedio() {
        if (ordenFinalizacion.isEmpty()) {
            return 0;
        }
        double suma = 0;
        for (Tarea t : ordenFinalizacion) {
            suma += t.getRespuesta();
        }
        return suma / ordenFinalizacion.size();
    }

    public int getCambiosDeContexto() {
        return Math.max(0, segmentos.size() - 1);
    }

    public int getTiempoTotal() {
        if (segmentos.isEmpty()) {
            return 0;
        }
        return segmentos.get(segmentos.size() - 1).fin;
    }

    // diagrama de gantt en texto, ejemplo: [0-3] maria | [3-10] laura
    public String formatearGantt() {
        String texto = "";
        for (int i = 0; i < segmentos.size(); i++) {
            Segmento s = segmentos.get(i);
            if (i > 0) {
                texto += " | ";
            }
            texto += "[" + s.inicio + "-" + s.fin + "] " + s.tarea.getDescripcion();
        }
        return texto;
    }

    public String formatear() {
        StringBuilder sb = new StringBuilder();
        sb.append("planificacion ").append(politica.getEtiqueta());
        if (politica == PoliticaPlanificacion.ROUND_ROBIN) {
            sb.append(" con quantum ").append(quantum);
        }
        sb.append("\n").append(politica.getDescripcion()).append("\n");
        sb.append("orden de ejecucion: ").append(formatearGantt()).append("\n");
        sb.append(String.format("%-22s %8s %8s %8s %8s %8s%n", "tarea", "llegada", "rafaga", "prior.", "espera", "retorno"));
        for (Tarea t : ordenFinalizacion) {
            sb.append(String.format("%-22s %8d %8d %8d %8d %8d%n",
                    t.getDescripcion(), t.getLlegada(), t.getRafaga(), t.getPrioridad(), t.getEspera(), t.getRetorno()));
        }
        sb.append(String.format("espera promedio: %.2f | retorno promedio: %.2f | respuesta promedio: %.2f | cambios de contexto: %d%n",
                getEsperaPromedio(), getRetornoPromedio(), getRespuestaPromedio(), getCambiosDeContexto()));
        return sb.toString();
    }
}
