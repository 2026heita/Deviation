package deviation.model;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * 考试结果快照（独立于 latent state）
 */
public final class ExamResult {

    public enum Variance { UP, STABLE, DOWN }

    private final int examWeek;
    private final Map<Subject, Double> subjectScores;
    private final double totalScore;
    private final double expectedTotal;
    private final Variance variance;
    private final String difficultyLabel;

    public ExamResult(int examWeek, Map<Subject, Double> subjectScores,
                      double expectedTotal, String difficultyLabel) {
        this.examWeek = examWeek;
        this.subjectScores = Collections.unmodifiableMap(new HashMap<>(subjectScores));
        double sum = 0;
        for (double v : subjectScores.values()) sum += v;
        this.totalScore = sum;
        this.expectedTotal = expectedTotal;
        double deviationPct = expectedTotal > 0 ? ((totalScore - expectedTotal) / expectedTotal) * 100 : 0;
        this.variance = deviationPct > 2 ? Variance.UP : (deviationPct < -2 ? Variance.DOWN : Variance.STABLE);
        this.difficultyLabel = difficultyLabel;
    }

    public int getExamWeek() { return examWeek; }
    public Map<Subject, Double> getSubjectScores() { return subjectScores; }
    public double getTotalScore() { return totalScore; }
    public double getExpectedTotal() { return expectedTotal; }
    public Variance getVariance() { return variance; }
    public String getDifficultyLabel() { return difficultyLabel; }
    public double getSubjectScore(Subject sb) {
        Double v = subjectScores.get(sb);
        return v != null ? v : 0.0;
    }
}
