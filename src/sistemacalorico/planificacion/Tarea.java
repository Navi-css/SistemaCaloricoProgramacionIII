package sistemacalorico.planificacion;

// tarea del planificador: generar el reporte de un usuario
// rafaga = numero de registros a analizar, llegada = cuando se pidio
// prioridad = alerta mas grave del usuario (1 critica ... 5 sin alertas)
public class Tarea {

    private String id;
    private String descripcion;
    private int llegada;
    private int rafaga;
    private int prioridad;
    private int secuencia; // orden en que se creo, sirve para desempatar
    private Runnable accion; // lo que se hace cuando la tarea termina

    // datos de la simulacion
    int restante;
    int primerInicio = -1;
    int fin = -1;

    public Tarea(String id, String descripcion, int llegada, int rafaga, int prioridad, int secuencia, Runnable accion) {
        if (rafaga <= 0) {
            throw new IllegalArgumentException("la rafaga debe ser mayor que cero.");
        }
        if (llegada < 0) {
            throw new IllegalArgumentException("la llegada no puede ser negativa.");
        }
        this.id = id;
        this.descripcion = descripcion;
        this.llegada = llegada;
        this.rafaga = rafaga;
        this.prioridad = prioridad;
        this.secuencia = secuencia;
        this.accion = accion;
        this.restante = rafaga;
    }

    // copia limpia para poder simular varias politicas con el mismo lote
    public Tarea copia() {
        return new Tarea(id, descripcion, llegada, rafaga, prioridad, secuencia, accion);
    }

    public String getId() {
        return id;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public int getLlegada() {
        return llegada;
    }

    public int getRafaga() {
        return rafaga;
    }

    public int getPrioridad() {
        return prioridad;
    }

    public int getSecuencia() {
        return secuencia;
    }

    public int getFin() {
        return fin;
    }

    public int getPrimerInicio() {
        return primerInicio;
    }

    public int getRetorno() {
        return fin - llegada;
    }

    public int getEspera() {
        return getRetorno() - rafaga;
    }

    public int getRespuesta() {
        return primerInicio - llegada;
    }

    void ejecutarAccion() {
        if (accion != null) {
            accion.run();
        }
    }
}
