package sistemacalorico.negocio;

import sistemacalorico.estructuras.ColaPrioridad;
import sistemacalorico.estructuras.GrafoPonderado;
import sistemacalorico.modelo.Alimento;

import java.util.ArrayList;
import java.util.Comparator;

// grafo de sustitucion de alimentos: cada alimento es un vertice
// dos alimentos parecidos se unen con una arista, el peso es la diferencia de
// calorias (mas una penalizacion si son de grupos distintos)
// cuando un dia se pasa de la meta, dijkstra busca los reemplazos mas cercanos
public class GrafoSustitucion {

    // costo extra por cambiar a un alimento de otro grupo
    public static final double PENALIZACION_ENTRE_GRUPOS = 50.0;

    // parejas de distinto grupo que si tienen sentido en la comida de aqui
    private static final String[][] EQUIVALENCIAS_CRUZADAS = {
            {"queso", "huevo"},
            {"huevo", "pan"},
            {"platano", "arroz"},
            {"platano", "pan"},
            {"manzana", "ensalada"},
    };

    public static class Sugerencia {
        public Alimento alimento;
        public double ahorroPorPorcion;
        public double distancia;
        public ArrayList<String> ruta;
        public boolean cubreExceso;

        Sugerencia(Alimento alimento, double ahorro, double distancia, ArrayList<String> ruta, boolean cubre) {
            this.alimento = alimento;
            this.ahorroPorPorcion = ahorro;
            this.distancia = distancia;
            this.ruta = ruta;
            this.cubreExceso = cubre;
        }
    }

    // primero el mas parecido (menor distancia) y si empatan el que mas ahorra
    private static final Comparator<Sugerencia> POR_DISTANCIA = new Comparator<Sugerencia>() {
        @Override
        public int compare(Sugerencia a, Sugerencia b) {
            if (a.distancia != b.distancia) {
                return Double.compare(a.distancia, b.distancia);
            }
            return Double.compare(b.ahorroPorPorcion, a.ahorroPorPorcion);
        }
    };

    private GrafoPonderado grafo = new GrafoPonderado();
    private ArrayList<Alimento> catalogo;

    public GrafoSustitucion(ArrayList<Alimento> catalogo) {
        this.catalogo = catalogo;
        for (Alimento a : catalogo) {
            grafo.agregarVertice(a.getNombre());
        }
        // aristas entre alimentos del mismo grupo
        for (int i = 0; i < catalogo.size(); i++) {
            for (int j = i + 1; j < catalogo.size(); j++) {
                Alimento a = catalogo.get(i);
                Alimento b = catalogo.get(j);
                if (a.getGrupo() == b.getGrupo()) {
                    unir(a, b, 0);
                }
            }
        }
        // aristas entre grupos distintos
        for (String[] par : EQUIVALENCIAS_CRUZADAS) {
            Alimento a = buscar(par[0]);
            Alimento b = buscar(par[1]);
            if (a != null && b != null) {
                unir(a, b, PENALIZACION_ENTRE_GRUPOS);
            }
        }
    }

    public GrafoPonderado getGrafo() {
        return grafo;
    }

    // sustitutos con menos calorias, del mas parecido al menos parecido
    // cubre el exceso si el ahorro por las porciones alcanza el exceso del dia
    public ArrayList<Sugerencia> sugerir(Alimento origen, double excesoKcal, double porciones, int maximo) {
        GrafoPonderado.CaminosMinimos caminos = grafo.dijkstra(origen.getNombre());
        ColaPrioridad<Sugerencia> candidatas = new ColaPrioridad<>(POR_DISTANCIA);
        for (Alimento a : catalogo) {
            if (a == origen || a.getCaloriasPorPorcion() >= origen.getCaloriasPorPorcion()) {
                continue;
            }
            double d = caminos.distanciaA(a.getNombre());
            if (Double.isInfinite(d)) {
                continue;
            }
            double ahorro = origen.getCaloriasPorPorcion() - a.getCaloriasPorPorcion();
            boolean cubre = ahorro * porciones >= excesoKcal;
            candidatas.insertar(new Sugerencia(a, ahorro, d, caminos.rutaHacia(a.getNombre()), cubre));
        }
        ArrayList<Sugerencia> resultado = new ArrayList<>();
        while (!candidatas.estaVacia() && resultado.size() < maximo) {
            resultado.add(candidatas.extraer());
        }
        return resultado;
    }

    public String formatearSugerencias(Alimento origen, double excesoKcal, double porciones, int maximo) {
        ArrayList<Sugerencia> lista = sugerir(origen, excesoKcal, porciones, maximo);
        StringBuilder sb = new StringBuilder();
        sb.append("sustitutos sugeridos para ").append(origen.getNombre())
                .append(String.format(", %.0f kcal por porcion, %.1f porcion(es):%n", origen.getCaloriasPorPorcion(), porciones));
        if (lista.isEmpty()) {
            sb.append("  no hay alimentos mas ligeros conectados en el grafo.\n");
            return sb.toString();
        }
        for (Sugerencia s : lista) {
            String nota = "";
            if (excesoKcal > 0) {
                if (s.cubreExceso) {
                    nota = ", cubre el exceso";
                } else {
                    nota = ", no alcanza solo";
                }
            }
            sb.append(String.format("  %-9s ahorra %4.0f kcal en total%s%n            ruta: %s%n",
                    s.alimento.getNombre(), s.ahorroPorPorcion * porciones, nota, String.join(" -> ", s.ruta)));
        }
        return sb.toString();
    }

    // alimentos alcanzables desde el origen, recorrido en anchura
    public ArrayList<String> alcanzables(Alimento origen) {
        return grafo.recorridoAnchura(origen.getNombre());
    }

    private void unir(Alimento a, Alimento b, double penalizacion) {
        double peso = Math.abs(a.getCaloriasPorPorcion() - b.getCaloriasPorPorcion()) + penalizacion;
        grafo.agregarArista(a.getNombre(), b.getNombre(), peso);
    }

    private Alimento buscar(String nombre) {
        for (Alimento a : catalogo) {
            if (a.getNombre().equals(nombre)) {
                return a;
            }
        }
        return null;
    }
}
