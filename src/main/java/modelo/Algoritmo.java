package modelo;

import java.util.ArrayList;
import java.util.List;

/**
 * Esta clase solo esta hecha para poder utilizar los algoritmos de forma mas sencilla, para que se pida este enum como identificador
 * para saber cual se quiere usar y al mismo tiempo apra poder sacar la complejidad temporal y el nombre
 */
public enum Algoritmo {
    BUSQUEDA_LINEAL("Busqueda lineal", Categoria.BUSQUEDA, Complejidad.LINEAL),
    BUSQUEDA_LINEAL_CENTINELA("Busqueda lineal con centinela", Categoria.BUSQUEDA, Complejidad.LINEAL),
    BUSQUEDA_BINARIA("Busqueda binaria", Categoria.BUSQUEDA, Complejidad.LOGARITMICA),

    FIBONACCI_ITERATIVO("Fibonacci iterativo", Categoria.ITERATIVO_RECURSIVO, Complejidad.LINEAL),
    FIBONACCI_RECURSIVO("Fibonacci recursivo", Categoria.ITERATIVO_RECURSIVO, Complejidad.EXPONENCIAL),
    POTENCIA_ITERATIVA("Potencia iterativa", Categoria.ITERATIVO_RECURSIVO, Complejidad.LINEAL),
    POTENCIA_RECURSIVA("Potencia recursiva", Categoria.ITERATIVO_RECURSIVO, Complejidad.LINEAL),
    FACTORIAL_ITERATIVO("Factorial iterativo", Categoria.ITERATIVO_RECURSIVO, Complejidad.LINEAL),
    FACTORIAL_RECURSIVO("Factorial recursivo", Categoria.ITERATIVO_RECURSIVO, Complejidad.LINEAL);

    /** define que entrada usa (arreglo o N). Solo se comparan algoritmos de la misma categoria. */
    public enum Categoria {
        BUSQUEDA("Algoritmos de búsqueda"),
        ITERATIVO_RECURSIVO("Iterativos vs recursivos");

        private final String nombre;

        Categoria(String nombre) {
            this.nombre = nombre;
        }

        @Override
        public String toString() {
            return nombre;
        }
    }

    /** complejidad teorica esperada. */
    public enum Complejidad {
        LINEAL("O(n)"),
        LOGARITMICA("O(log n)"),
        EXPONENCIAL("O(2^n)");

        private final String etiqueta;

        Complejidad(String etiqueta) {
            this.etiqueta = etiqueta;
        }

        public double valor(double n) {
            return switch (this) {
                case LINEAL -> n;
                case LOGARITMICA -> Math.log(Math.max(n, 1)) / Math.log(2);
                case EXPONENCIAL -> Math.pow(2, n);
            };
        }

        @Override
        public String toString() {
            return etiqueta;
        }
    }

    private final String nombre;
    private final Categoria categoria;
    private final Complejidad complejidad;

    Algoritmo(String nombre, Categoria categoria, Complejidad complejidad) {
        this.nombre = nombre;
        this.categoria = categoria;
        this.complejidad = complejidad;
    }

    public String getNombre() {
        return nombre;
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public Complejidad getComplejidad() {
        return complejidad;
    }

    /** valor teorico para dibujar la grafica */
    public double tiempoTeorico(double n) {
        return complejidad.valor(n);
    }

    public static List<Algoritmo> deCategoria(Categoria categoria) {
        List<Algoritmo> lista = new ArrayList<>();
        for (Algoritmo a : values()) {
            if (a.categoria == categoria) {
                lista.add(a);
            }
        }
        return lista;
    }

    @Override
    public String toString() {
        return nombre;
    }
}
