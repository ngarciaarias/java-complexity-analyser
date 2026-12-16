
package test;

public class AnalyzerTest {

    public int calculateScore(int[] values, int threshold) {
        int score = 0;

        // Simple if/else
        if (values == null) {
            return -1;
        } else {
            score += 1;
        }

        // Nested for loops
        for (int i = 0; i < values.length; i++) {
            for (int j = 0; j < values.length; j++) {

                if (values[i] > threshold) {
                    score += values[i];

                    if (values[j] % 2 == 0) {
                        score += values[j];
                    } else {
                        score -= 1;
                    }

                } else {
                    score -= 1;
                }
            }
        }

        // While loop
        int counter = 0;

        while (counter < values.length) {
            if (values[counter] < 0) {
                score -= 2;
            } else {
                score += 2;
            }

            counter++;
        }

        return score;
    }
}
