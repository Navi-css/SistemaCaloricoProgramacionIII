package sistemacalorico.modelo;

import java.util.ArrayList;

// plan alimenticio del usuario dividido en desayuno, almuerzo y cena
public class PlanAlimenticio {

    // un alimento del plan con sus porciones
    public static class ItemPlan {
        private Alimento alimento;
        private double porciones;

        public ItemPlan(Alimento alimento, double porciones) {
            this.alimento = alimento;
            this.porciones = porciones;
        }

        public double calcularCalorias() {
            return alimento.getCaloriasPorPorcion() * porciones;
        }

        public Alimento getAlimento() {
            return alimento;
        }

        public double getPorciones() {
            return porciones;
        }
    }

    private ArrayList<ItemPlan> desayuno;
    private ArrayList<ItemPlan> almuerzo;
    private ArrayList<ItemPlan> cena;

    public PlanAlimenticio() {
        desayuno = new ArrayList<>();
        almuerzo = new ArrayList<>();
        cena = new ArrayList<>();
    }

    // tiempoComida: 0 = desayuno, 1 = almuerzo, 2 = cena
    public void agregarItem(int tiempoComida, Alimento alimento, double porciones) {
        obtenerLista(tiempoComida).add(new ItemPlan(alimento, porciones));
    }

    // quita el item de esa posicion, si la posicion no existe devuelve null
    public ItemPlan quitarItem(int tiempoComida, int indice) {
        ArrayList<ItemPlan> lista = obtenerLista(tiempoComida);
        if (indice >= 0 && indice < lista.size()) {
            return lista.remove(indice);
        }
        return null;
    }

    // vuelve a poner un item en su posicion, lo usa deshacer
    public void insertarItem(int tiempoComida, int indice, ItemPlan item) {
        ArrayList<ItemPlan> lista = obtenerLista(tiempoComida);
        int posicion = Math.max(0, Math.min(indice, lista.size()));
        lista.add(posicion, item);
    }

    // quita el ultimo item, para deshacer un agregado
    public void quitarUltimoItem(int tiempoComida) {
        ArrayList<ItemPlan> lista = obtenerLista(tiempoComida);
        if (!lista.isEmpty()) {
            lista.remove(lista.size() - 1);
        }
    }

    public ArrayList<ItemPlan> obtenerLista(int tiempoComida) {
        if (tiempoComida == 0) {
            return desayuno;
        }
        if (tiempoComida == 1) {
            return almuerzo;
        }
        return cena;
    }

    public double calcularTotalCalorias() {
        return calcularCaloriasTiempo(desayuno) + calcularCaloriasTiempo(almuerzo) + calcularCaloriasTiempo(cena);
    }

    private double calcularCaloriasTiempo(ArrayList<ItemPlan> lista) {
        double suma = 0;
        for (ItemPlan item : lista) {
            suma += item.calcularCalorias();
        }
        return suma;
    }

    private void formatearTiempo(StringBuilder sb, String etiqueta, ArrayList<ItemPlan> lista) {
        sb.append("  ").append(etiqueta).append(":\n");
        if (lista.isEmpty()) {
            sb.append("    (sin alimentos)\n");
            return;
        }
        for (ItemPlan item : lista) {
            sb.append(String.format("    %-12s  %.1f porcion(es)  ->  %.0f kcal%n",
                    item.getAlimento().getNombre(), item.getPorciones(), item.calcularCalorias()));
        }
        sb.append(String.format("    subtotal: %.0f kcal%n", calcularCaloriasTiempo(lista)));
    }

    public String formatearPlan() {
        StringBuilder sb = new StringBuilder();
        sb.append("plan alimenticio:\n");
        formatearTiempo(sb, "desayuno", desayuno);
        formatearTiempo(sb, "almuerzo", almuerzo);
        formatearTiempo(sb, "cena", cena);
        sb.append(String.format("total del plan: %.0f kcal%n", calcularTotalCalorias()));
        return sb.toString();
    }

    // el plan esta completo si cada comida tiene al menos un alimento
    public boolean estaCompleto() {
        return !desayuno.isEmpty() && !almuerzo.isEmpty() && !cena.isEmpty();
    }

    public ArrayList<ItemPlan> getDesayuno() {
        return desayuno;
    }

    public ArrayList<ItemPlan> getAlmuerzo() {
        return almuerzo;
    }

    public ArrayList<ItemPlan> getCena() {
        return cena;
    }
}
