package sistemacalorico.planificacion;

// politicas para ordenar el procesamiento del lote de reportes
public enum PoliticaPlanificacion {
    FIFO("fifo", "atiende las solicitudes en el orden en que llegaron."),
    SJF("sjf", "atiende primero la tarea más corta y así baja la espera promedio."),
    PRIORIDAD("prioridad", "atiende primero a los usuarios con las alertas de salud más graves."),
    ROUND_ROBIN("round robin", "reparte turnos de igual duración entre todas las tareas.");

    private String etiqueta;
    private String descripcion;

    PoliticaPlanificacion(String etiqueta, String descripcion) {
        this.etiqueta = etiqueta;
        this.descripcion = descripcion;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public String getDescripcion() {
        return descripcion;
    }

    @Override
    public String toString() {
        return etiqueta;
    }
}
