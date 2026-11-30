package sistemacalorico.interfaz;

import sistemacalorico.modelo.AgrupadorSemanal;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;

// barras con el promedio de peso de cada semana, las incompletas salen en gris
public class GraficoSemanas extends JPanel {

    private ArrayList<AgrupadorSemanal.Semana> semanas = new ArrayList<>();

    public GraficoSemanas() {
        setBackground(Color.WHITE);
    }

    public void setSemanas(ArrayList<AgrupadorSemanal.Semana> semanas) {
        this.semanas = semanas;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        if (semanas.isEmpty()) {
            g2.setColor(Color.GRAY);
            g2.drawString("sin registros", 20, h / 2);
            return;
        }
        double min = Double.MAX_VALUE;
        double max = -Double.MAX_VALUE;
        for (AgrupadorSemanal.Semana s : semanas) {
            min = Math.min(min, s.promedioPeso());
            max = Math.max(max, s.promedioPeso());
        }
        min -= 0.3;
        max += 0.2;
        int izq = 50;
        int der = 14;
        int sup = 16;
        int inf = 30;
        int ancho = w - izq - der;
        int alto = h - sup - inf;

        // lineas guia con su valor
        g2.setFont(new Font("SansSerif", Font.PLAIN, 10));
        for (int i = 0; i <= 4; i++) {
            int y = sup + alto * i / 4;
            g2.setColor(new Color(225, 225, 225));
            g2.drawLine(izq, y, w - der, y);
            g2.setColor(Color.GRAY);
            g2.drawString(String.format("%.1f", max - (max - min) * i / 4), 8, y + 4);
        }

        int n = semanas.size();
        int paso = ancho / n;
        int barra = Math.max(8, Math.min(46, paso - 14));
        int valida = 0;
        for (int i = 0; i < n; i++) {
            AgrupadorSemanal.Semana s = semanas.get(i);
            int altoBarra = (int) Math.round((s.promedioPeso() - min) / (max - min) * alto);
            int x = izq + i * paso + (paso - barra) / 2;
            int y = sup + alto - altoBarra;
            if (s.esValida()) {
                g2.setColor(new Color(25, 118, 210));
            } else {
                g2.setColor(new Color(190, 190, 190));
            }
            g2.fillRect(x, y, barra, altoBarra);
            g2.setColor(Color.DARK_GRAY);
            String etiqueta = "inc.";
            if (s.esValida()) {
                valida++;
                etiqueta = "s" + valida;
            }
            g2.drawString(etiqueta, x + barra / 2 - g2.getFontMetrics().stringWidth(etiqueta) / 2, h - 12);
        }
    }
}
