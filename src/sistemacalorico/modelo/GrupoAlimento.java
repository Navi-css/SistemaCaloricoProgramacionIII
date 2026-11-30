package sistemacalorico.modelo;

// grupo nutricional del alimento, los del mismo grupo se pueden reemplazar
// entre si y por eso en el grafo de sustitucion se unen con una arista
public enum GrupoAlimento {
    CEREAL("cereales y harinas"),
    PROTEINA("proteinas"),
    LACTEO("lacteos"),
    FRUTA("frutas"),
    VERDURA("verduras");

    private String etiqueta;

    GrupoAlimento(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
