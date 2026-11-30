package sistemacalorico.estructuras;

import java.util.ArrayList;
import java.util.Comparator;

// cola de prioridad hecha con un monticulo binario sobre un arreglo
// hijo izquierdo en 2i+1, derecho en 2i+2 y padre en (i-1)/2
// la raiz siempre es el de mayor prioridad (el menor segun el comparador)
// se usa para las alertas, los planificadores sjf y prioridad y dijkstra
public class ColaPrioridad<T> {

    private Object[] monticulo;
    private int tamanio;
    private Comparator<T> comparador;

    public ColaPrioridad(Comparator<T> comparador) {
        this.comparador = comparador;
        this.monticulo = new Object[16];
    }

    public void insertar(T dato) {
        // si se llena el arreglo se duplica
        if (tamanio == monticulo.length) {
            Object[] mayor = new Object[monticulo.length * 2];
            System.arraycopy(monticulo, 0, mayor, 0, tamanio);
            monticulo = mayor;
        }
        monticulo[tamanio] = dato;
        flotar(tamanio);
        tamanio++;
    }

    public T extraer() {
        if (tamanio == 0) {
            throw new IllegalStateException("la cola de prioridad esta vacia.");
        }
        T primero = elemento(0);
        tamanio--;
        monticulo[0] = monticulo[tamanio];
        monticulo[tamanio] = null;
        if (tamanio > 0) {
            hundir(0);
        }
        return primero;
    }

    public T verPrimero() {
        if (tamanio == 0) {
            return null;
        }
        return elemento(0);
    }

    public boolean estaVacia() {
        return tamanio == 0;
    }

    public int tamanio() {
        return tamanio;
    }

    // devuelve los elementos en orden de prioridad usando una copia,
    // asi la cola original no se modifica
    public ArrayList<T> comoListaOrdenada() {
        ColaPrioridad<T> copia = new ColaPrioridad<>(comparador);
        copia.monticulo = monticulo.clone();
        copia.tamanio = tamanio;
        ArrayList<T> lista = new ArrayList<>();
        while (!copia.estaVacia()) {
            lista.add(copia.extraer());
        }
        return lista;
    }

    @SuppressWarnings("unchecked")
    private T elemento(int i) {
        return (T) monticulo[i];
    }

    // sube el elemento mientras sea menor que su padre
    private void flotar(int i) {
        while (i > 0) {
            int padre = (i - 1) / 2;
            if (comparador.compare(elemento(i), elemento(padre)) >= 0) {
                break;
            }
            intercambiar(i, padre);
            i = padre;
        }
    }

    // baja el elemento mientras algun hijo sea menor
    private void hundir(int i) {
        while (true) {
            int izq = 2 * i + 1;
            int der = 2 * i + 2;
            int menor = i;
            if (izq < tamanio && comparador.compare(elemento(izq), elemento(menor)) < 0) {
                menor = izq;
            }
            if (der < tamanio && comparador.compare(elemento(der), elemento(menor)) < 0) {
                menor = der;
            }
            if (menor == i) {
                return;
            }
            intercambiar(i, menor);
            i = menor;
        }
    }

    private void intercambiar(int a, int b) {
        Object aux = monticulo[a];
        monticulo[a] = monticulo[b];
        monticulo[b] = aux;
    }
}
