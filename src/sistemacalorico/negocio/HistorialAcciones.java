package sistemacalorico.negocio;

import sistemacalorico.estructuras.Pila;

// historial para deshacer, hecho con una pila: la ultima accion es la primera que se deshace
public class HistorialAcciones {

    // accion que se puede revertir
    public interface Accion {
        String descripcion();

        void deshacer();
    }

    private static final int CAPACIDAD_MAXIMA = 50;

    private Pila<Accion> pila = new Pila<>();

    // guarda la accion con lo que hay que hacer para revertirla
    public void registrar(final String descripcion, final Runnable reversa) {
        if (pila.tamanio() >= CAPACIDAD_MAXIMA) {
            recortarMasAntigua();
        }
        pila.apilar(new Accion() {
            @Override
            public String descripcion() {
                return descripcion;
            }

            @Override
            public void deshacer() {
                reversa.run();
            }
        });
    }

    public String deshacerUltima() {
        if (pila.estaVacia()) {
            return "no hay acciones para deshacer.";
        }
        Accion a = pila.desapilar();
        a.deshacer();
        return "se deshizo: " + a.descripcion() + ".";
    }

    public boolean hayAcciones() {
        return !pila.estaVacia();
    }

    public int cantidad() {
        return pila.tamanio();
    }

    public String verUltima() {
        Accion a = pila.verCima();
        if (a == null) {
            return "ninguna";
        }
        return a.descripcion();
    }

    // quita la accion mas vieja (el fondo de la pila) usando una pila auxiliar
    private void recortarMasAntigua() {
        Pila<Accion> auxiliar = new Pila<>();
        while (!pila.estaVacia()) {
            auxiliar.apilar(pila.desapilar());
        }
        auxiliar.desapilar();
        while (!auxiliar.estaVacia()) {
            pila.apilar(auxiliar.desapilar());
        }
    }
}
