package util;

import java.util.function.Supplier;

/**
 * Mide el tiempo que tardan las operaciones, si la operacion es lenta se opto para llamar 2 veces
 * la operacion y la el numero que este en el medio es el que se topa, si la operacion es rapida se calculan
 * por lotes, un lote es cuantos camben en 1ms, se usan 9 y se saca la mediana
 */
public final class Medidor {

    private static final long OBJETIVO_LOTE = 1_000_000L;
    private static final long LIMITE_LENTA = 100_000_000L;
    private static final int LOTES = 9;
    private static final int CALENTAMIENTO = 20;
    private static final int LOTE_MAXIMO = 1 << 24;
    
    //se utiliza para guardar los resiltados de cada operacion con el fin de que sean ejecuatados si o si
    private static volatile int obligado;

    private Medidor() {
    }

    public static double medir(Supplier<?> operacion) {
        long inicio = System.nanoTime();
        absorber(operacion.get());
        long primera = System.nanoTime() - inicio;

        if (primera >= LIMITE_LENTA) {
            double[] tiempos = new double[3];
            tiempos[0] = primera;
            for (int i = 1; i < tiempos.length; i++) {
                tiempos[i] = tiempoLote(operacion, 1);
            }
            return mediana(tiempos);
        }

        for (int i = 0; i < CALENTAMIENTO; i++) {
            absorber(operacion.get());
        }

        int lote = 1;
        while (tiempoLote(operacion, lote) < OBJETIVO_LOTE && lote < LOTE_MAXIMO) {
            lote *= 2;
        }

        double[] tiempos = new double[LOTES];
        for (int i = 0; i < LOTES; i++) {
            tiempos[i] = tiempoLote(operacion, lote) / (double) lote;
        }
        return mediana(tiempos);
    }

    private static long tiempoLote(Supplier<?> operacion, int lote) {
        long inicio = System.nanoTime();
        for (int i = 0; i < lote; i++) {
            absorber(operacion.get());
        }
        return System.nanoTime() - inicio;
    }

    private static void absorber(Object resultado) {
        obligado ^= (resultado == null) ? 0 : resultado.hashCode();
    }

    private static double mediana(double[] valores) {
        double[] copia = valores.clone();
        java.util.Arrays.sort(copia);
        return copia[copia.length / 2];
    }
}
