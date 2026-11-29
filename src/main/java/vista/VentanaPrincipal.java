package vista;

import javax.swing.JFrame;
import javax.swing.WindowConstants;

/** Ventana del Analizador de Complejidad Temporal. */
public class VentanaPrincipal extends JFrame {

    public VentanaPrincipal() {
        super("Analizador de Complejidad Temporal");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setContentPane(new PanelAnalizador());
        setSize(1150, 680);
        setMinimumSize(getSize());
        setLocationRelativeTo(null);
    }
}