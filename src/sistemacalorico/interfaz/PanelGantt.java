package sistemacalorico.interfaz;

import sistemacalorico.planificacion.PoliticaPlanificacion;
import sistemacalorico.planificacion.ResultadoPlanificacion;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;

// diagrama de gantt: una fila por usuario y un bloque por cada tramo en que se proceso su reporte
// abajo va el eje de tiempo con las marcas de inicio y fin
public class PanelGantt extends JPanel {

    private static final Color[] COLORES = {
            new Color(66, 133, 244), new Color(52, 168, 83), new Color(251, 140, 0),
            new Color(171, 71, 188), new Color(0, 172, 193), new Color(229, 57, 53)};

    private ResultadoPlanificacion resultado;

    public PanelGantt() {
        setBackground(Color.WHITE);
    }

    public void setResultado(ResultadoPlanificacion resultado) {
        this.resultado = resultado;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        if (resultado == null || resultado.getSegmentos().isEmpty()) {
            g2.setColor(Color.GRAY);
            g2.drawString("elige una política para ver su diagrama", 20, getHeight() / 2);
            return;
        }

        // filas en el orden en que aparece cada tarea por primera vez
        ArrayList<String> ids = new ArrayList<>();
        ArrayList<String> nombres = new ArrayList<>();
        for (ResultadoPlanificacion.Segmento s : resultado.getSegmentos()) {
            if (!ids.contains(s.tarea.getId())) {
                ids.add(s.tarea.getId());
                nombres.add(s.tarea.getDescripcion());
            }
        }
        int izq = 120;
        int der = 20;
        int sup = 34;
        int inf = 26;
        int filas = ids.size();
        int altoFila = Math.max(16, Math.min(30, (getHeight() - sup - inf) / Math.max(1, filas)));
        int total = resultado.getTiempoTotal();
        double escala = (getWidth() - izq - der) / (double) total;

        // titulo con los promedios
        String politica = resultado.getPolitica().getEtiqueta();
        if (resultado.getPolitica() == PoliticaPlanificacion.ROUND_ROBIN) {
            politica += ", quantum " + resultado.getQuantum();
        }
        g2.setFont(new Font("SansSerif", Font.BOLD, 12));
        g2.setColor(Color.DARK_GRAY);
        g2.drawString(String.format("%s - espera promedio %.1f - respuesta promedio %.1f - %d cambios de contexto",
                politica, resultado.getEsperaPromedio(), resultado.getRespuestaPromedio(), resultado.getCambiosDeContexto()), 12, 20);

        // nombres de las filas
        g2.setFont(new Font("SansSerif", Font.PLAIN, 12));
        for (int f = 0; f < filas; f++) {
            int y = sup + f * altoFila;
            if (f % 2 == 0) {
                g2.setColor(new Color(247, 248, 250));
                g2.fillRect(izq, y, getWidth() - izq - der, altoFila);
            }
            g2.setColor(Color.DARK_GRAY);
            g2.drawString(nombres.get(f), 12, y + altoFila / 2 + 5);
        }

        // bloques de cada tramo
        ArrayList<Integer> marcas = new ArrayList<>();
        for (ResultadoPlanificacion.Segmento s : resultado.getSegmentos()) {
            int f = ids.indexOf(s.tarea.getId());
            int x1 = izq + (int) Math.round(s.inicio * escala);
            int x2 = izq + (int) Math.round(s.fin * escala);
            int y = sup + f * altoFila + 3;
            g2.setColor(COLORES[f % COLORES.length]);
            g2.fillRoundRect(x1, y, Math.max(2, x2 - x1 - 1), altoFila - 6, 4, 4);
            if (!marcas.contains(s.inicio)) {
                marcas.add(s.inicio);
            }
            if (!marcas.contains(s.fin)) {
                marcas.add(s.fin);
            }
        }

        // eje de tiempo
        int yEje = sup + filas * altoFila + 2;
        g2.setColor(new Color(200, 200, 200));
        g2.drawLine(izq, yEje, getWidth() - der, yEje);
        g2.setFont(new Font("SansSerif", Font.PLAIN, 10));
        FontMetrics fm = g2.getFontMetrics();
        // solo se escriben las marcas que no se tapan entre si (la ultima siempre)
        ArrayList<Integer> visibles = new ArrayList<>();
        int ultimaX = -100;
        for (int t = 0; t <= total; t++) {
            if (!marcas.contains(t)) {
                continue;
            }
            int x = izq + (int) Math.round(t * escala);
            g2.drawLine(x, yEje, x, yEje + 4);
            if (t == total && x - ultimaX < 18 && !visibles.isEmpty()) {
                visibles.remove(visibles.size() - 1);
            }
            if (x - ultimaX >= 18 || t == total) {
                visibles.add(t);
                ultimaX = x;
            }
        }
        g2.setColor(Color.GRAY);
        for (int t : visibles) {
            int x = izq + (int) Math.round(t * escala);
            String texto = String.valueOf(t);
            g2.drawString(texto, x - fm.stringWidth(texto) / 2, yEje + 16);
        }
    }
}
