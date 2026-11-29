package main.proyectou4;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import vista.VentanaPrincipal;

/** Punto de entrada: abre la ventana del analizador. */
public class ProyectoU4 {

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
        }
        SwingUtilities.invokeLater(() -> new VentanaPrincipal().setVisible(true));
    }
}