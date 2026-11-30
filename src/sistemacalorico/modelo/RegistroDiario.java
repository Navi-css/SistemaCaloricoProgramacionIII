package sistemacalorico.modelo;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;

// registro de un dia: fecha, peso y lo que se comio
public class RegistroDiario {

    // fecha base para calcular el numero de semana (bloques de 7 dias)
    private static final LocalDate FECHA_REFERENCIA = LocalDate.of(2000, 1, 1);

    // alimento del catalogo que se comio con sus porciones reales
    // sirve tanto para lo del plan como para los extras del catalogo
    public static class ItemConsumido {
        private Alimento alimento;
        private double porciones;

        public ItemConsumido(Alimento alimento, double porciones) {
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

        @Override
        public String toString() {
            return String.format("catálogo: %s x %.1f = %.0f kcal", alimento.getNombre(), porciones, calcularCalorias());
        }
    }

    // extra que no esta en el catalogo: nombre libre y calorias escritas a mano
    // solo se guarda en este registro, no se agrega al catalogo
    public static class ExtraLibre {
        private String nombre;
        private double porciones;
        private double caloriasPorPorcion;

        public ExtraLibre(String nombre, double porciones, double caloriasPorPorcion) {
            this.nombre = nombre;
            this.porciones = porciones;
            this.caloriasPorPorcion = caloriasPorPorcion;
        }

        public double calcularCalorias() {
            return caloriasPorPorcion * porciones;
        }

        public String getNombre() {
            return nombre;
        }

        public double getPorciones() {
            return porciones;
        }

        public double getCaloriasPorPorcion() {
            return caloriasPorPorcion;
        }

        @Override
        public String toString() {
            return String.format("libre: %s x %.1f = %.0f kcal", nombre, porciones, calcularCalorias());
        }
    }

    private LocalDate fecha;
    private double pesoDia;
    private ArrayList<ItemConsumido> itemsDelPlanConsumidos; // lo del plan que si se comio
    private ArrayList<ItemConsumido> itemsExtra;             // extras del catalogo
    private ArrayList<ExtraLibre> extrasLibres;              // extras escritos a mano
    private double caloriasConsumidas;

    // constructor simple: solo el total de calorias, sin detalle
    // lo usan el dia 1 automatico y los datos de ejemplo
    public RegistroDiario(LocalDate fecha, double pesoDia, double caloriasConsumidas) {
        this.fecha = fecha;
        this.pesoDia = pesoDia;
        this.itemsDelPlanConsumidos = new ArrayList<>();
        this.itemsExtra = new ArrayList<>();
        this.extrasLibres = new ArrayList<>();
        this.caloriasConsumidas = caloriasConsumidas;
    }

    // constructor con detalle: el total se calcula sumando las tres listas
    public RegistroDiario(LocalDate fecha, double pesoDia,
                          ArrayList<ItemConsumido> itemsDelPlanConsumidos,
                          ArrayList<ItemConsumido> itemsExtra,
                          ArrayList<ExtraLibre> extrasLibres) {
        this.fecha = fecha;
        this.pesoDia = pesoDia;
        this.itemsDelPlanConsumidos = new ArrayList<>(itemsDelPlanConsumidos);
        this.itemsExtra = new ArrayList<>(itemsExtra);
        this.extrasLibres = new ArrayList<>(extrasLibres);
        this.caloriasConsumidas = sumarCaloriasItems(this.itemsDelPlanConsumidos)
                + sumarCaloriasItems(this.itemsExtra)
                + sumarCaloriasLibres(this.extrasLibres);
    }

    private static double sumarCaloriasItems(ArrayList<ItemConsumido> items) {
        double suma = 0;
        for (ItemConsumido item : items) {
            suma += item.calcularCalorias();
        }
        return suma;
    }

