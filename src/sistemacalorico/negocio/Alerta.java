package sistemacalorico.negocio;

import sistemacalorico.modelo.Usuario;

// aviso de salud o de seguimiento
// el nivel es la prioridad (1 la mas urgente) y la secuencia desempata por orden de llegada
public class Alerta {

    public enum Nivel {
        CRITICA(1, "crítica"),
        ALTA(2, "alta"),
        MEDIA(3, "media"),
        BAJA(4, "baja");

        public int prioridad;
        public String etiqueta;

        Nivel(int prioridad, String etiqueta) {
            this.prioridad = prioridad;
            this.etiqueta = etiqueta;
        }
    }

    private Nivel nivel;
    private Usuario usuario;
    private String mensaje;
    private long secuencia;

    public Alerta(Nivel nivel, Usuario usuario, String mensaje, long secuencia) {
        this.nivel = nivel;
        this.usuario = usuario;
        this.mensaje = mensaje;
        this.secuencia = secuencia;
    }

    public Nivel getNivel() {
        return nivel;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public String getMensaje() {
        return mensaje;
    }

    public long getSecuencia() {
        return secuencia;
    }

    public String formatear() {
        return "[" + nivel.etiqueta + "] " + usuario.getNombre() + ": " + mensaje;
    }
}
