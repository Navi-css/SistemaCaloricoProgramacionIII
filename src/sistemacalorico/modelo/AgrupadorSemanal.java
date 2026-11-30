package sistemacalorico.modelo;

import java.util.ArrayList;

// agrupa el historial en semanas en una sola pasada
// como el historial sale del arbol avl ya viene ordenado por fecha,
// solo se cierra la semana cuando cambia el numero de bloque
public class AgrupadorSemanal {

    // una semana es valida si tiene al menos 3 registros
    public static final int MIN_REGISTROS_SEMANA_VALIDA = 3;

    private AgrupadorSemanal() {
    }

    public static class Semana {
        public int bloque;
        public ArrayList<RegistroDiario> registros;

        Semana(int bloque) {
            this.bloque = bloque;
            this.registros = new ArrayList<>();
        }

        public boolean esValida() {
            return registros.size() >= MIN_REGISTROS_SEMANA_VALIDA;
        }

        public double promedioPeso() {
            return AgrupadorSemanal.promedioPeso(registros);
        }
    }

    // todas las semanas en orden cronologico
    public static ArrayList<Semana> agrupar(ArrayList<RegistroDiario> registrosOrdenados) {
        ArrayList<Semana> semanas = new ArrayList<>();
        Semana actual = null;
        for (RegistroDiario r : registrosOrdenados) {
            int bloque = r.obtenerBloqueSemana();
            if (actual == null || actual.bloque != bloque) {
                actual = new Semana(bloque);
                semanas.add(actual);
            }
            actual.registros.add(r);
        }
        return semanas;
    }

    // solo las semanas validas
    public static ArrayList<Semana> semanasValidas(ArrayList<RegistroDiario> registrosOrdenados) {
        ArrayList<Semana> validas = new ArrayList<>();
        for (Semana s : agrupar(registrosOrdenados)) {
            if (s.esValida()) {
                validas.add(s);
            }
        }
        return validas;
    }

    public static double promedioPeso(ArrayList<RegistroDiario> registros) {
        if (registros.isEmpty()) {
            return 0;
        }
        double suma = 0;
        for (RegistroDiario r : registros) {
            suma += r.getPesoDia();
        }
        return suma / registros.size();
    }
}
