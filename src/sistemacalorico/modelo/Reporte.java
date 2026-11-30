package sistemacalorico.modelo;

import java.util.ArrayList;

// analisis semanal y reporte de progreso del usuario
public class Reporte {

    // si baja menos del 0,5 % en la semana se recomienda reducir 5 % las calorias
    public static final double UMBRAL_VARIACION_SEMANAL = 0.005;
    public static final double FACTOR_REDUCCION_CALORICA = 0.95;

    private Usuario usuario;
    private ArrayList<GrupoSemanal> semanas;

    // registros de una semana junto con el promedio de la semana anterior
    private static class GrupoSemanal {
        int numeroSemana;
        ArrayList<RegistroDiario> registros;
        double promedioAnterior;

        GrupoSemanal(int numeroSemana, ArrayList<RegistroDiario> registros, double promedioAnterior) {
            this.numeroSemana = numeroSemana;
            this.registros = registros;
            this.promedioAnterior = promedioAnterior;
        }

        double calcularPromedio() {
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

    public Reporte(Usuario usuario) {
        this.usuario = usuario;
        this.semanas = new ArrayList<>();
    }

    public void agregarGrupo(int numeroSemana, ArrayList<RegistroDiario> registros, double promedioAnterior) {
        semanas.add(new GrupoSemanal(numeroSemana, registros, promedioAnterior));
    }

    private GrupoSemanal buscarGrupo(int numeroSemana) {
        for (GrupoSemanal g : semanas) {
            if (g.numeroSemana == numeroSemana) {
                return g;
            }
        }
        return null;
    }

    public String formatearAnalisisSemanal(int numeroSemana, double caloriasActuales) {
        GrupoSemanal grupo = buscarGrupo(numeroSemana);
        if (grupo == null) {
            return "no hay datos para la semana " + numeroSemana + ".\n";
        }

        StringBuilder sb = new StringBuilder();
        double promedioActual = grupo.calcularPromedio();
        sb.append("analisis semanal - semana ").append(numeroSemana).append("\n");
        sb.append("registros incluidos (").append(grupo.registros.size()).append("):\n");
        for (RegistroDiario r : grupo.registros) {
            sb.append(r.formatear()).append("\n");
        }
        sb.append(String.format("promedio de peso esta semana : %.2f kg%n", promedioActual));

        double ant = grupo.promedioAnterior;
        if (ant > 0) {
            sb.append(String.format("promedio semana anterior     : %.2f kg%n", ant));
            double variacion = ((ant - promedioActual) / ant) * 100;
            sb.append(String.format("variacion porcentual         : %.3f%%%n", variacion));
        } else {
            sb.append("promedio semana anterior     : (no disponible)\n");
        }
        sb.append("recomendacion: ").append(evaluarAjuste(grupo, caloriasActuales)).append("\n");
        return sb.toString();
    }

    // recomendacion de ajuste para una semana
    private String evaluarAjuste(GrupoSemanal grupo, double caloriasActuales) {
        double promedioActual = grupo.calcularPromedio();
        if (promedioActual == 0) {
            return "no hay datos suficientes para evaluar.";
        }
        double ant = grupo.promedioAnterior;
        if (ant <= 0) {
            return "no hay semana anterior para comparar. manten tus calorias: "
                    + String.format("%.0f", caloriasActuales) + " kcal.";
        }
        double variacion = (ant - promedioActual) / ant;
        if (variacion >= UMBRAL_VARIACION_SEMANAL) {
            return "vas bien. manten tus calorias actuales: "
                    + String.format("%.0f", caloriasActuales) + " kcal.";
        } else {
            double nuevas = caloriasActuales * FACTOR_REDUCCION_CALORICA;
            return "se recomienda reducir tus calorias a "
                    + String.format("%.0f", nuevas) + " kcal (-5%).";
        }
    }

    public String getRecomendacion(int numeroSemana, double caloriasActuales) {
        GrupoSemanal g = buscarGrupo(numeroSemana);
        if (g == null) {
            return "semana no encontrada.";
        }
        return evaluarAjuste(g, caloriasActuales);
    }

    // true si en esa semana bajo al menos el 0,5 %
    public boolean semanaTieneBajaPeso(int numeroSemana) {
        GrupoSemanal g = buscarGrupo(numeroSemana);
        if (g == null || g.promedioAnterior <= 0) {
            return false;
        }
        double variacion = (g.promedioAnterior - g.calcularPromedio()) / g.promedioAnterior;
        return variacion >= UMBRAL_VARIACION_SEMANAL;
    }

    // textos de variacion y recomendacion corta de un grupo
    private String textoVariacion(GrupoSemanal g) {
        double prom = g.calcularPromedio();
        double ant = g.promedioAnterior;
        if (ant <= 0) {
            return "ninguna";
        }
        return String.format("%+.3f%%", ((ant - prom) / ant) * 100);
    }

    private String recomendacionCorta(GrupoSemanal g) {
        double prom = g.calcularPromedio();
        double ant = g.promedioAnterior;
        if (ant <= 0) {
            return "primera semana";
        }
        if ((ant - prom) / ant >= UMBRAL_VARIACION_SEMANAL) {
            return "mantener calorias";
        }
        return "reducir 5%";
    }

    public String formatearReporte() {
        StringBuilder sb = new StringBuilder();
        sb.append("reporte de progreso - ").append(usuario.getNombre()).append("\n");
        sb.append(String.format("peso inicial          : %.1f kg%n", usuario.getPesoInicial()));
        sb.append(String.format("peso objetivo         : %.1f kg%n", usuario.getPesoObjetivo()));
        sb.append(String.format("calorias diarias act. : %.0f kcal%n", usuario.getCaloriasActuales()));
        sb.append("\n");

        if (semanas.isEmpty()) {
            sb.append("no hay analisis semanales registrados.\n");
        } else {
            sb.append("historial semanal:\n");
            sb.append(String.format("%-8s  %-12s  %-12s  %-10s  %-30s%n",
                    "semana", "prom. peso", "prom. ant.", "variacion", "recomendacion"));
            for (GrupoSemanal g : semanas) {
                String anterior = "n/a";
                if (g.promedioAnterior > 0) {
                    anterior = String.format("%.2f", g.promedioAnterior);
                }
                sb.append(String.format("%-8d  %-12.2f  %-12s  %-10s  %-30s%n",
                        g.numeroSemana, g.calcularPromedio(), anterior, textoVariacion(g), recomendacionCorta(g)));
            }
        }
        sb.append("\n");
        return sb.toString();
    }

    public String formatearConsultaObjetivo() {
        ArrayList<RegistroDiario> registros = usuario.getRegistros();

        double pesoActual = usuario.getPesoInicial();
        if (!registros.isEmpty()) {
            pesoActual = registros.get(registros.size() - 1).getPesoDia();
        }
        double pesoInicial = usuario.getPesoInicial();
        double pesoObjetivo = usuario.getPesoObjetivo();
        double totalAPerder = pesoInicial - pesoObjetivo;

        StringBuilder sb = new StringBuilder();
        sb.append("estado del objetivo\n");
        sb.append(String.format("peso actual   : %.1f kg%n", pesoActual));
        sb.append(String.format("peso objetivo : %.1f kg%n", pesoObjetivo));
        sb.append(String.format("diferencia    : %.1f kg%n", pesoActual - pesoObjetivo));

        if (totalAPerder <= 0) {
            sb.append("el peso objetivo es mayor o igual al peso actual. revisa tu objetivo.\n");
            return sb.toString();
        }

        double perdido = pesoInicial - pesoActual;
        double porcentajeAvance = Math.min(Math.max((perdido / totalAPerder) * 100, 0), 100);
        int semanasTranscurridas = AgrupadorSemanal.semanasValidas(registros).size();

        if (semanasTranscurridas > 0 && perdido > 0) {
            double ritmoSemanal = perdido / semanasTranscurridas;
            double pesoRestante = pesoActual - pesoObjetivo;
            if (pesoRestante <= 0) {
                sb.append("ya alcanzaste tu peso objetivo.\n");
            } else if (ritmoSemanal > 0) {
                int semanasRestantes = (int) Math.ceil(pesoRestante / ritmoSemanal);
                sb.append(String.format("%nritmo actual          : %.2f kg/semana%n", ritmoSemanal));
                sb.append("semanas restantes est.: ").append(semanasRestantes).append(" semana(s)\n");
            }
        } else {
            sb.append("ingresa mas registros para obtener una estimacion de tiempo.\n");
        }

        sb.append("\n");
        if (porcentajeAvance >= 75) {
            sb.append("excelente. estas muy cerca de alcanzar tu meta.\n");
        } else if (porcentajeAvance >= 50) {
            sb.append("vas a mitad de camino. cada dia cuenta.\n");
        } else if (porcentajeAvance >= 25) {
            sb.append("buen comienzo. la consistencia es la clave del exito.\n");
        } else {
            sb.append("cada pequeno paso cuenta. manten el rumbo.\n");
        }
        return sb.toString();
    }

    // fila de una semana para llenar la tabla del reporte en la ventana
    public static class FilaSemanal {
        private int numeroSemana;
        private double promedioPeso;
        private double promedioAnterior;
        private String variacionTexto;
        private String recomendacionCorta;

        private FilaSemanal(int numeroSemana, double promedioPeso, double promedioAnterior,
                            String variacionTexto, String recomendacionCorta) {
            this.numeroSemana = numeroSemana;
            this.promedioPeso = promedioPeso;
            this.promedioAnterior = promedioAnterior;
            this.variacionTexto = variacionTexto;
            this.recomendacionCorta = recomendacionCorta;
        }

        public int getNumeroSemana() {
            return numeroSemana;
        }

        public double getPromedioPeso() {
            return promedioPeso;
        }

        public double getPromedioAnterior() {
            return promedioAnterior;
        }

        public boolean tienePromedioAnterior() {
            return promedioAnterior > 0;
        }

        public String getVariacionTexto() {
            return variacionTexto;
        }

        public String getRecomendacionCorta() {
            return recomendacionCorta;
        }
    }

    public ArrayList<FilaSemanal> obtenerFilasResumen() {
        ArrayList<FilaSemanal> filas = new ArrayList<>();
        for (GrupoSemanal g : semanas) {
            filas.add(new FilaSemanal(g.numeroSemana, g.calcularPromedio(), g.promedioAnterior,
                    textoVariacion(g), recomendacionCorta(g)));
        }
        return filas;
    }

    public double getPromedioPeso(int numeroSemana) {
        GrupoSemanal g = buscarGrupo(numeroSemana);
        if (g == null) {
            return 0;
        }
        return g.calcularPromedio();
    }

    public double getPromedioAnterior(int numeroSemana) {
        GrupoSemanal g = buscarGrupo(numeroSemana);
        if (g == null) {
            return 0;
        }
        return g.promedioAnterior;
    }

    public boolean tieneSemana(int numeroSemana) {
        return buscarGrupo(numeroSemana) != null;
    }

    public Usuario getUsuario() {
        return usuario;
    }
}
