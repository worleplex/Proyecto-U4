package grafica;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import javax.swing.JPanel;
import modelo.Algoritmo;
import modelo.Resultado;

/**
 * Grafica comparativa de los tiempos de ejecucion de los algoritmos.
 * Dibuja con Java2D (no necesita librerias externas).
 *
 * Modos: LINEAS (tiempo vs entrada) y BARRAS (tiempo en la mayor entrada que miden todos).
 * El mejor algoritmo (menor tiempo en esa entrada comun) se resalta con linea mas gruesa y una estrella.
 */
public class GraficaTiempos extends JPanel {

    public enum Modo { LINEAS, BARRAS }

    private static final Color[] PALETA = {
            new Color(0x1F77B4), new Color(0xD62728), new Color(0x2CA02C)
    };
    private static final Color DORADO = new Color(0xF2B705);
    private static final Color DORADO_OSCURO = new Color(0x9A6B00);
    private static final Color REJILLA = new Color(0xE8E8E8);
    private static final Color EJES = new Color(0x555555);

    private static final int MARGEN_IZQ = 90;
    private static final int MARGEN_DER = 30;
    private static final int MARGEN_SUP = 50;
    private static final int MARGEN_INF = 100;

    private List<Resultado> resultados = new ArrayList<>();
    private String titulo = "Comparativa de tiempos de ejecucion";
    private Modo modo = Modo.LINEAS;
    private boolean escalaLog = true;

    // datos ya procesados: algoritmo -> (entrada -> tiempoNs)
    private final Map<Algoritmo, TreeMap<Integer, Double>> series = new EnumMap<>(Algoritmo.class);
    private final List<Integer> entradas = new ArrayList<>();
    private final List<String> omitidos = new ArrayList<>();
    private Algoritmo mejor;
    private int entradaComun = -1;

    // puntos dibujados, para el tooltip
    private final List<PuntoGrafica> puntos = new ArrayList<>();
    private PuntoGrafica puntoActivo;

    private record PuntoGrafica(Algoritmo algoritmo, int entrada, double tiempoNs, double x, double y) { }

