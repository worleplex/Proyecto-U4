package grafica;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.io.File;
import java.io.IOException;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import modelo.Resultado;

/**
 * Ventana que muestra la grafica comparativa con sus controles.
 *
 * Uso desde la interfaz (despues de llamar al Controlador):
 * <pre>
 *     VentanaGrafica.mostrar(resultados, "Busquedas - tamano maximo 10,000");
 * </pre>
 * Si prefieren meter la grafica dentro de su propia ventana, pueden usar directamente
 * {@link GraficaTiempos} (es un JPanel) y llamar a setResultados(...).
 */
public class VentanaGrafica extends JFrame {

    private final GraficaTiempos grafica = new GraficaTiempos();
    private final JLabel resumen = new JLabel(" ");
    private final JComboBox<String> comboModo = new JComboBox<>(new String[] {"Lineas", "Barras"});
    private final JCheckBox chkLog = new JCheckBox("Escala logaritmica", true);

    public VentanaGrafica(List<Resultado> resultados, String titulo) {
        super("Analizador de Complejidad Temporal - Grafica");
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);

        JPanel controles = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 6));
        controles.add(new JLabel("Tipo de grafica:"));
        controles.add(comboModo);
        controles.add(chkLog);
        JButton guardar = new JButton("Guardar imagen (PNG)");
        controles.add(guardar);

        resumen.setBorder(BorderFactory.createEmptyBorder(6, 12, 8, 12));

        add(controles, BorderLayout.NORTH);
        add(grafica, BorderLayout.CENTER);
        add(resumen, BorderLayout.SOUTH);

        comboModo.addActionListener(e ->
                grafica.setModo(comboModo.getSelectedIndex() == 0 ? GraficaTiempos.Modo.LINEAS : GraficaTiempos.Modo.BARRAS));
        chkLog.addActionListener(e -> grafica.setEscalaLogaritmica(chkLog.isSelected()));
        guardar.addActionListener(e -> guardarImagen());

        grafica.setResultados(resultados, titulo);
        grafica.setEscalaLogaritmica(chkLog.isSelected());
        if (grafica.tieneUnaSolaEntrada()) {
            // con una sola entrada las lineas no sirven: se muestra en barras
            comboModo.setSelectedIndex(1);
            comboModo.setEnabled(false);
        }
        resumen.setText("<html>" + escapar(grafica.getResumen()) + "</html>");

        pack();
        setLocationRelativeTo(null);
    }

    /** Abre la ventana en el hilo de eventos de Swing. */
    public static void mostrar(List<Resultado> resultados, String titulo) {
        SwingUtilities.invokeLater(() -> new VentanaGrafica(resultados, titulo).setVisible(true));
    }

    public GraficaTiempos getGrafica() {
        return grafica;
    }

    private void guardarImagen() {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File("grafica_tiempos.png"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File destino = fc.getSelectedFile();
        if (!destino.getName().toLowerCase().endsWith(".png")) {
            destino = new File(destino.getParentFile(), destino.getName() + ".png");
        }
        try {
            ImageIO.write(grafica.comoImagen(), "png", destino);
            JOptionPane.showMessageDialog(this, "Imagen guardada en:\n" + destino.getAbsolutePath());
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "No se pudo guardar la imagen: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static String escapar(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}