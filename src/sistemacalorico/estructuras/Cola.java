package sistemacalorico.estructuras;

import java.util.ArrayList;

// cola fifo con nodos enlazados: el primero que entra es el primero que sale
// se usa para las solicitudes de recalculo, los planificadores fifo y round robin
// y el recorrido en anchura del grafo
public class Cola<T> {

    private static class Nodo<T> {
        T dato;
        Nodo<T> siguiente;

        Nodo(T dato) {
            this.dato = dato;
        }
    }

    private Nodo<T> frente;
    private Nodo<T> fin;
    private int tamanio;

    public void encolar(T dato) {
        Nodo<T> nuevo = new Nodo<>(dato);
        if (fin == null) {
            frente = nuevo;
        } else {
            fin.siguiente = nuevo;
        }
        fin = nuevo;
        tamanio++;
    }

    public T desencolar() {
        if (frente == null) {
            throw new IllegalStateException("la cola esta vacia.");
        }
        T dato = frente.dato;
        frente = frente.siguiente;
        if (frente == null) {
            fin = null;
        }
        tamanio--;
        return dato;
    }

    public T verFrente() {
        if (frente == null) {
            return null;
        }
        return frente.dato;
    }

    public boolean estaVacia() {
        return frente == null;
    }

    public int tamanio() {
        return tamanio;
    }

    // revisa si el dato ya esta en la cola sin sacarlo
    public boolean contiene(T dato) {
        Nodo<T> n = frente;
        while (n != null) {
            if (n.dato == null ? dato == null : n.dato.equals(dato)) {
                return true;
            }
            n = n.siguiente;
        }
        return false;
    }

    // copia de la cola en orden de llegada para mostrarla en la ventana
    public ArrayList<T> comoLista() {
        ArrayList<T> lista = new ArrayList<>();
        Nodo<T> n = frente;
        while (n != null) {
            lista.add(n.dato);
            n = n.siguiente;
        }
        return lista;
    }
}
