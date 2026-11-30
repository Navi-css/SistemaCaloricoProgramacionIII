package sistemacalorico.modelo;

// sexo del usuario, se usa en las formulas de calorias y peso ideal
public enum Sexo {
    M("masculino"),
    F("femenino");

    private String etiqueta;

    Sexo(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    // acepta "m" o "f" en mayuscula o minuscula
    public static Sexo desdeTexto(String texto) {
        if (texto == null) {
            return null;
        }
        String t = texto.trim();
        if (t.equalsIgnoreCase("m")) {
            return M;
        }
        if (t.equalsIgnoreCase("f")) {
            return F;
        }
        return null;
    }
}
