package algoritmos;

public class AlgoritmoBusqueda {
    // primero el de busqueda lineal con la complejidad O(n)
    public static int busquedaLineal(int[] arreglo, int objetivo) {
        for (int i = 0; i < arreglo.length; i++) {
            if (arreglo[i] == objetivo) {
                return i;
            }
        }
        return -1;
    }
    
    // segundo el mismo de busqueda pero con centinela que reduce comparaciones dentro del ciclo
    public static int busquedaLinealCentinerl(int[] arreglo, int objetivo) {
        int n = arreglo.length;
        if (n == 0) {
            return -1;
        }
        
        int ultimo = arreglo[n - 1];
        arreglo[n-1] = objetivo; // se coloca el centinela al final
        
        int i = 0;
        while (arreglo[i] != objetivo) {
            i++;
        }
        
        arreglo[n-1] = ultimo;
        
        if (i < n-1 || arreglo[n-1] == objetivo) {
            return i;
        }
        return -1;
    }
    
    // ahora el de busqueda binaria con una complejidad de O(log n) y ocupa un arreglo ordenado ascendentemente
    public static int busquedaBinaria(int[] arregloOrdenado, int objetivo) {
        int izquierda = 0;
        int derecha = arregloOrdenado.length - 1;
        
        while (izquierda <= derecha) {
            int medio = izquierda + (derecha - izquierda) / 2;
            
            if (arregloOrdenado[medio] == objetivo) {
                return medio;
            }
            if (arregloOrdenado[medio] < objetivo) {
                izquierda = medio + 1;
            } else {
                derecha = medio - 1;
            }
        }
        return -1;
    }
}
