package vista;

import controlador.Controlador;
import java.awt.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.ExecutionException;
import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import modelo.Algoritmo;
import modelo.Resultado;
import util.GeneradorDatos;
import grafica.VentanaGrafica;

public class PanelAnalizador extends JPanel {

    private static final String TARJETA_BUSQUEDA = "busqueda";
    private static final String TARJETA_ITER_REC = "iterRec";
    private static final Color COLOR_ERROR = new Color(180, 30, 30);
    private static final Color COLOR_AVISO = new Color(170, 90, 0);
    private static final Color COLOR_OK = new Color(20, 120, 50);

    private final Controlador controlador = new Controlador();

    // categoria y algoritmos
    private final JRadioButton rbBusqueda = new JRadioButton(Algoritmo.Categoria.BUSQUEDA.toString(), true);
    private final JRadioButton rbIterRec = new JRadioButton(Algoritmo.Categoria.ITERATIVO_RECURSIVO.toString());
    private final Map<Algoritmo, JCheckBox> casillas = new EnumMap<>(Algoritmo.class);
    private final CardLayout tarjetasAlgoritmos = new CardLayout();
    private final JPanel panelAlgoritmos = new JPanel(tarjetasAlgoritmos);
    private final JLabel lblContador = new JLabel();

    // parametros de busqueda
    private final CardLayout tarjetasParametros = new CardLayout();
    private final JPanel panelParametros = new JPanel(tarjetasParametros);
    private final JComboBox<Integer> cbTamano = new JComboBox<>(
            Arrays.stream(GeneradorDatos.TAMANIOS).boxed().toArray(Integer[]::new));
    private final JButton btnGenerar = new JButton("Generar arreglos");
    private final JLabel lblAleatorio = new JLabel("Aleatorio: (sin generar)");
    private final JLabel lblOrdenado = new JLabel("Ordenado: (sin generar)");
    private final JTextField txtDato = new JTextField(10);
    private final JButton btnDatoExistente = new JButton("Dato existente");
    private final JCheckBox chkSerieTamanos = new JCheckBox("Medir también los tamaños menores", true);
    private int[] arregloAleatorio;
    private int[] arregloOrdenado;

    // parametros de iterativos / recursivos
    private final JSpinner spN = new JSpinner(
            new SpinnerNumberModel(30, Controlador.N_MIN, Controlador.N_MAX, 1));
    private final JCheckBox chkSerieN = new JCheckBox("Medir varios valores de N (de 1 hasta N)", true);
    private final JTextArea txtAvisoFib = crearAreaMensaje(28);

    // ejecucion y resultados
    private final JButton btnEjecutar = new JButton("Ejecutar");
    private final JProgressBar barra = new JProgressBar();
    private final JTextArea txtEstado = crearAreaMensaje(30);
    private final DefaultTableModel modeloTabla = new DefaultTableModel(
            new Object[]{"Algoritmo", "Complejidad", "Entrada", "Tiempo (ns)", "Tiempo (ms)", "Nota"}, 0) {
        @Override
        public boolean isCellEditable(int fila, int columna) {
            return false;
        }
    };

    private final JButton btnLimpiar = new JButton("Limpiar resultados");

    private boolean ejecutando = false;

