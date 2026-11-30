package sistemacalorico.modelo;

import java.util.ArrayList;

// alimento del catalogo con sus calorias por porcion
public class Alimento {

    private String nombre;
    private double caloriasPorPorcion;
    private GrupoAlimento grupo;

    public Alimento(String nombre, double caloriasPorPorcion, GrupoAlimento grupo) {
        this.nombre = nombre;
        this.caloriasPorPorcion = caloriasPorPorcion;
        this.grupo = grupo;
    }

    // catalogo fijo de alimentos del sistema
    public static ArrayList<Alimento> obtenerListaPredeterminada() {
        ArrayList<Alimento> lista = new ArrayList<>();
        lista.add(new Alimento("huevo", 78, GrupoAlimento.PROTEINA));
        lista.add(new Alimento("arroz", 206, GrupoAlimento.CEREAL));
        lista.add(new Alimento("pollo", 165, GrupoAlimento.PROTEINA));
        lista.add(new Alimento("carne", 250, GrupoAlimento.PROTEINA));
        lista.add(new Alimento("pan", 79, GrupoAlimento.CEREAL));
        lista.add(new Alimento("leche", 122, GrupoAlimento.LACTEO));
        lista.add(new Alimento("manzana", 95, GrupoAlimento.FRUTA));
        lista.add(new Alimento("platano", 105, GrupoAlimento.FRUTA));
        lista.add(new Alimento("ensalada", 20, GrupoAlimento.VERDURA));
        lista.add(new Alimento("pasta", 220, GrupoAlimento.CEREAL));
        lista.add(new Alimento("atun", 120, GrupoAlimento.PROTEINA));
        lista.add(new Alimento("queso", 113, GrupoAlimento.LACTEO));
        return lista;
    }

    // lista numerada del catalogo para mostrarla en los dialogos
    public static String formatearLista(ArrayList<Alimento> lista) {
        StringBuilder sb = new StringBuilder();
        sb.append("alimentos disponibles:\n");
        for (int i = 0; i < lista.size(); i++) {
            sb.append(String.format("  %2d. %-12s  %5.0f kcal/porcion%n",
                    (i + 1), lista.get(i).getNombre(), lista.get(i).getCaloriasPorPorcion()));
        }
        return sb.toString();
    }

    public String getNombre() {
        return nombre;
    }

    public double getCaloriasPorPorcion() {
        return caloriasPorPorcion;
    }

    public GrupoAlimento getGrupo() {
        return grupo;
    }

    @Override
    public String toString() {
        return nombre + " (" + String.format("%.0f", caloriasPorPorcion) + " kcal/porcion)";
    }
}
