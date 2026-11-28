package algoritmos;

import java.math.BigInteger;

public class AlgoritmosIterativosRecursivos {
    // puse los iterativos recursivos aqui de una mas facil
    // uso el biginteger para evitar los desbordamientos los overflow 
    // fibonacci con complejidad O(n)
    public static BigInteger fibonacciIterativo(int n) {
        if (n <= 0) {
            return BigInteger.ZERO;
        }
        if (n == 1) {
            return BigInteger.ONE;
        }

        BigInteger anterior = BigInteger.ZERO;
        BigInteger actual = BigInteger.ONE;

        for (int i = 2; i <= n; i++) {
            BigInteger siguiente = anterior.add(actual);
            anterior = actual;
            actual = siguiente;
        }
        return actual;
    }

    // fibonacci recursivo con complejidad O(2^n)
    public static BigInteger fibonacciRecursivo(int n) {
        if (n <= 0) return BigInteger.ZERO;
        if (n == 1) return BigInteger.ONE;
        return fibonacciRecursivo(n - 1).add(fibonacciRecursivo(n - 2));
    }

    // el de potencia con complejidad O(n)
    public static BigInteger potenciaIterativa(int base, int exponente) {
        BigInteger resultado = BigInteger.ONE;
        BigInteger b = BigInteger.valueOf(base);
        for (int i = 0; i < exponente; i++) {
            resultado = resultado.multiply(b);
        }
        return resultado;
    }

    // potencia recursiva con complejidad O(n)
    public static BigInteger potenciaRecursiva(int base, int exponente) {
        if (exponente == 0) return BigInteger.ONE;
        return BigInteger.valueOf(base).multiply(potenciaRecursiva(base, exponente - 1));
    }

    // factorial con complejidad O(n)
    public static BigInteger factorialIterativo(int n) {
        BigInteger resultado = BigInteger.ONE;
        for (int i = 2; i <= n; i++) {
            resultado = resultado.multiply(BigInteger.valueOf(i));
        }
        return resultado;
    }

    // el recursivo del factocial con complejidad O(n)
    public static BigInteger factorialRecursivo(int n) {
        if (n <= 1) return BigInteger.ONE;
        return BigInteger.valueOf(n).multiply(factorialRecursivo(n - 1));
    }
}