    public PanelAnalizador() {
        super(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel izquierda = new JPanel();
        izquierda.setLayout(new BoxLayout(izquierda, BoxLayout.Y_AXIS));
        izquierda.add(crearPanelCategoria());
        izquierda.add(crearPanelAlgoritmos());
        izquierda.add(crearPanelParametros());
        izquierda.add(crearPanelEjecutar());
        izquierda.add(Box.createVerticalGlue());
        izquierda.setPreferredSize(new Dimension(390, 10));

        add(izquierda, BorderLayout.WEST);
        add(crearPanelResultados(), BorderLayout.CENTER);

        cambiarCategoria();
    }


    private JPanel crearPanelCategoria() {
        JPanel p = seccion("1. Categoría");
        p.setLayout(new GridLayout(0, 1));
        ButtonGroup grupo = new ButtonGroup();
        grupo.add(rbBusqueda);
        grupo.add(rbIterRec);
        rbBusqueda.addActionListener(e -> cambiarCategoria());
        rbIterRec.addActionListener(e -> cambiarCategoria());
        p.add(rbBusqueda);
        p.add(rbIterRec);
        return p;
    }

    private JPanel crearPanelAlgoritmos() {
        JPanel p = seccion("2. Algoritmos a comparar (de 2 a 3)");
        p.setLayout(new BorderLayout());
        panelAlgoritmos.add(crearCasillas(Algoritmo.Categoria.BUSQUEDA), TARJETA_BUSQUEDA);
        panelAlgoritmos.add(crearCasillas(Algoritmo.Categoria.ITERATIVO_RECURSIVO), TARJETA_ITER_REC);
        p.add(panelAlgoritmos, BorderLayout.CENTER);
        p.add(lblContador, BorderLayout.SOUTH);
        return p;
    }

    private JPanel crearCasillas(Algoritmo.Categoria categoria) {
        JPanel p = new JPanel(new GridLayout(0, 1));
        for (Algoritmo a : Algoritmo.deCategoria(categoria)) {
            JCheckBox c = new JCheckBox(a.getNombre() + "  " + a.getComplejidad());
            c.addActionListener(e -> actualizarSeleccion());
            casillas.put(a, c);
            p.add(c);
        }
        return p;
    }

    private JPanel crearPanelParametros() {
        JPanel p = seccion("3. Datos de entrada");
        p.setLayout(new BorderLayout());
        panelParametros.add(crearParametrosBusqueda(), TARJETA_BUSQUEDA);
        panelParametros.add(crearParametrosIterRec(), TARJETA_ITER_REC);
        p.add(panelParametros, BorderLayout.CENTER);
        return p;
    }

    private JPanel crearParametrosBusqueda() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));

        cbTamano.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> lista, Object valor, int indice,
                                                          boolean seleccionado, boolean foco) {
                return super.getListCellRendererComponent(lista, String.format("%,d", (Integer) valor),
                        indice, seleccionado, foco);
            }
        });
        cbTamano.addActionListener(e -> descartarArreglos());
        p.add(fila(new JLabel("Tamaño del arreglo:"), cbTamano, btnGenerar));

        Font chica = lblAleatorio.getFont().deriveFont(11f);
        lblAleatorio.setFont(chica);
        lblOrdenado.setFont(chica);
        p.add(fila(lblAleatorio));
        p.add(fila(lblOrdenado));

        p.add(fila(new JLabel("Dato a buscar:"), txtDato, btnDatoExistente));
        p.add(fila(chkSerieTamanos));

        btnGenerar.addActionListener(e -> generarArreglos());
        btnDatoExistente.addActionListener(e -> elegirDatoExistente());
        btnDatoExistente.setToolTipText("Toma al azar un dato que sí está en el arreglo generado");
        chkSerieTamanos.setToolTipText("Mide 100, 1,000... hasta el tamaño elegido (con arreglos nuevos para los menores)");
        return p;
    }

    private JPanel crearParametrosIterRec() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        ((JSpinner.DefaultEditor) spN.getEditor()).getTextField().setColumns(5);
        spN.addChangeListener(e -> actualizarAvisoFibonacci());
        p.add(fila(new JLabel("N (de " + Controlador.N_MIN + " a " + Controlador.N_MAX + "):"), spN));
        p.add(fila(new JLabel("Potencia usa base " + Controlador.BASE_POTENCIA + " y exponente N.")));
        p.add(fila(chkSerieN));
        txtAvisoFib.setFont(txtAvisoFib.getFont().deriveFont(11f));
        p.add(fila(txtAvisoFib));
        return p;
    }

    private JPanel crearPanelEjecutar() {
        JPanel p = seccion("4. Ejecutar");
        p.setLayout(new BorderLayout(5, 5));
        btnEjecutar.setFont(btnEjecutar.getFont().deriveFont(Font.BOLD, 14f));
        btnEjecutar.addActionListener(e -> ejecutar());
        p.add(btnEjecutar, BorderLayout.NORTH);
        p.add(txtEstado, BorderLayout.CENTER);
        return p;
    }
    private JComponent crearPanelResultados() {
        JPanel p = new JPanel(new BorderLayout(0, 5));
        p.add(crearTablaResultados(), BorderLayout.CENTER);

        btnLimpiar.setToolTipText("Borra la tabla de resultados (útil con iterativos/recursivos, que llenan muchas filas)");
        btnLimpiar.addActionListener(e -> limpiarResultados());
        JPanel abajo = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 2));
        abajo.add(btnLimpiar);
        p.add(abajo, BorderLayout.SOUTH);
        return p;
    }

    /** Deja vacia la tabla de resultados. */
    private void limpiarResultados() {
        modeloTabla.setRowCount(0);
        estado("Resultados limpiados.", Color.DARK_GRAY);
    }

    private JComponent crearTablaResultados() {
        JTable tabla = new JTable(modeloTabla);
        tabla.setFillsViewportHeight(true);
        tabla.setAutoCreateRowSorter(true);
        DefaultTableCellRenderer derecha = new DefaultTableCellRenderer();
        derecha.setHorizontalAlignment(SwingConstants.RIGHT);
        for (int c = 2; c <= 4; c++) {
            tabla.getColumnModel().getColumn(c).setCellRenderer(derecha);
        }
        tabla.getColumnModel().getColumn(0).setPreferredWidth(210);
        tabla.getColumnModel().getColumn(1).setPreferredWidth(95);
        tabla.getColumnModel().getColumn(2).setPreferredWidth(120);
        tabla.getColumnModel().getColumn(3).setPreferredWidth(115);
        tabla.getColumnModel().getColumn(4).setPreferredWidth(105);
        tabla.getColumnModel().getColumn(5).setPreferredWidth(200);

        JScrollPane scroll = new JScrollPane(tabla);
        scroll.setBorder(BorderFactory.createTitledBorder("Resultados"));
        return scroll;
    }

    private static JPanel seccion(String titulo) {
        JPanel p = new JPanel();
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder(titulo), BorderFactory.createEmptyBorder(2, 6, 4, 6)));
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        return p;
    }

    private static JTextArea crearAreaMensaje(int columnas) {
        JTextArea area = new JTextArea(1, columnas);
        area.setEditable(false);
        area.setFocusable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setOpaque(false);
        area.setBorder(BorderFactory.createEmptyBorder());
        area.setFont(UIManager.getFont("Label.font"));
        return area;
    }

    private static JPanel fila(JComponent... componentes) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 2));
        for (JComponent c : componentes) {
            p.add(c);
        }
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        return p;
    }


    private Algoritmo.Categoria categoriaActual() {
        return rbBusqueda.isSelected() ? Algoritmo.Categoria.BUSQUEDA : Algoritmo.Categoria.ITERATIVO_RECURSIVO;
    }

    private void cambiarCategoria() {
        boolean busqueda = categoriaActual() == Algoritmo.Categoria.BUSQUEDA;
        String tarjeta = busqueda ? TARJETA_BUSQUEDA : TARJETA_ITER_REC;
        tarjetasAlgoritmos.show(panelAlgoritmos, tarjeta);
        tarjetasParametros.show(panelParametros, tarjeta);
        for (Map.Entry<Algoritmo, JCheckBox> e : casillas.entrySet()) {
            if (e.getKey().getCategoria() != categoriaActual()) {
                e.getValue().setSelected(false);
            }
        }
        actualizarSeleccion();
    }

    private List<Algoritmo> seleccionActual() {
        List<Algoritmo> seleccion = new ArrayList<>();
        for (Algoritmo a : Algoritmo.deCategoria(categoriaActual())) {
            if (casillas.get(a).isSelected()) {
                seleccion.add(a);
            }
        }
        return seleccion;
    }

    /** Cuenta los marcados, bloquea el resto al llegar a 3 y habilita Ejecutar solo con 2 o 3. */
    private void actualizarSeleccion() {
        List<Algoritmo> seleccion = seleccionActual();
        int n = seleccion.size();
        boolean lleno = n >= Controlador.MAX_ALGORITMOS;
        for (Algoritmo a : Algoritmo.deCategoria(categoriaActual())) {
            JCheckBox c = casillas.get(a);
            c.setEnabled(!ejecutando && (c.isSelected() || !lleno));
        }
        boolean valido = n >= Controlador.MIN_ALGORITMOS && n <= Controlador.MAX_ALGORITMOS;
        lblContador.setText("Seleccionados: " + n + " de " + Controlador.MAX_ALGORITMOS
                + (n < Controlador.MIN_ALGORITMOS ? "  (elige al menos " + Controlador.MIN_ALGORITMOS + ")" : ""));
        lblContador.setForeground(valido ? COLOR_OK : COLOR_AVISO);
        btnEjecutar.setEnabled(valido && !ejecutando);
        actualizarAvisoFibonacci();
    }

    private void actualizarAvisoFibonacci() {
        int n = (Integer) spN.getValue();
        boolean fibElegido = casillas.get(Algoritmo.FIBONACCI_RECURSIVO).isSelected();
        int limite = Controlador.LIMITE_FIBONACCI_RECURSIVO;
        if (fibElegido && n > limite) {
            txtAvisoFib.setText("Fibonacci recursivo es O(2^n): para N > " + limite
                    + " se omite porque tardaría demasiado"
                    + (chkSerieN.isSelected() ? " (solo se miden los N ≤ " + limite + ")." : "."));
            txtAvisoFib.setForeground(COLOR_AVISO);
        } else {
            txtAvisoFib.setText("Nota: Fibonacci recursivo se omite si N > " + limite + ".");
            txtAvisoFib.setForeground(Color.GRAY);
        }
    }

    private void generarArreglos() {
        int tamano = (Integer) cbTamano.getSelectedItem();
        arregloAleatorio = GeneradorDatos.aleatorio(tamano);
        arregloOrdenado = GeneradorDatos.ordenado(arregloAleatorio);
        lblAleatorio.setText("Aleatorio: " + vistaPrevia(arregloAleatorio));
        lblOrdenado.setText("Ordenado: " + vistaPrevia(arregloOrdenado));
        estado(String.format("Se generaron 2 arreglos de %,d datos (0 a %,d).", tamano,
                GeneradorDatos.VALOR_MAXIMO - 1), COLOR_OK);
    }

    private void descartarArreglos() {
        if (arregloAleatorio != null && arregloAleatorio.length != (Integer) cbTamano.getSelectedItem()) {
            arregloAleatorio = null;
            arregloOrdenado = null;
            lblAleatorio.setText("Aleatorio: (cambiaste el tamaño, genera de nuevo)");
            lblOrdenado.setText("Ordenado: (cambiaste el tamaño, genera de nuevo)");
        }
    }

    private void elegirDatoExistente() {
        if (arregloAleatorio == null) {
            generarArreglos();
        }
        txtDato.setText(String.valueOf(GeneradorDatos.datoExistente(arregloAleatorio)));
    }

    private static String vistaPrevia(int[] datos) {
        StringBuilder sb = new StringBuilder(String.format("%,d datos  [", datos.length));
        int mostrar = Math.min(4, datos.length);
        for (int i = 0; i < mostrar; i++) {
            sb.append(i > 0 ? ", " : "").append(datos[i]);
        }
        return sb.append(datos.length > mostrar ? ", ...]" : "]").toString();
    }

    private void ejecutar() {
        List<Algoritmo> seleccion = seleccionActual();
        SwingWorker<List<Resultado>, Void> tarea;

        if (categoriaActual() == Algoritmo.Categoria.BUSQUEDA) {
            int dato;
            try {
                dato = Integer.parseInt(txtDato.getText().trim());
            } catch (NumberFormatException ex) {
                estado("Escribe un número entero en \"Dato a buscar\" (o usa \"Dato existente\").", COLOR_ERROR);
                txtDato.requestFocusInWindow();
                return;
            }
            if (arregloAleatorio == null) {
                generarArreglos();
            }
            final int[] aleatorio = arregloAleatorio;
            final int[] ordenado = arregloOrdenado;
            final boolean serie = chkSerieTamanos.isSelected();
            tarea = new SwingWorker<>() {
                @Override
                protected List<Resultado> doInBackground() {
                    return controlador.ejecutarBusquedas(seleccion, aleatorio, ordenado, dato, serie);
                }
            };
        } else {
            final int n = (Integer) spN.getValue();
            final boolean serie = chkSerieN.isSelected();
            tarea = new SwingWorker<>() {
                @Override
                protected List<Resultado> doInBackground() {
                    return serie
                            ? controlador.ejecutarIterativosRecursivos(seleccion, n)
                            : controlador.ejecutarIterativosRecursivosUnValor(seleccion, n);
                }
            };
        }

        tarea.addPropertyChangeListener(ev -> {
            if ("state".equals(ev.getPropertyName()) && ev.getNewValue() == SwingWorker.StateValue.DONE) {
                terminar(tarea);
            }
        });
        bloquear(true);
        estado("Midiendo tiempos... (puede tardar unos segundos)", Color.DARK_GRAY);
        tarea.execute();
    }

    private void terminar(SwingWorker<List<Resultado>, Void> tarea) {
        bloquear(false);
        try {
            List<Resultado> resultados = tarea.get();
            llenarTabla(resultados);
            if (!resultados.isEmpty()) {
                VentanaGrafica.mostrar(resultados, tituloGrafica(resultados));
            }
            long omitidos = resultados.stream().filter(r -> !r.completado()).count();
            estado("Listo: " + resultados.size() + " mediciones"
                    + (omitidos > 0 ? " (" + omitidos + " omitidas)" : "") + ".", COLOR_OK);
        } catch (ExecutionException ex) {
            Throwable causa = ex.getCause() != null ? ex.getCause() : ex;
            estado("Error: " + causa.getMessage(), COLOR_ERROR);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            estado("Se interrumpió la ejecución.", COLOR_ERROR);
        }
    }

    private static String tituloGrafica(List<Resultado> resultados) {
        int max = 0;
        for (Resultado r : resultados) {
            max = Math.max(max, r.entrada());
        }
        boolean busqueda = resultados.get(0).algoritmo().getCategoria() == Algoritmo.Categoria.BUSQUEDA;
        return busqueda
                ? "Busquedas - tamano hasta " + String.format("%,d", max)
                : "Iterativos VS recursivos - N hasta " + max;
    }

    private void llenarTabla(List<Resultado> resultados) {
        modeloTabla.setRowCount(0);
        for (Resultado r : resultados) {
            boolean busqueda = r.algoritmo().getCategoria() == Algoritmo.Categoria.BUSQUEDA;
            String entrada = (busqueda ? "n = " : "N = ") + String.format("%,d", r.entrada());
            modeloTabla.addRow(new Object[]{
                    r.algoritmo().getNombre(),
                    r.algoritmo().getComplejidad().toString(),
                    entrada,
                    r.completado() ? String.format("%,.1f", r.tiempoNs()) : "—",
                    r.completado() ? String.format("%,.4f", r.tiempoMs()) : "—",
                    r.nota()
            });
        }
    }

    private void bloquear(boolean si) {
        ejecutando = si;
        rbBusqueda.setEnabled(!si);
        rbIterRec.setEnabled(!si);
        for (JComponent c : new JComponent[]{cbTamano, btnGenerar, txtDato, btnDatoExistente,
                chkSerieTamanos, spN, chkSerieN}) {
            c.setEnabled(!si);
        }
        actualizarSeleccion();
    }

    private void estado(String texto, Color color) {
        txtEstado.setText(texto);
        txtEstado.setForeground(color);
    }
}