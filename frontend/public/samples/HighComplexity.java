
public class HighComplexity {

    public double calculateScore(int[][] scores) {
        double total = 0;

        for (int i = 0; i < scores.length; i++) {
            for (int j = 0; j < scores[i].length; j++) {
                int score = scores[i][j];

                if (score >= 90) {
                    total += score * 1.2;
                } else if (score >= 75) {
                    total += score * 1.1;
                } else if (score >= 50) {
                    total += score;
                } else {
                    total += score * 0.5;
                }

                if (score > 0) {
                    if (score % 2 == 0) {
                        total += 2;
                    } else {
                        total += 1;
                    }
                }
            }
        }

        return total;
    }
}
