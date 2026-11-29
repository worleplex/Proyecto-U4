package controlador;

import algoritmos.AlgoritmoBusqueda;
import algoritmos.AlgoritmosIterativosRecursivos;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import modelo.Algoritmo;
import modelo.Resultado;
import util.GeneradorDatos;
import util.Medidor;

/**
 * Esta es la clase que se utiliza para poder pedir los datos para generar las graficas
 */
public class Controlador {

    public static final int MIN_ALGORITMOS = 2;
    public static final int MAX_ALGORITMOS = 3;
    public static final int N_MIN = 1;
    public static final int N_MAX = 1000;

    public static final int BASE_POTENCIA = 2;

    //pusimos este limite ya que este algoritmos tiene un tiempo exponencial
    public static final int LIMITE_FIBONACCI_RECURSIVO = 35;

    // cuantos puntos (valores de n) se miden como maximo en la serie de iterativos/recursivos
    public static final int PUNTOS_SERIE = 20;

    //Revisa que se hayan elegido de 2 a 3 algoritmos y que todos sean de la misma categoria
    public void validarSeleccion(List<Algoritmo> seleccion) {
        if (seleccion == null || seleccion.size() < MIN_ALGORITMOS || seleccion.size() > MAX_ALGORITMOS) {
            throw new IllegalArgumentException(
                    "Selecciona de " + MIN_ALGORITMOS + " a " + MAX_ALGORITMOS + " algoritmos para comparar.");
        }
        Set<Algoritmo.Categoria> categorias = EnumSet.noneOf(Algoritmo.Categoria.class);
        Set<Algoritmo> distintos = EnumSet.noneOf(Algoritmo.class);
        for (Algoritmo a : seleccion) {
            categorias.add(a.getCategoria());
            distintos.add(a);
        }
        if (distintos.size() != seleccion.size()) {
            throw new IllegalArgumentException("No repitas algoritmos en la selección.");
        }
        if (categorias.size() > 1) {
            throw new IllegalArgumentException(
                    "Solo se pueden comparar algoritmos de la misma categoría (búsquedas con búsquedas, "
                            + "iterativos/recursivos entre sí) porque usan entradas distintas.");
        }
    }

    /**
     * mide los algoritmos de busqueda para cada tamano permitido que sea menor o igual a tamanoMaximo
     * (por ejemplo, 10,000 mide 100, 1,000 y 10,000). Todos buscan el mismo dato sobre los mismos valores:
     * las lineales usan el arreglo aleatorio y la binaria una copia ordenada de ese mismo arreglo.
     *
     * @param tamanoMaximo uno de {100, 1000, 10000, 100000, 500000}
     * @param datoBuscar   dato que escribe el usuario (si no esta en el arreglo es el peor caso)
     */
    public List<Resultado> ejecutarBusquedas(List<Algoritmo> seleccion, int tamanoMaximo, int datoBuscar) {
        validarSeleccion(seleccion);
        validarCategoria(seleccion, Algoritmo.Categoria.BUSQUEDA);
        if (!GeneradorDatos.tamanoValido(tamanoMaximo)) {
            throw new IllegalArgumentException("Tamaño no permitido. Usa 100, 1000, 10000, 100000 o 500000.");
        }

        List<Resultado> resultados = new ArrayList<>();
        for (int tamano : GeneradorDatos.TAMANIOS) {
            if (tamano > tamanoMaximo) {
                break;
            }
            resultados.addAll(medirBusquedasUnTamano(seleccion, tamano, datoBuscar));
        }
        return resultados;
    }

    public List<Resultado> ejecutarBusquedasUnTamano(List<Algoritmo> seleccion, int tamano, int datoBuscar) {
        validarSeleccion(seleccion);
        validarCategoria(seleccion, Algoritmo.Categoria.BUSQUEDA);
        if (!GeneradorDatos.tamanoValido(tamano)) {
            throw new IllegalArgumentException("Tamaño no permitido. Usa 100, 1000, 10000, 100000 o 500000.");
        }
        return medirBusquedasUnTamano(seleccion, tamano, datoBuscar);
    }

    /**
     * mide los algoritmos de busqueda sobre los arreglos que genero el usuario desde la interfaz
     * (asi el "dato existente" que eligio si esta en el arreglo que se mide).
     *
     * @param aleatorio       arreglo aleatorio generado por el usuario (lo usan las lineales)
     * @param ordenado        copia ordenada de ese arreglo (la usa la binaria)
     * @param datoBuscar      dato que escribio el usuario
     * @param incluirMenores  si es true tambien mide los tamanos permitidos menores (con arreglos nuevos)
     *                        para que la grafica muestre la tendencia; el ultimo punto es el arreglo del usuario
     */
    public List<Resultado> ejecutarBusquedas(List<Algoritmo> seleccion, int[] aleatorio, int[] ordenado,
                                             int datoBuscar, boolean incluirMenores) {
        validarSeleccion(seleccion);
        validarCategoria(seleccion, Algoritmo.Categoria.BUSQUEDA);
        if (aleatorio == null || ordenado == null || aleatorio.length != ordenado.length) {
            throw new IllegalArgumentException("Primero genera los arreglos.");
        }
        if (!GeneradorDatos.tamanoValido(aleatorio.length)) {
            throw new IllegalArgumentException("Tamaño no permitido. Usa 100, 1000, 10000, 100000 o 500000.");
        }

        List<Resultado> resultados = new ArrayList<>();
        if (incluirMenores) {
            for (int tamano : GeneradorDatos.TAMANIOS) {
                if (tamano >= aleatorio.length) {
                    break;
                }
                resultados.addAll(medirBusquedasUnTamano(seleccion, tamano, datoBuscar));
            }
        }
        resultados.addAll(medirBusquedas(seleccion, aleatorio, ordenado, datoBuscar));
        return resultados;
    }

