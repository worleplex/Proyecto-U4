package util;

import java.util.Arrays;
import java.util.Random;

/** 
 * Genera los arreglos de prueba para las busquedas
 */
public final class GeneradorDatos {

    public static final int[] TAMANIOS = {100, 1_000, 10_000, 100_000, 500_000};

    public static final int VALOR_MAXIMO = 1_000_000;

    private static final Random RANDOM = new Random();

    private GeneradorDatos() {
    }

    public static boolean tamanoValido(int tamano) {
        for (int t : TAMANIOS) {
            if (t == tamano) {
                return true;
            }
        }
        return false;
    }

    /** Arreglo con datos aleatorios (para busquedas lineales). */
    public static int[] aleatorio(int tamano) {
        int[] datos = new int[tamano];
        for (int i = 0; i < tamano; i++) {
            datos[i] = RANDOM.nextInt(VALOR_MAXIMO);
        }
        return datos;
    }

    /** Copia ordenada ascendentemente de un arreglo (para busqueda binaria). No modifica el original. */
    public static int[] ordenado(int[] datos) {
        int[] copia = datos.clone();
        Arrays.sort(copia);
        return copia;
    }

    /** Arreglo nuevo ya ordenado. */
    public static int[] ordenado(int tamano) {
        return ordenado(aleatorio(tamano));
    }

    /** Un dato que si existe en el arreglo (util para el boton "elegir dato existente" de la interfaz). */
    public static int datoExistente(int[] datos) {
        return datos[RANDOM.nextInt(datos.length)];
    }
}
