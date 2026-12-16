package net.neetcoders.miraculousmanatee.client.spacebar;

import java.util.Random;

/**
 * Random initial-value problems whose answer is always an exact integer, for the {@code /remove_notice} quiz.
 * Plain Java on purpose: no Minecraft classes, so it is easy to read and tweak.
 */
public final class DiffEqGenerator {
    private static final double TOLERANCE = 1e-6;
    private static final Random RANDOM = new Random();

    /** One quiz question: the text shown to the player and the exact answer. */
    public record Question(String text, long answer) {
        /** True if {@code input} parses as a number within {@value #TOLERANCE} of the answer. */
        public boolean isCorrect(String input) {
            if (input == null) {
                return false;
            }
            try {
                double value = Double.parseDouble(input.trim());
                return Math.abs(value - answer) < TOLERANCE;
            } catch (NumberFormatException e) {
                return false;
            }
        }
    }

    private DiffEqGenerator() {
    }

    public static Question next() {
        return switch (RANDOM.nextInt(4)) {
            case 0 -> exponentialGrowth();
            case 1 -> exponentialDecay();
            case 2 -> power();
            default -> secondOrder();
        };
    }

    /** y' = k*y, y(0) = a, so y = a*e^(kx) and y(ln b) = a*b^k. */
    private static Question exponentialGrowth() {
        int k = between(1, 3);
        int a = between(1, 5);
        int b = between(2, 3);
        String text = "dy/dx = " + coefficient(k) + "y,  y(0) = " + a + ".  Find y(ln " + b + ").";
        return new Question(text, a * pow(b, k));
    }

    /** y' = -k*y, y(0) = m*b^k, so y(ln b) = m. */
    private static Question exponentialDecay() {
        int k = between(1, 2);
        int m = between(1, 9);
        int b = between(2, 3);
        String text = "dy/dx = -" + coefficient(k) + "y,  y(0) = " + (m * pow(b, k)) + ".  Find y(ln " + b + ").";
        return new Question(text, m);
    }

    /** y' = (n+1)*x^n, y(0) = a, so y = x^(n+1) + a. */
    private static Question power() {
        int n = between(1, 3);
        int a = between(0, 9);
        int b = between(1, 3);
        String text = "dy/dx = " + (n + 1) + "x" + superscript(n) + ",  y(0) = " + a + ".  Find y(" + b + ").";
        return new Question(text, a + pow(b, n + 1));
    }

    /** y'' = 6x, y(0) = a, y'(0) = c, so y = x^3 + c*x + a. */
    private static Question secondOrder() {
        int a = between(0, 5);
        int c = between(0, 4);
        int b = between(1, 3);
        String text = "d²y/dx² = 6x,  y(0) = " + a + ",  y'(0) = " + c + ".  Find y(" + b + ").";
        return new Question(text, pow(b, 3) + (long) c * b + a);
    }

    private static int between(int min, int max) {
        return min + RANDOM.nextInt(max - min + 1);
    }

    private static long pow(int base, int exponent) {
        long result = 1;
        for (int i = 0; i < exponent; i++) {
            result *= base;
        }
        return result;
    }

    /** "y" for 1, "2y" for 2 and so on. */
    private static String coefficient(int k) {
        return k == 1 ? "" : String.valueOf(k);
    }

    private static String superscript(int n) {
        return switch (n) {
            case 1 -> "";
            case 2 -> "²";
            case 3 -> "³";
            default -> "^" + n;
        };
    }
}