    public GraficaTiempos() {
        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(900, 560));
        MouseAdapter raton = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                PuntoGrafica nuevo = puntoCercano(e.getPoint());
                if (nuevo != puntoActivo) {
                    puntoActivo = nuevo;
                    repaint();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (puntoActivo != null) {
                    puntoActivo = null;
                    repaint();
                }
            }
        };
        addMouseListener(raton);
        addMouseMotionListener(raton);
    }

    // ---------------------------------------------------------------- API publica

    /** Carga los resultados que devuelve el Controlador y redibuja. */
    public void setResultados(List<Resultado> nuevos, String titulo) {
        this.resultados = nuevos == null ? new ArrayList<>() : new ArrayList<>(nuevos);
        if (titulo != null && !titulo.isBlank()) {
            this.titulo = titulo;
        }
        procesar();
        repaint();
    }

    public void setModo(Modo modo) {
        this.modo = modo;
        repaint();
    }

    public void setEscalaLogaritmica(boolean log) {
        this.escalaLog = log;
        repaint();
    }

    public Modo getModo() {
        return modo;
    }

    /** Algoritmo con menor tiempo en la mayor entrada que midieron todos (null si no hay datos). */
    public Algoritmo getMejor() {
        return mejor;
    }

    /** Entrada (tamano o N) con la que se decidio el mejor algoritmo (-1 si no hay datos). */
    public int getEntradaComparada() {
        return entradaComun;
    }

    public double getTiempoMejorNs() {
        if (mejor == null) {
            return Double.NaN;
        }
        return series.get(mejor).get(entradaComun);
    }

    /** true si solo hay una entrada, entonces una grafica de lineas no tiene sentido. */
    public boolean tieneUnaSolaEntrada() {
        return entradas.size() <= 1;
    }

    /** Texto con el resumen del resultado, para mostrar bajo la grafica. */
    public String getResumen() {
        if (mejor == null) {
            return mensajeSinMejor();
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Mejor tiempo: ").append(mejor.getNombre())
                .append(" (").append(mejor.getComplejidad()).append(") con ")
                .append(formatoTiempo(getTiempoMejorNs(), getTiempoMejorNs()))
                .append(" para entrada = ").append(formatoEntero(entradaComun)).append('.');
        for (String nota : omitidos) {
            sb.append("  ").append(nota);
        }
        return sb.toString();
    }

    /** Dibuja la grafica en una imagen (sirve para guardarla para el informe). */
    public BufferedImage comoImagen() {
        int w = Math.max(getWidth(), 900);
        int h = Math.max(getHeight(), 560);
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, w, h);
        dibujar(g, w, h, false);
        g.dispose();
        return img;
    }

    // ---------------------------------------------------------------- procesamiento

    private void procesar() {
        series.clear();
        entradas.clear();
        omitidos.clear();
        puntos.clear();
        puntoActivo = null;
        mejor = null;
        entradaComun = -1;

        Set<Integer> setEntradas = new TreeSet<>();
        for (Resultado r : resultados) {
            if (r.completado() && Double.isFinite(r.tiempoNs())) {
                series.computeIfAbsent(r.algoritmo(), k -> new TreeMap<>()).put(r.entrada(), r.tiempoNs());
                setEntradas.add(r.entrada());
            } else {
                series.computeIfAbsent(r.algoritmo(), k -> new TreeMap<>());
                String nota = r.nota() == null || r.nota().isBlank()
                        ? r.algoritmo().getNombre() + " omitido para entrada " + r.entrada() + "."
                        : r.nota();
                if (!omitidos.contains(nota)) {
                    omitidos.add(nota);
                }
            }
        }
        entradas.addAll(setEntradas);

        // la entrada comun mas grande donde todos los algoritmos tienen medicion
        for (int i = entradas.size() - 1; i >= 0 && entradaComun < 0; i--) {
            int e = entradas.get(i);
            boolean todos = !series.isEmpty();
            for (TreeMap<Integer, Double> s : series.values()) {
                if (!s.containsKey(e)) {
                    todos = false;
                    break;
                }
            }
            if (todos) {
                entradaComun = e;
            }
        }
        if (entradaComun >= 0) {
            double menor = Double.MAX_VALUE;
            for (Map.Entry<Algoritmo, TreeMap<Integer, Double>> en : series.entrySet()) {
                double t = en.getValue().get(entradaComun);
                if (t < menor) {
                    menor = t;
                    mejor = en.getKey();
                }
            }
        }
    }

    private String mensajeSinMejor() {
        if (series.isEmpty()) {
            return "Sin datos para graficar, ejecuta una comparacion primero";
        }
        return "No hay una entrada medida por todos los algoritmos --> (alguno fue omitido)";
    }

    private Color colorDe(Algoritmo a) {
        int i = 0;
        for (Algoritmo k : series.keySet()) {
            if (k == a) {
                return PALETA[i % PALETA.length];
            }
            i++;
        }
        return Color.GRAY;
    }

    // ---------------------------------------------------------------- dibujo

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0.create();
        dibujar(g, getWidth(), getHeight(), true);
        g.dispose();
    }

    private void dibujar(Graphics2D g, int w, int h, boolean conTooltip) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        puntos.clear();

        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
        g.setColor(Color.BLACK);
        centrar(g, titulo, w / 2, 28);

        if (mejor == null) {
            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
            g.setColor(EJES);
            centrar(g, mensajeSinMejor(), w / 2, h / 2);
            return;
        }

        Modo modoReal = (modo == Modo.LINEAS && tieneUnaSolaEntrada()) ? Modo.BARRAS : modo;
        if (modoReal == Modo.LINEAS) {
            dibujarLineas(g, w, h);
        } else {
            dibujarBarras(g, w, h);
        }
        dibujarLeyenda(g, w, h);
        if (conTooltip && puntoActivo != null) {
            dibujarTooltip(g, w);
        }
    }

    // ----- escala Y compartida

    private double[] rangoY(boolean soloEntradaComun) {
        double min = Double.MAX_VALUE;
        double max = 0;
        for (TreeMap<Integer, Double> s : series.values()) {
            for (Map.Entry<Integer, Double> p : s.entrySet()) {
                if (soloEntradaComun && p.getKey() != entradaComun) {
                    continue;
                }
                double t = p.getValue();
                if (t > 0) {
                    min = Math.min(min, t);
                }
                max = Math.max(max, t);
            }
        }
        if (max <= 0) {
            return new double[] {0, 1};
        }
        if (min == Double.MAX_VALUE) {
            min = max;
        }
        return new double[] {min, max};
    }

    private double mapearY(double t, double yMin, double yMax, int arriba, int abajo, boolean log) {
        double frac;
        if (log) {
            double v = Math.max(t, yMin);
            frac = (Math.log10(v) - Math.log10(yMin)) / (Math.log10(yMax) - Math.log10(yMin));
        } else {
            frac = (t - yMin) / (yMax - yMin);
        }
        return abajo - frac * (abajo - arriba);
    }

    /** Devuelve {yMin, yMax} ya ajustados para dibujar (potencias de 10 si es log). */
    private double[] limitesEscala(double[] rango, boolean log) {
        if (log) {
            double lo = Math.pow(10, Math.floor(Math.log10(rango[0])));
            double hi = Math.pow(10, Math.ceil(Math.log10(rango[1])));
            if (hi <= lo) {
                hi = lo * 10;
            }
            return new double[] {lo, hi};
        }
        double hi = rango[1] * 1.1;
        return new double[] {0, hi <= 0 ? 1 : hi};
    }

    private void dibujarEjeY(Graphics2D g, int w, int arriba, int abajo, double yMin, double yMax, boolean log) {
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
        FontMetrics fm = g.getFontMetrics();
        List<Double> marcas = new ArrayList<>();
        if (log) {
            for (double v = yMin; v <= yMax * 1.0001; v *= 10) {
                marcas.add(v);
            }
        } else {
            for (int i = 0; i <= 5; i++) {
                marcas.add(yMin + (yMax - yMin) * i / 5.0);
            }
        }
        g.setStroke(new BasicStroke(1f));
        for (double v : marcas) {
            int y = (int) Math.round(mapearY(v, yMin, yMax, arriba, abajo, log));
            g.setColor(REJILLA);
            g.drawLine(MARGEN_IZQ, y, w - MARGEN_DER, y);
            g.setColor(EJES);
            String s = log ? formatoTiempo(v, v) : formatoTiempo(v, yMax);
            g.drawString(s, MARGEN_IZQ - 8 - fm.stringWidth(s), y + fm.getAscent() / 2 - 1);
        }
        g.setColor(EJES);
        g.drawLine(MARGEN_IZQ, arriba, MARGEN_IZQ, abajo);

        // titulo del eje Y (rotado)
        AffineTransform previa = g.getTransform();
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        g.rotate(-Math.PI / 2, 18, (arriba + abajo) / 2.0);
        centrar(g, "Tiempo de ejecucion" + (log ? " (escala logaritmica)" : ""), 18, (arriba + abajo) / 2);
        g.setTransform(previa);
    }

    // ----- lineas

    private void dibujarLineas(Graphics2D g, int w, int h) {
        int izq = MARGEN_IZQ;
        int der = w - MARGEN_DER;
        int arriba = MARGEN_SUP;
        int abajo = h - MARGEN_INF;
        boolean log = escalaLog;

        double[] lim = limitesEscala(rangoY(false), log);
        double yMin = lim[0];
        double yMax = lim[1];
        dibujarEjeY(g, w, arriba, abajo, yMin, yMax, log);

        // eje X categorico (equidistante), solo con marcas pequenas
        int n = entradas.size();
        double paso = n > 1 ? (der - izq - 40.0) / (n - 1) : 0;
        double x0 = izq + 20;
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
        FontMetrics fm = g.getFontMetrics();
        int ultimoTexto = Integer.MIN_VALUE;
        for (int i = 0; i < n; i++) {
            int x = (int) Math.round(x0 + i * paso);
            String s = formatoEntero(entradas.get(i));
            int ancho = fm.stringWidth(s);
            g.setColor(EJES);
            g.drawLine(x, abajo, x, abajo + 4);
            if (x - ancho / 2 > ultimoTexto + 6) {
                g.drawString(s, x - ancho / 2, abajo + 18);
                ultimoTexto = x + ancho / 2;
            }
        }
        g.setColor(EJES);
        g.drawLine(izq, abajo, der, abajo);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        centrar(g, "Tamano de la entrada (n)", (izq + der) / 2, abajo + 38);

        // series medidas (la mejor se dibuja al final para que quede encima)
        List<Algoritmo> orden = new ArrayList<>(series.keySet());
        orden.remove(mejor);
        orden.add(mejor);
        for (Algoritmo a : orden) {
            TreeMap<Integer, Double> s = series.get(a);
            boolean esMejor = a == mejor;
            Color c = colorDe(a);
            Path2D.Double ruta = new Path2D.Double();
            boolean primero = true;
            List<PuntoGrafica> propios = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                int e = entradas.get(i);
                Double t = s.get(e);
                if (t == null) {
                    primero = true; // hueco: no se une con el siguiente
                    continue;
                }
                double x = x0 + i * paso;
                double y = mapearY(t, yMin, yMax, arriba, abajo, log);
                if (primero) {
                    ruta.moveTo(x, y);
                    primero = false;
                } else {
                    ruta.lineTo(x, y);
                }
                propios.add(new PuntoGrafica(a, e, t, x, y));
            }
            g.setColor(c);
            g.setStroke(new BasicStroke(esMejor ? 3f : 1.8f));
            g.draw(ruta);
            int r = esMejor ? 4 : 3;
            for (PuntoGrafica p : propios) {
                g.fillOval((int) p.x() - r, (int) p.y() - r, 2 * r, 2 * r);
                puntos.add(p);
            }
            if (esMejor) {
                for (PuntoGrafica p : propios) {
                    if (p.entrada() == entradaComun) {
                        dibujarEstrella(g, p.x(), p.y() - 16, 9);
                    }
                }
            }
        }
        g.setStroke(new BasicStroke(1f));
    }

    // ----- barras

    private void dibujarBarras(Graphics2D g, int w, int h) {
        int izq = MARGEN_IZQ;
        int der = w - MARGEN_DER;
        int arriba = MARGEN_SUP + 20;
        int abajo = h - MARGEN_INF;
        boolean log = escalaLog;

        double[] lim = limitesEscala(rangoY(true), log);
        double yMin = lim[0];
        double yMax = lim[1];
        dibujarEjeY(g, w, arriba, abajo, yMin, yMax, log);
        g.setColor(EJES);
        g.drawLine(izq, abajo, der, abajo);

        List<Algoritmo> algs = new ArrayList<>(series.keySet());
        int k = algs.size();
        double zona = (der - izq) / (double) k;
        double anchoBarra = Math.min(110, zona * 0.55);
        for (int i = 0; i < k; i++) {
            Algoritmo a = algs.get(i);
            Double t = series.get(a).get(entradaComun);
            if (t == null) {
                continue;
            }
            double cx = izq + zona * (i + 0.5);
            double y = mapearY(t, yMin, yMax, arriba, abajo, log);
            double x = cx - anchoBarra / 2;
            boolean esMejor = a == mejor;
            Rectangle2D.Double barra = new Rectangle2D.Double(x, y, anchoBarra, Math.max(2, abajo - y));
            g.setColor(colorDe(a));
            g.fill(barra);
            if (esMejor) {
                g.setColor(DORADO_OSCURO);
                g.setStroke(new BasicStroke(3f));
                g.draw(barra);
                g.setStroke(new BasicStroke(1f));
                dibujarEstrella(g, cx, y - 34, 11);
            }
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
            g.setColor(Color.BLACK);
            centrar(g, formatoTiempo(t, t), (int) cx, (int) y - 8);

            g.setFont(new Font(Font.SANS_SERIF, esMejor ? Font.BOLD : Font.PLAIN, 12));
            g.setColor(EJES);
            centrar(g, a.getNombre(), (int) cx, abajo + 18);
            centrar(g, a.getComplejidad().toString(), (int) cx, abajo + 34);
            puntos.add(new PuntoGrafica(a, entradaComun, t, cx, y));
        }
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        g.setColor(EJES);
        centrar(g, "Entrada comparada: n = " + formatoEntero(entradaComun), (izq + der) / 2, abajo + 54);
    }

    // ----- leyenda, estrella, tooltip

    private void dibujarLeyenda(Graphics2D g, int w, int h) {
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        FontMetrics fm = g.getFontMetrics();
        List<Algoritmo> algs = new ArrayList<>(series.keySet());
        List<String> textos = new ArrayList<>();
        int total = 0;
        for (Algoritmo a : algs) {
            String s = a.getNombre() + " " + a.getComplejidad() + (a == mejor ? "  (MEJOR)" : "");
            textos.add(s);
            total += 20 + fm.stringWidth(s) + 22;
        }
        int x = Math.max(8, (w - total) / 2);
        int y = h - 18;
        for (int i = 0; i < algs.size(); i++) {
            Algoritmo a = algs.get(i);
            boolean esMejor = a == mejor;
            g.setColor(colorDe(a));
            g.fillRect(x, y - 10, 12, 10);
            g.setFont(new Font(Font.SANS_SERIF, esMejor ? Font.BOLD : Font.PLAIN, 12));
            g.setColor(esMejor ? DORADO_OSCURO : Color.BLACK);
            g.drawString(textos.get(i), x + 18, y);
            x += 20 + fm.stringWidth(textos.get(i)) + 22;
        }
    }

    private void dibujarEstrella(Graphics2D g, double cx, double cy, double radio) {
        Path2D.Double e = new Path2D.Double();
        for (int i = 0; i < 10; i++) {
            double r = (i % 2 == 0) ? radio : radio * 0.45;
            double ang = -Math.PI / 2 + i * Math.PI / 5;
            double x = cx + r * Math.cos(ang);
            double y = cy + r * Math.sin(ang);
            if (i == 0) {
                e.moveTo(x, y);
            } else {
                e.lineTo(x, y);
            }
        }
        e.closePath();
        g.setColor(DORADO);
        g.fill(e);
        g.setColor(DORADO_OSCURO);
        g.setStroke(new BasicStroke(1f));
        g.draw(e);
    }

    private void dibujarTooltip(Graphics2D g, int w) {
        PuntoGrafica p = puntoActivo;
        String l1 = p.algoritmo().getNombre();
        String l2 = "n = " + formatoEntero(p.entrada());
        String l3 = formatoTiempo(p.tiempoNs(), p.tiempoNs()) + "  (" + String.format(Locale.US, "%,.0f", p.tiempoNs()) + " ns)";
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        FontMetrics fm = g.getFontMetrics();
        int ancho = Math.max(fm.stringWidth(l1), Math.max(fm.stringWidth(l2), fm.stringWidth(l3))) + 16;
        int alto = fm.getHeight() * 3 + 12;
        int x = (int) p.x() + 14;
        int y = (int) p.y() - alto - 8;
        if (x + ancho > w - 4) {
            x = (int) p.x() - ancho - 14;
        }
        if (y < 4) {
            y = (int) p.y() + 14;
        }
        g.setColor(new Color(255, 255, 235));
        g.fillRect(x, y, ancho, alto);
        g.setColor(colorDe(p.algoritmo()));
        g.setStroke(new BasicStroke(1.5f));
        g.drawRect(x, y, ancho, alto);
        g.setColor(Color.BLACK);
        int ty = y + fm.getAscent() + 6;
        g.drawString(l1, x + 8, ty);
        g.drawString(l2, x + 8, ty + fm.getHeight());
        g.drawString(l3, x + 8, ty + 2 * fm.getHeight());
        g.setStroke(new BasicStroke(1f));
    }

    private PuntoGrafica puntoCercano(Point m) {
        PuntoGrafica mejorP = null;
        double mejorD = 14 * 14;
        for (PuntoGrafica p : puntos) {
            double dx = p.x() - m.x;
            double dy = p.y() - m.y;
            double d = dx * dx + dy * dy;
            if (d <= mejorD) {
                mejorD = d;
                mejorP = p;
            }
        }
        return mejorP;
    }

    // ---------------------------------------------------------------- utilidades

    private static void centrar(Graphics2D g, String s, int cx, int baseline) {
        g.drawString(s, cx - g.getFontMetrics().stringWidth(s) / 2, baseline);
    }

    private static String formatoEntero(int n) {
        return String.format(Locale.US, "%,d", n);
    }

    /** Formatea nanosegundos en ns, us, ms o s. La unidad se elige segun "referencia". */
    static String formatoTiempo(double ns, double referencia) {
        DecimalFormat df = new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.US));
        double ref = Math.max(Math.abs(referencia), Math.abs(ns));
        if (ref >= 1e9) {
            return df.format(ns / 1e9) + " s";
        }
        if (ref >= 1e6) {
            return df.format(ns / 1e6) + " ms";
        }
        if (ref >= 1e3) {
            return df.format(ns / 1e3) + " us";
        }
        return df.format(ns) + " ns";
    }
}