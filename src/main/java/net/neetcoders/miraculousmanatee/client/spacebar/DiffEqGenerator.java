package net.neetcoders.miraculousmanatee.client.spacebar;

import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Random initial-value problems whose answer is always an exact integer, for the {@code /remove_notice} quiz.
 * Plain Java on purpose: no Minecraft classes, so it is easy to read and tweak.
 *
 * <p>{@link #next(int)} takes a difficulty: 0 is the easiest, every step up widens the random ranges (bigger
 * coefficients and evaluation points), up to {@value #MAX_DIFFICULTY}. Answers always stay exact integers far below
 * {@code Long.MAX_VALUE}. From difficulty 3 there is a small chance of a "neutron star" question whose answer is a
 * word instead of a number.
 */
public final class DiffEqGenerator {
    /** Difficulty above this behaves exactly like this, so numbers never get silly. */
    public static final int MAX_DIFFICULTY = 5;
    private static final int NEUTRON_STAR_MIN_DIFFICULTY = 3;
    /** 1 in this many questions is a neutron star, once the difficulty allows it. */
    private static final int NEUTRON_STAR_ODDS = 8;
    private static final double TOLERANCE = 1e-6;
    private static final Random RANDOM = new Random();

    /**
     * One quiz question.
     *
     * @param text          what the player sees
     * @param answer        the exact numeric answer (unused, 0, for word questions)
     * @param acceptedWords words accepted as the answer (case-insensitive); empty for normal numeric questions
     */
    public record Question(String text, long answer, List<String> acceptedWords) {
        /** A normal question with a numeric answer. */
        public Question(String text, long answer) {
            this(text, answer, List.of());
        }

        /** True if the answer is a word rather than a number. */
        public boolean isWordQuestion() {
            return !acceptedWords.isEmpty();
        }

        /**
         * True if {@code input} is one of the accepted words (ignoring case), or, for numeric questions, parses as a
         * number within {@value #TOLERANCE} of the answer.
         */
        public boolean isCorrect(String input) {
            if (input == null) {
                return false;
            }
            String trimmed = input.trim();
            for (String word : acceptedWords) {
                if (word.toLowerCase(Locale.ROOT).equals(trimmed.toLowerCase(Locale.ROOT))) {
                    return true;
                }
            }
            if (isWordQuestion()) {
                return false;
            }
            try {
                double value = Double.parseDouble(trimmed);
                return Math.abs(value - answer) < TOLERANCE;
            } catch (NumberFormatException e) {
                return false;
            }
        }
    }

    private DiffEqGenerator() {
    }

    /** An easy question (difficulty 0). */
    public static Question next() {
        return next(0);
    }

    /** A question at the given difficulty (0 = easiest; anything above {@value #MAX_DIFFICULTY} is capped). */
    public static Question next(int difficulty) {
        int d = Math.max(0, Math.min(difficulty, MAX_DIFFICULTY));
        if (d >= NEUTRON_STAR_MIN_DIFFICULTY && RANDOM.nextInt(NEUTRON_STAR_ODDS) == 0) {
            return neutronStar();
        }
        return switch (RANDOM.nextInt(5)) {
            case 0 -> exponentialGrowth(d);
            case 1 -> exponentialDecay(d);
            case 2 -> power(d);
            case 3 -> secondOrder(d);
            default -> separable(d);
        };
    }

    /** y' = k*y, y(0) = a, so y = a*e^(kx) and y(ln b) = a*b^k. Largest answer: 15 * 5^5. */
    private static Question exponentialGrowth(int d) {
        int k = between(1, 3 + d / 2);
        int a = between(1, 5 + 2 * d);
        int b = between(2, 3 + d / 2);
        String text = "y′ = " + coefficient(k) + "y,  y(0) = " + a + ".  Find y(ln " + b + ").";
        return new Question(text, a * pow(b, k));
    }

    /** y' = -k*y, y(0) = m*b^k, so y(ln b) = m. Largest y(0): 24 * 5^4. */
    private static Question exponentialDecay(int d) {
        int k = between(1, 2 + d / 2);
        int m = between(1, 9 + 3 * d);
        int b = between(2, 3 + d / 2);
        String text = "y′ = −" + coefficient(k) + "y,  y(0) = " + (m * pow(b, k)) + ".  Find y(ln " + b + ").";
        return new Question(text, m);
    }

    /** y' = (n+1)*x^n, y(0) = a, so y = x^(n+1) + a. Largest answer: 29 + 5^6. */
    private static Question power(int d) {
        int n = between(1, 3 + d / 2);
        int a = between(0, 9 + 4 * d);
        int b = between(1, 3 + d / 2);
        String text = "y′ = " + (n + 1) + "x" + superscript(n) + ",  y(0) = " + a + ".  Find y(" + b + ").";
        return new Question(text, a + pow(b, n + 1));
    }

    /** y'' = 6x, y(0) = a, y'(0) = c, so y = x^3 + c*x + a. Largest answer: 5^3 + 14*5 + 20. */
    private static Question secondOrder(int d) {
        int a = between(0, 5 + 3 * d);
        int c = between(0, 4 + 2 * d);
        int b = between(1, 3 + d / 2);
        String text = "y″ = 6x,  y(0) = " + a + ",  y′(0) = " + c + ".  Find y(" + b + ").";
        return new Question(text, pow(b, 3) + (long) c * b + a);
    }

    /** y' = y^2, y(0) = 1 is separable: y = 1/(1-x), so y((m-1)/m) = m. */
    private static Question separable(int d) {
        int m = between(2, 6 + d);
        String text = "y′ = y²,  y(0) = 1.  Find y(" + (m - 1) + "/" + m + ").";
        return new Question(text, m);
    }

    /** The rare joke question. Only words count. */
    private static Question neutronStar() {
        String text = "A student turns in a neutron star. Density → ∞. Find the autograder's runtime.";
        return new Question(text, 0, List.of("infinity", "inf", "∞"));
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
            case 4 -> "⁴";
            case 5 -> "⁵";
            case 6 -> "⁶";
            default -> "^" + n;
        };
    }
}
