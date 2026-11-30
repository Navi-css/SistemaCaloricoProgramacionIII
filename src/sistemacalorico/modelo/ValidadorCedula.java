package sistemacalorico.modelo;

// valida cedulas ecuatorianas con el algoritmo del modulo 10
// 1. 10 digitos, 2. provincia entre 01 y 24, 3. tercer digito menor a 6
// 4. el ultimo digito es el verificador
public class ValidadorCedula {

    private ValidadorCedula() {
    }

    public static boolean esValida(String cedula) {
        return obtenerError(cedula) == null;
    }

    // devuelve null si esta bien o el mensaje de por que esta mal
    public static String obtenerError(String cedula) {
        if (cedula == null) {
            return "la cedula no puede estar vacia.";
        }
        String c = cedula.trim();
        if (!c.matches("\\d{10}")) {
            return "la cedula debe tener exactamente 10 digitos numericos.";
        }

        int provincia = Integer.parseInt(c.substring(0, 2));
        if (provincia < 1 || provincia > 24) {
            return "la cedula no es valida: el codigo de provincia (" + c.substring(0, 2) + ") debe estar entre 01 y 24.";
        }

        int tercerDigito = c.charAt(2) - '0';
        if (tercerDigito >= 6) {
            return "la cedula no es valida: corresponde a una entidad publica/juridica, no a una persona natural.";
        }

        int[] digitos = new int[10];
        for (int i = 0; i < 10; i++) {
            digitos[i] = c.charAt(i) - '0';
        }

        // las posiciones pares (0, 2, 4, 6, 8) se multiplican por 2 y si pasan de 9 se les resta 9
        int suma = 0;
        for (int i = 0; i < 9; i++) {
            int valor = digitos[i];
            if (i % 2 == 0) {
                valor = valor * 2;
                if (valor > 9) {
                    valor = valor - 9;
                }
            }
            suma += valor;
        }

        // el verificador es lo que falta para llegar a la siguiente decena
        int verificador = 0;
        if (suma % 10 != 0) {
            verificador = 10 - (suma % 10);
        }
        if (verificador != digitos[9]) {
            return "la cedula no es valida: el digito verificador no coincide.";
        }
        return null;
    }
}