    private List<Resultado> medirBusquedasUnTamano(List<Algoritmo> seleccion, int tamano, int dato) {
        int[] aleatorio = GeneradorDatos.aleatorio(tamano);
        int[] ordenado = GeneradorDatos.ordenado(aleatorio);
        return medirBusquedas(seleccion, aleatorio, ordenado, dato);
    }

    private List<Resultado> medirBusquedas(List<Algoritmo> seleccion, int[] aleatorio, int[] ordenado, int dato) {
        int tamano = aleatorio.length;
        List<Resultado> resultados = new ArrayList<>();
        for (Algoritmo alg : seleccion) {
            double ns = switch (alg) {
                case BUSQUEDA_LINEAL -> Medidor.medir(() -> AlgoritmoBusqueda.busquedaLineal(aleatorio, dato));
                case BUSQUEDA_LINEAL_CENTINELA ->
                        Medidor.medir(() -> AlgoritmoBusqueda.busquedaLinealCentinela(aleatorio, dato));
                case BUSQUEDA_BINARIA -> Medidor.medir(() -> AlgoritmoBusqueda.busquedaBinaria(ordenado, dato));
                default -> throw new IllegalStateException("No es un algoritmo de búsqueda: " + alg);
            };
            resultados.add(Resultado.medido(alg, tamano, ns));
        }
        return resultados;
    }

    /**
     * mide los algoritmos iterativos/recursivos para varios valores de n entre 1 y nMaximo
     *
     * @param nMaximo entre 1 y 1000
     */
    public List<Resultado> ejecutarIterativosRecursivos(List<Algoritmo> seleccion, int nMaximo) {
        validarSeleccion(seleccion);
        validarCategoria(seleccion, Algoritmo.Categoria.ITERATIVO_RECURSIVO);
        validarN(nMaximo);

        List<Resultado> resultados = new ArrayList<>();
        for (int n : puntosDeLaSerie(nMaximo)) {
            for (Algoritmo alg : seleccion) {
                resultados.add(medirIterativoRecursivo(alg, n));
            }
        }
        return resultados;
    }

    public List<Resultado> ejecutarIterativosRecursivosUnValor(List<Algoritmo> seleccion, int n) {
        validarSeleccion(seleccion);
        validarCategoria(seleccion, Algoritmo.Categoria.ITERATIVO_RECURSIVO);
        validarN(n);

        List<Resultado> resultados = new ArrayList<>();
        for (Algoritmo alg : seleccion) {
            resultados.add(medirIterativoRecursivo(alg, n));
        }
        return resultados;
    }

    private Resultado medirIterativoRecursivo(Algoritmo alg, int n) {
        if (alg == Algoritmo.FIBONACCI_RECURSIVO && n > LIMITE_FIBONACCI_RECURSIVO) {
            return Resultado.omitido(alg, n, "Fibonacci recursivo es O(2^n): se omite para N > "
                    + LIMITE_FIBONACCI_RECURSIVO + " porque tardaría demasiado.");
        }
        double ns = switch (alg) {
            case FIBONACCI_ITERATIVO -> Medidor.medir(() -> AlgoritmosIterativosRecursivos.fibonacciIterativo(n));
            case FIBONACCI_RECURSIVO -> Medidor.medir(() -> AlgoritmosIterativosRecursivos.fibonacciRecursivo(n));
            case POTENCIA_ITERATIVA ->
                    Medidor.medir(() -> AlgoritmosIterativosRecursivos.potenciaIterativa(BASE_POTENCIA, n));
            case POTENCIA_RECURSIVA ->
                    Medidor.medir(() -> AlgoritmosIterativosRecursivos.potenciaRecursiva(BASE_POTENCIA, n));
            case FACTORIAL_ITERATIVO -> Medidor.medir(() -> AlgoritmosIterativosRecursivos.factorialIterativo(n));
            case FACTORIAL_RECURSIVO -> Medidor.medir(() -> AlgoritmosIterativosRecursivos.factorialRecursivo(n));
            default -> throw new IllegalStateException("No es un algoritmo iterativo/recursivo: " + alg);
        };
        return Resultado.medido(alg, n, ns);
    }

    /** Valores de N a medir: si caben en PUNTOS_SERIE se miden todos, si no se reparten parejo e incluyen nMaximo. */
    static List<Integer> puntosDeLaSerie(int nMaximo) {
        Set<Integer> puntos = new TreeSet<>();
        if (nMaximo <= PUNTOS_SERIE) {
            for (int n = 1; n <= nMaximo; n++) {
                puntos.add(n);
            }
        } else {
            for (int i = 1; i <= PUNTOS_SERIE; i++) {
                puntos.add(Math.max(1, (int) Math.round((double) i * nMaximo / PUNTOS_SERIE)));
            }
        }
        return new ArrayList<>(puntos);
    }

    private void validarN(int n) {
        if (n < N_MIN || n > N_MAX) {
            throw new IllegalArgumentException("N debe estar entre " + N_MIN + " y " + N_MAX + ".");
        }
    }

    private void validarCategoria(List<Algoritmo> seleccion, Algoritmo.Categoria esperada) {
        for (Algoritmo a : seleccion) {
            if (a.getCategoria() != esperada) {
                throw new IllegalArgumentException(
                        "El algoritmo \"" + a + "\" no pertenece a la categoría " + esperada + ".");
            }
        }
    }
}