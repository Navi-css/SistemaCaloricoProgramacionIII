package sistemacalorico.estructuras;

import java.util.ArrayList;

// arbol avl: arbol binario de busqueda que se balancea solo con rotaciones
// asi buscar, insertar y eliminar cuestan o(log n)
// se usa para los usuarios por cedula, el historial por fecha y el indice del grafo
// (se pone "? super K" porque LocalDate se compara como ChronoLocalDate)
public class ArbolAVL<K extends Comparable<? super K>, V> {

    // nodo del arbol
    private static class Nodo<K, V> {
        K clave;
        V valor;
        Nodo<K, V> izquierdo;
        Nodo<K, V> derecho;
        int altura = 1;

        Nodo(K clave, V valor) {
            this.clave = clave;
            this.valor = valor;
        }
    }

    private Nodo<K, V> raiz;
    private int tamanio;
    private boolean insertado;
    private V eliminado;

    public V buscar(K clave) {
        Nodo<K, V> n = raiz;
        while (n != null) {
            int c = clave.compareTo(n.clave);
            if (c == 0) {
                return n.valor;
            }
            if (c < 0) {
                n = n.izquierdo;
            } else {
                n = n.derecho;
            }
        }
        return null;
    }

    public boolean contiene(K clave) {
        return buscar(clave) != null;
    }

    public int tamanio() {
        return tamanio;
    }

    public boolean estaVacio() {
        return raiz == null;
    }

    public int altura() {
        return altura(raiz);
    }

    // el menor esta siempre a la izquierda
    public V minimo() {
        if (raiz == null) {
            return null;
        }
        Nodo<K, V> n = raiz;
        while (n.izquierdo != null) {
            n = n.izquierdo;
        }
        return n.valor;
    }

    // el mayor esta siempre a la derecha
    public V maximo() {
        if (raiz == null) {
            return null;
        }
        Nodo<K, V> n = raiz;
        while (n.derecho != null) {
            n = n.derecho;
        }
        return n.valor;
    }

    // recorrido en orden: devuelve los valores ordenados por clave
    public ArrayList<V> enOrden() {
        ArrayList<V> lista = new ArrayList<>();
        enOrden(raiz, lista);
        return lista;
    }

    // valores con clave entre desde y hasta (incluidos)
    public ArrayList<V> rango(K desde, K hasta) {
        ArrayList<V> lista = new ArrayList<>();
        rango(raiz, desde, hasta, lista);
        return lista;
    }

    // inserta la clave, si ya existe no hace nada y devuelve false
    public boolean insertar(K clave, V valor) {
        insertado = false;
        raiz = insertar(raiz, clave, valor);
        if (insertado) {
            tamanio++;
        }
        return insertado;
    }

    // elimina la clave y devuelve su valor, o null si no estaba
    public V eliminar(K clave) {
        eliminado = null;
        raiz = eliminar(raiz, clave);
        if (eliminado != null) {
            tamanio--;
        }
        return eliminado;
    }

    private Nodo<K, V> insertar(Nodo<K, V> n, K clave, V valor) {
        if (n == null) {
            insertado = true;
            return new Nodo<>(clave, valor);
        }
        int c = clave.compareTo(n.clave);
        if (c < 0) {
            n.izquierdo = insertar(n.izquierdo, clave, valor);
        } else if (c > 0) {
            n.derecho = insertar(n.derecho, clave, valor);
        } else {
            return n;
        }
        return balancear(n);
    }

    private Nodo<K, V> eliminar(Nodo<K, V> n, K clave) {
        if (n == null) {
            return null;
        }
        int c = clave.compareTo(n.clave);
        if (c < 0) {
            n.izquierdo = eliminar(n.izquierdo, clave);
        } else if (c > 0) {
            n.derecho = eliminar(n.derecho, clave);
        } else {
            eliminado = n.valor;
            if (n.izquierdo == null) {
                return n.derecho;
            }
            if (n.derecho == null) {
                return n.izquierdo;
            }
            // tiene dos hijos: se reemplaza por el menor de la derecha
            Nodo<K, V> sucesor = n.derecho;
            while (sucesor.izquierdo != null) {
                sucesor = sucesor.izquierdo;
            }
            V guardado = eliminado;
            Nodo<K, V> reemplazo = new Nodo<>(sucesor.clave, sucesor.valor);
            reemplazo.izquierdo = n.izquierdo;
            reemplazo.derecho = eliminar(n.derecho, sucesor.clave);
            eliminado = guardado;
            n = reemplazo;
        }
        return balancear(n);
    }

    // si un lado queda mas alto por 2 se rota
    private Nodo<K, V> balancear(Nodo<K, V> n) {
        actualizarAltura(n);
        int factor = altura(n.izquierdo) - altura(n.derecho);
        if (factor > 1) {
            if (altura(n.izquierdo.izquierdo) < altura(n.izquierdo.derecho)) {
                n.izquierdo = rotarIzquierda(n.izquierdo);
            }
            return rotarDerecha(n);
        }
        if (factor < -1) {
            if (altura(n.derecho.derecho) < altura(n.derecho.izquierdo)) {
                n.derecho = rotarDerecha(n.derecho);
            }
            return rotarIzquierda(n);
        }
        return n;
    }

    private Nodo<K, V> rotarDerecha(Nodo<K, V> y) {
        Nodo<K, V> x = y.izquierdo;
        y.izquierdo = x.derecho;
        x.derecho = y;
        actualizarAltura(y);
        actualizarAltura(x);
        return x;
    }

    private Nodo<K, V> rotarIzquierda(Nodo<K, V> x) {
        Nodo<K, V> y = x.derecho;
        x.derecho = y.izquierdo;
        y.izquierdo = x;
        actualizarAltura(x);
        actualizarAltura(y);
        return y;
    }

    private int altura(Nodo<K, V> n) {
        if (n == null) {
            return 0;
        }
        return n.altura;
    }

    private void actualizarAltura(Nodo<K, V> n) {
        n.altura = 1 + Math.max(altura(n.izquierdo), altura(n.derecho));
    }

    private void enOrden(Nodo<K, V> n, ArrayList<V> lista) {
        if (n == null) {
            return;
        }
        enOrden(n.izquierdo, lista);
        lista.add(n.valor);
        enOrden(n.derecho, lista);
    }

    private void rango(Nodo<K, V> n, K desde, K hasta, ArrayList<V> lista) {
        if (n == null) {
            return;
        }
        if (desde.compareTo(n.clave) < 0) {
            rango(n.izquierdo, desde, hasta, lista);
        }
        if (desde.compareTo(n.clave) <= 0 && hasta.compareTo(n.clave) >= 0) {
            lista.add(n.valor);
        }
        if (hasta.compareTo(n.clave) > 0) {
            rango(n.derecho, desde, hasta, lista);
        }
    }
}
