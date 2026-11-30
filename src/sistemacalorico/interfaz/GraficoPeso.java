package sistemacalorico.interfaz;

import sistemacalorico.modelo.RegistroDiario;
import sistemacalorico.modelo.Usuario;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;

// panel que dibuja como va cambiando el peso del usuario
// la linea roja punteada es el peso objetivo
public class GraficoPeso extends JPanel {

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM");

    private Usuario usuario;

    public GraficoPeso() {
        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(600, 260));
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int ancho = getWidth();
        int alto = getHeight();
        int margenIzq = 60;
        int margenDer = 30;
        int margenSup = 30;
        int margenInf = 40;

        if (usuario == null) {
            dibujarMensaje(g2, ancho, alto, "selecciona un usuario para ver su evolución de peso.");
            return;
        }
        ArrayList<RegistroDiario> registros = usuario.getRegistros();
        if (registros.isEmpty()) {
            dibujarMensaje(g2, ancho, alto, usuario.getNombre() + " aún no tiene registros diarios.");
            return;
        }

        // el historial ya viene ordenado por fecha (sale del arbol avl)
        double pesoMin = registros.get(0).getPesoDia();
        double pesoMax = pesoMin;
        for (RegistroDiario r : registros) {
            pesoMin = Math.min(pesoMin, r.getPesoDia());
            pesoMax = Math.max(pesoMax, r.getPesoDia());
        }
        double objetivo = usuario.getPesoObjetivo();
        pesoMin = Math.min(pesoMin, objetivo);
        pesoMax = Math.max(pesoMax, objetivo);
        double margenValor = Math.max((pesoMax - pesoMin) * 0.12, 0.5);
        pesoMin -= margenValor;
        pesoMax += margenValor;

        int areaAncho = ancho - margenIzq - margenDer;
        int areaAlto = alto - margenSup - margenInf;
        if (areaAncho <= 0 || areaAlto <= 0) {
            return;
        }

        // ejes
        g2.setColor(new Color(120, 120, 120));
        g2.drawLine(margenIzq, margenSup, margenIzq, alto - margenInf);
        g2.drawLine(margenIzq, alto - margenInf, ancho - margenDer, alto - margenInf);

        // lineas guia y valores del eje y
        g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
        for (int i = 0; i <= 5; i++) {
            double valor = pesoMin + (pesoMax - pesoMin) * i / 5;
            int y = alto - margenInf - (int) Math.round(areaAlto * i / 5.0);
            g2.setColor(new Color(232, 232, 232));
            g2.drawLine(margenIzq, y, ancho - margenDer, y);
            g2.setColor(Color.DARK_GRAY);
            g2.drawString(String.format("%.1f", valor), 8, y + 4);
        }

        // linea del peso objetivo
        int yObjetivo = alto - margenInf - (int) Math.round(areaAlto * (objetivo - pesoMin) / (pesoMax - pesoMin));
        Stroke normal = g2.getStroke();
        g2.setColor(new Color(200, 80, 80));
        g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[]{6, 4}, 0));
        g2.drawLine(margenIzq, yObjetivo, ancho - margenDer, yObjetivo);
        g2.setStroke(normal);
        String etiquetaObjetivo = "objetivo: " + String.format("%.1f kg", objetivo);
        int anchoEtiqueta = g2.getFontMetrics().stringWidth(etiquetaObjetivo);
        g2.drawString(etiquetaObjetivo, ancho - margenDer - anchoEtiqueta - 4, yObjetivo - 6);

        // puntos de cada registro
        int n = registros.size();
        int[] xs = new int[n];
        int[] ys = new int[n];
        for (int i = 0; i < n; i++) {
            if (n == 1) {
                xs[i] = margenIzq + areaAncho / 2;
            } else {
                xs[i] = margenIzq + (int) Math.round(areaAncho * i / (double) (n - 1));
            }
            ys[i] = alto - margenInf - (int) Math.round(areaAlto * (registros.get(i).getPesoDia() - pesoMin) / (pesoMax - pesoMin));
        }

        // linea del peso
        g2.setColor(new Color(33, 150, 243));
        g2.setStroke(new BasicStroke(2.2f));
        for (int i = 0; i < n - 1; i++) {
            g2.drawLine(xs[i], ys[i], xs[i + 1], ys[i + 1]);
        }
        g2.setStroke(normal);
        for (int i = 0; i < n; i++) {
            g2.fillOval(xs[i] - 3, ys[i] - 3, 6, 6);
        }

        // fechas del eje x, maximo 8 para que no se amontonen
        g2.setColor(Color.DARK_GRAY);
        int maxEtiquetas = Math.min(n, 8);
        int paso = Math.max(1, (int) Math.ceil(n / (double) maxEtiquetas));
        for (int i = 0; i < n; i += paso) {
            String etiqueta = registros.get(i).getFecha().format(FORMATO_FECHA);
            int anchoTexto = g2.getFontMetrics().stringWidth(etiqueta);
            g2.drawString(etiqueta, xs[i] - anchoTexto / 2, alto - margenInf + 16);
        }

        // titulo
        g2.setColor(Color.BLACK);
        g2.setFont(new Font("SansSerif", Font.BOLD, 13));
        g2.drawString("evolución de peso - " + usuario.getNombre(), margenIzq, 18);
    }

    private void dibujarMensaje(Graphics2D g2, int ancho, int alto, String mensaje) {
        g2.setColor(Color.GRAY);
        g2.setFont(new Font("SansSerif", Font.PLAIN, 13));
        int anchoTexto = g2.getFontMetrics().stringWidth(mensaje);
        g2.drawString(mensaje, Math.max(10, (ancho - anchoTexto) / 2), alto / 2);
    }
}
