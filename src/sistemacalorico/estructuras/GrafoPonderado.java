package sistemacalorico.estructuras;

import java.util.ArrayList;
import java.util.Comparator;

// grafo no dirigido y con pesos, guardado con listas de adyacencia
// el indice de cada vertice se busca en un arbol avl
// recorridos: anchura con cola, profundidad con pila y dijkstra con cola de prioridad
// se usa en el grafo de sustitucion de alimentos
public class GrafoPonderado {

    // arista de la lista de adyacencia
    private static class Arista {
        int destino;
        double peso;
        Arista siguiente;

        Arista(int destino, double peso, Arista siguiente) {
            this.destino = destino;
            this.peso = peso;
            this.siguiente = siguiente;
        }
    }

    // resultado de dijkstra: distancia minima y vertice anterior de cada uno
    public static class CaminosMinimos {
        public String origen;
        private double[] distancia;
        private int[] previo;
        private GrafoPonderado grafo;

        private CaminosMinimos(GrafoPonderado grafo, String origen, double[] distancia, int[] previo) {
            this.grafo = grafo;
            this.origen = origen;
            this.distancia = distancia;
            this.previo = previo;
        }

        public double distanciaA(String destino) {
            int i = grafo.indiceDe(destino);
            if (i < 0) {
                return Double.POSITIVE_INFINITY;
            }
            return distancia[i];
        }

        // arma la ruta desde el origen, con una pila para darle la vuelta
        public ArrayList<String> rutaHacia(String destino) {
            ArrayList<String> ruta = new ArrayList<>();
            int i = grafo.indiceDe(destino);
            if (i < 0 || Double.isInfinite(distancia[i])) {
                return ruta;
            }
            Pila<String> pila = new Pila<>();
            for (int v = i; v != -1; v = previo[v]) {
                pila.apilar(grafo.etiquetas[v]);
            }
            while (!pila.estaVacia()) {
                ruta.add(pila.desapilar());
            }
            return ruta;
        }
    }

    private String[] etiquetas = new String[8];
    private Arista[] adyacencia = new Arista[8];
    private int cantidadVertices;
    private int cantidadAristas;
    private ArbolAVL<String, Integer> indice = new ArbolAVL<>();

    public int agregarVertice(String etiqueta) {
        Integer existente = indice.buscar(etiqueta);
        if (existente != null) {
            return existente;
        }
        // si se llenan los arreglos se duplican
        if (cantidadVertices == etiquetas.length) {
            String[] e = new String[etiquetas.length * 2];
            Arista[] a = new Arista[adyacencia.length * 2];
            System.arraycopy(etiquetas, 0, e, 0, cantidadVertices);
            System.arraycopy(adyacencia, 0, a, 0, cantidadVertices);
            etiquetas = e;
            adyacencia = a;
        }
        etiquetas[cantidadVertices] = etiqueta;
        indice.insertar(etiqueta, cantidadVertices);
        cantidadVertices++;
        return cantidadVertices - 1;
    }

    public void agregarArista(String a, String b, double peso) {
        if (peso < 0) {
            throw new IllegalArgumentException("el peso de una arista no puede ser negativo.");
        }
        int i = agregarVertice(a);
        int j = agregarVertice(b);
        if (i == j || existeArista(i, j)) {
            return;
        }
        // como no es dirigido se agrega en los dos sentidos
        adyacencia[i] = new Arista(j, peso, adyacencia[i]);
        adyacencia[j] = new Arista(i, peso, adyacencia[j]);
        cantidadAristas++;
    }

    public int cantidadVertices() {
        return cantidadVertices;
    }

    public int cantidadAristas() {
        return cantidadAristas;
    }

    public int indiceDe(String etiqueta) {
        Integer i = indice.buscar(etiqueta);
        if (i == null) {
            return -1;
        }
        return i;
    }

    public ArrayList<String> vecinos(String etiqueta) {
        ArrayList<String> lista = new ArrayList<>();
        int i = indiceDe(etiqueta);
        if (i < 0) {
            return lista;
        }
        for (Arista a = adyacencia[i]; a != null; a = a.siguiente) {
            lista.add(etiquetas[a.destino]);
        }
        return lista;
    }

    // recorrido en anchura (por niveles) usando una cola
    public ArrayList<String> recorridoAnchura(String origen) {
        ArrayList<String> orden = new ArrayList<>();
        int s = indiceDe(origen);
        if (s < 0) {
            return orden;
        }
        boolean[] visitado = new boolean[cantidadVertices];
        Cola<Integer> cola = new Cola<>();
        visitado[s] = true;
        cola.encolar(s);
        while (!cola.estaVacia()) {
            int v = cola.desencolar();
            orden.add(etiquetas[v]);
            for (Arista a = adyacencia[v]; a != null; a = a.siguiente) {
                if (!visitado[a.destino]) {
                    visitado[a.destino] = true;
                    cola.encolar(a.destino);
                }
            }
        }
        return orden;
    }

    // recorrido en profundidad usando una pila
    public ArrayList<String> recorridoProfundidad(String origen) {
        ArrayList<String> orden = new ArrayList<>();
        int s = indiceDe(origen);
        if (s < 0) {
            return orden;
        }
        boolean[] visitado = new boolean[cantidadVertices];
        Pila<Integer> pila = new Pila<>();
        pila.apilar(s);
        while (!pila.estaVacia()) {
            int v = pila.desapilar();
            if (visitado[v]) {
                continue;
            }
            visitado[v] = true;
            orden.add(etiquetas[v]);
            for (Arista a = adyacencia[v]; a != null; a = a.siguiente) {
                if (!visitado[a.destino]) {
                    pila.apilar(a.destino);
                }
            }
        }
        return orden;
    }

    // dijkstra: en la cola se guardan pares {distancia, vertice}
    public CaminosMinimos dijkstra(String origen) {
        double[] dist = new double[cantidadVertices];
        int[] previo = new int[cantidadVertices];
        for (int i = 0; i < cantidadVertices; i++) {
            dist[i] = Double.POSITIVE_INFINITY;
            previo[i] = -1;
        }
        int s = indiceDe(origen);
        if (s < 0) {
            return new CaminosMinimos(this, origen, dist, previo);
        }
        dist[s] = 0;
        ColaPrioridad<double[]> cp = new ColaPrioridad<>(new Comparator<double[]>() {
            @Override
            public int compare(double[] x, double[] y) {
                return Double.compare(x[0], y[0]);
            }
        });
        cp.insertar(new double[]{0, s});
        while (!cp.estaVacia()) {
            double[] actual = cp.extraer();
            int v = (int) actual[1];
            // si ya se encontro una distancia menor se ignora
            if (actual[0] > dist[v]) {
                continue;
            }
            for (Arista a = adyacencia[v]; a != null; a = a.siguiente) {
                double nueva = dist[v] + a.peso;
                if (nueva < dist[a.destino]) {
                    dist[a.destino] = nueva;
                    previo[a.destino] = v;
                    cp.insertar(new double[]{nueva, a.destino});
                }
            }
        }
        return new CaminosMinimos(this, origen, dist, previo);
    }

    private boolean existeArista(int i, int j) {
        for (Arista a = adyacencia[i]; a != null; a = a.siguiente) {
            if (a.destino == j) {
                return true;
            }
        }
        return false;
    }
}
