package modelo;

/**
 * Resultado de ejemplo: este algoritmo, con esta entrada, tardo tantos nanosegundos.
 *
 * @param algoritmo  algoritmo medido
 * @param entrada    tamano del arreglo para busquedas o valor de N para iterativo o recursivo
 * @param tiempoNs   tiempo promedio por ejecucion en nanosegundos
 * @param completado falso en caso de que las mediciones no se pudieran hacer
 * @param nota       da una explicacion de porque no se puede llevar acabo la medicion
 */
public record Resultado(Algoritmo algoritmo, int entrada, double tiempoNs, boolean completado, String nota) {

    public static Resultado medido(Algoritmo algoritmo, int entrada, double tiempoNs) {
        return new Resultado(algoritmo, entrada, tiempoNs, true, "");
    }

    public static Resultado omitido(Algoritmo algoritmo, int entrada, String nota) {
        return new Resultado(algoritmo, entrada, Double.NaN, false, nota);
    }

    public double tiempoMs() {
        return tiempoNs / 1_000_000.0;
    }
}
