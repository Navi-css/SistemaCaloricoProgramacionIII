package sistemacalorico.modelo;

// nivel de actividad fisica con su factor para harris-benedict
public enum NivelActividad {
    SEDENTARIO("sedentario", 1.200),
    LIGERO("ligero", 1.375),
    MODERADO("moderado", 1.550),
    ACTIVO("activo", 1.725),
    MUY_ACTIVO("muy activo", 1.900);

    private String etiqueta;
    private double factor;

    NivelActividad(String etiqueta, double factor) {
        this.etiqueta = etiqueta;
        this.factor = factor;
    }

    public double getFactor() {
        return factor;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    @Override
    public String toString() {
        return etiqueta;
    }

    // convierte el texto del combo ("muy activo") al enum
    public static NivelActividad desdeTexto(String texto) {
        if (texto == null) {
            return null;
        }
        String t = texto.trim().toUpperCase().replace(' ', '_');
        for (NivelActividad n : values()) {
            if (n.name().equals(t)) {
                return n;
            }
        }
        return null;
    }

    // etiquetas para llenar el combo de la ventana
    public static String[] etiquetas() {
        NivelActividad[] valores = values();
        String[] resultado = new String[valores.length];
        for (int i = 0; i < valores.length; i++) {
            resultado[i] = valores[i].getEtiqueta();
        }
        return resultado;
    }
}