    private static double sumarCaloriasLibres(ArrayList<ExtraLibre> extras) {
        double suma = 0;
        for (ExtraLibre extra : extras) {
            suma += extra.calcularCalorias();
        }
        return suma;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public double getPesoDia() {
        return pesoDia;
    }

    public double getCaloriasConsumidas() {
        return caloriasConsumidas;
    }

    // true si el registro tiene el detalle de alimentos
    public boolean tieneDetalleAlimentos() {
        return !itemsDelPlanConsumidos.isEmpty() || !itemsExtra.isEmpty() || !extrasLibres.isEmpty();
    }

    public ArrayList<ItemConsumido> getItemsDelPlanConsumidos() {
        return itemsDelPlanConsumidos;
    }

    public ArrayList<ItemConsumido> getItemsExtra() {
        return itemsExtra;
    }

    public ArrayList<ExtraLibre> getExtrasLibres() {
        return extrasLibres;
    }

    // dias desde la fecha base divididos para 7 = numero de semana
    public int obtenerBloqueSemana() {
        long dias = ChronoUnit.DAYS.between(FECHA_REFERENCIA, fecha);
        return (int) (dias / 7);
    }

    public String formatear() {
        String resumen = String.format("  fecha: %-12s | peso: %6.1f kg | calorias: %7.0f kcal",
                fecha, pesoDia, caloriasConsumidas);
        if (!tieneDetalleAlimentos()) {
            return resumen;
        }
        StringBuilder sb = new StringBuilder(resumen).append("\n");
        if (!itemsDelPlanConsumidos.isEmpty()) {
            sb.append("      del plan cumplido:\n");
            for (ItemConsumido item : itemsDelPlanConsumidos) {
                sb.append(String.format("        %-12s  %.1f porcion(es)  ->  %.0f kcal%n",
                        item.getAlimento().getNombre(), item.getPorciones(), item.calcularCalorias()));
            }
        }
        if (!itemsExtra.isEmpty()) {
            sb.append("      extras del catalogo (fuera del plan):\n");
            for (ItemConsumido item : itemsExtra) {
                sb.append(String.format("        %-12s  %.1f porcion(es)  ->  %.0f kcal%n",
                        item.getAlimento().getNombre(), item.getPorciones(), item.calcularCalorias()));
            }
        }
        if (!extrasLibres.isEmpty()) {
            sb.append("      extras libres (calorias anotadas a mano):\n");
            for (ExtraLibre extra : extrasLibres) {
                sb.append(String.format("        %-12s  %.1f porcion(es)  ->  %.0f kcal%n",
                        extra.getNombre(), extra.getPorciones(), extra.calcularCalorias()));
            }
        }
        return sb.toString();
    }

    // resultado de comparar las calorias del dia con la meta del usuario
    public static class ResultadoCumplimiento {
        // margen de 30 kcal para decir que si cumple
        public static final double TOLERANCIA_KCAL = 30.0;

        private double caloriasConsumidas;
        private double metaCalorica;
        private double diferencia; // positivo = exceso, negativo = falto

        private ResultadoCumplimiento(double caloriasConsumidas, double metaCalorica, double diferencia) {
            this.caloriasConsumidas = caloriasConsumidas;
            this.metaCalorica = metaCalorica;
            this.diferencia = diferencia;
        }

        public double getCaloriasConsumidas() {
            return caloriasConsumidas;
        }

        public double getMetaCalorica() {
            return metaCalorica;
        }

        public double getDiferencia() {
            return diferencia;
        }

        public boolean cumple() {
            return Math.abs(diferencia) <= TOLERANCIA_KCAL;
        }

        public boolean seExcedio() {
            return diferencia > TOLERANCIA_KCAL;
        }

        public boolean leFalto() {
            return diferencia < -TOLERANCIA_KCAL;
        }

        public double getExceso() {
            if (seExcedio()) {
                return diferencia;
            }
            return 0.0;
        }

        public double getFaltante() {
            if (leFalto()) {
                return -diferencia;
            }
            return 0.0;
        }

        public String formatear() {
            if (cumple()) {
                return String.format(
                        "cumple el plan alimenticio: consumio %.0f kcal (meta: %.0f kcal, diferencia de %+.0f kcal, dentro del margen de %.0f kcal).",
                        caloriasConsumidas, metaCalorica, diferencia, TOLERANCIA_KCAL);
            } else if (seExcedio()) {
                return String.format(
                        "no cumple el plan alimenticio: se excedio en %.0f kcal (consumio %.0f kcal de una meta de %.0f kcal).",
                        getExceso(), caloriasConsumidas, metaCalorica);
            } else {
                return String.format(
                        "no cumple el plan alimenticio: le faltaron %.0f kcal (consumio %.0f kcal de una meta de %.0f kcal).",
                        getFaltante(), caloriasConsumidas, metaCalorica);
            }
        }
    }

    // compara las calorias del dia con la meta que se le pase
    public ResultadoCumplimiento evaluarCumplimiento(double metaCalorica) {
        double diferencia = caloriasConsumidas - metaCalorica;
        return new ResultadoCumplimiento(caloriasConsumidas, metaCalorica, diferencia);
    }

    @Override
    public String toString() {
        return "registro del " + fecha + ": " + pesoDia + " kg, " + String.format("%.0f", caloriasConsumidas) + " kcal";
    }
}
