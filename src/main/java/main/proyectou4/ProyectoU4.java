package main.proyectou4;

import controlador.Controlador;
import java.util.List;
import modelo.Algoritmo;
import modelo.Resultado;

/**
 * Pruebas... lo borran cuando no lo ocupen
 */
public class ProyectoU4 {

    public static void main(String[] args) {
        Controlador controlador = new Controlador();

        System.out.println("busquedas (dato -1, que no existe = peor caso)");
        imprimir(controlador.ejecutarBusquedas(
                List.of(Algoritmo.BUSQUEDA_LINEAL, Algoritmo.BUSQUEDA_LINEAL_CENTINELA, Algoritmo.BUSQUEDA_BINARIA),
                500_000, -1));

        System.out.println();
        System.out.println("Fibonacci iterativo vs recursivo (n hasta 40)");
        imprimir(controlador.ejecutarIterativosRecursivos(
                List.of(Algoritmo.FIBONACCI_ITERATIVO, Algoritmo.FIBONACCI_RECURSIVO), 40));

        System.out.println();
        System.out.println("Factorial iterativo vs recursivo (n hasta 1000)");
        imprimir(controlador.ejecutarIterativosRecursivos(
                List.of(Algoritmo.FACTORIAL_ITERATIVO, Algoritmo.FACTORIAL_RECURSIVO), 1000));
    }

    private static void imprimir(List<Resultado> resultados) {
    for (Resultado r : resultados) {
        String tiempo;
        if (r.completado()) {
            tiempo = (long) r.tiempoNs() + " ns";
        } else {
            tiempo = "omitido";
        }
        System.out.println(r.algoritmo() + " | entrada = " + r.entrada() + " | " + tiempo);
    }
}
}
