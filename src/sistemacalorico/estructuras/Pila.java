package sistemacalorico.estructuras;

// pila lifo con nodos enlazados: el ultimo que entra es el primero que sale
// se usa para deshacer acciones y para el recorrido en profundidad del grafo
public class Pila<T> {

    private static class Nodo<T> {
        T dato;
        Nodo<T> siguiente;

        Nodo(T dato, Nodo<T> siguiente) {
            this.dato = dato;
            this.siguiente = siguiente;
        }
    }

    private Nodo<T> cima;
    private int tamanio;

    public void apilar(T dato) {
        cima = new Nodo<>(dato, cima);
        tamanio++;
    }

    public T desapilar() {
        if (cima == null) {
            throw new IllegalStateException("la pila esta vacia.");
        }
        T dato = cima.dato;
        cima = cima.siguiente;
        tamanio--;
        return dato;
    }

    public T verCima() {
        if (cima == null) {
            return null;
        }
        return cima.dato;
    }

    public boolean estaVacia() {
        return cima == null;
    }

    public int tamanio() {
        return tamanio;
    }

    public void vaciar() {
        cima = null;
        tamanio = 0;
    }
}
