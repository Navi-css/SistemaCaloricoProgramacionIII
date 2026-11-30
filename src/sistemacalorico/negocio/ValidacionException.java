package sistemacalorico.negocio;

// excepcion para los datos que no cumplen una regla del sistema
// (fecha repetida, peso fuera de rango, usuario sin plan, semana que no existe...)
public class ValidacionException extends Exception {

    public ValidacionException(String mensaje) {
        super(mensaje);
    }
}
