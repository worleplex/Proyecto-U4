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

public class VentanaGrafica extends JFrame {

    private static VentanaGrafica actual;

    private final GraficaTiempos grafica = new GraficaTiempos();
    private final JLabel resumen = new JLabel(" ");
    private final JComboBox<String> comboModo = new JComboBox<>(new String[] {"Lineas", "Barras"});
    private final JCheckBox chkLog = new JCheckBox("Escala logaritmica", true);

    public VentanaGrafica(List<Resultado> resultados, String titulo) {
        super("Analizador de Complejidad Temporal - Grafica");
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosed(java.awt.event.WindowEvent e) {
                if (actual == VentanaGrafica.this) {
                    actual = null;
                }
            }
        });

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

    public static void mostrar(List<Resultado> resultados, String titulo) {
        SwingUtilities.invokeLater(() -> {
            VentanaGrafica nueva = new VentanaGrafica(resultados, titulo);
            if (actual != null) {
                // la nueva ocupa el mismo lugar y tamano que la anterior, y la anterior se cierra
                if (actual.isShowing()) {
                    nueva.setBounds(actual.getBounds());
                }
                actual.dispose();
            }
            actual = nueva;
            nueva.setVisible(true);
        });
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