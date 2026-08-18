package deviation.test;

import deviation.data.DemoDataFactory;
import deviation.data.WeekCalendar;
import deviation.engine.*;
import deviation.model.*;

import java.util.*;

/**
 * PopulationEvolutionLayer 验证测试
 * 验证长期结构漂移是否正确工作
 */
public class PopulationEvolutionTest {

    public static void main(String[] args) {
        System.out.println("=== PopulationEvolutionLayer Stress Test ===");
        PopulationEvolutionLayer layer = new PopulationEvolutionLayer();

        GameState state = DemoDataFactory.createInitialGameState();
        List<Student> students = new ArrayList<>(state.getAllStudents());

        int examCount = 0;
        List<Map<StudentTier, Double>> weightHistory = new ArrayList<>();

        // 运行 60 周（~6次考试）
        for (int week = 1; week <= 60; week++) {
            ExamType examType = WeekCalendar.getExamType(week);
            if (examType != ExamType.NONE) {
                examCount++;

                ExamEngine.processBatchExam(students, week);

                // 记录演化后的权重
                Map<StudentTier, Double> weights = layer.getTierWeights();
                weightHistory.add(new EnumMap<>(weights));

                // 打印当前分布
                Map<StudentTier, Integer> counts = countEffectiveTiers(students);
                int n = students.size();
                System.out.printf("  Exam #%d (Week %d): TOP=%.0f%% MIDH=%.0f%% MID=%.0f%% LOW=%.0f%% SPEC=%.0f%%\n",
                    examCount, week,
                    counts.get(StudentTier.TOP) * 100.0 / n,
                    counts.get(StudentTier.MID_HIGH) * 100.0 / n,
                    counts.get(StudentTier.MID) * 100.0 / n,
                    counts.get(StudentTier.LOW) * 100.0 / n,
                    counts.get(StudentTier.SPECIAL) * 100.0 / n);
            }

            if (examType != ExamType.NONE) {
                state.advanceWeek();
            }
        }

        // 分析
        System.out.println("\n=== 演化分析 ===");
        if (weightHistory.size() >= 2) {
            Map<StudentTier, Double> first = weightHistory.get(0);
            Map<StudentTier, Double> last = weightHistory.get(weightHistory.size() - 1);
            System.out.println("\n  层级权重变化:");
            for (StudentTier t : StudentTier.values()) {
                double f = first.getOrDefault(t, 0.0);
                double l = last.getOrDefault(t, 0.0);
                double delta = l - f;
                System.out.printf("    %-8s: %.3f → %.3f (Δ=%.3f)\n", t.name(), f, l, delta);
            }

            boolean anyDrift = false;
            for (StudentTier t : StudentTier.values()) {
                double f = first.getOrDefault(t, 0.0);
                double l = last.getOrDefault(t, 0.0);
                if (Math.abs(l - f) > 0.001) {
                    anyDrift = true;
                    break;
                }
            }

            System.out.println("\n  长期漂移检测: " + (anyDrift ? "✓ 存在演化" : "✗ 无漂移"));

            // 边界检查
            boolean allInRange = true;
            for (Map<StudentTier, Double> w : weightHistory) {
                for (StudentTier t : StudentTier.values()) {
                    double v = w.getOrDefault(t, 0.0);
                    if (v < 0.02 || v > 0.50) {
                        allInRange = false;
                        System.out.printf("  ✗ 边界违规: %s = %.3f\n", t.name(), v);
                    }
                }
            }
            System.out.println("  边界保护: " + (allInRange ? "✓ 全部在范围内" : "✗ 有越界"));
        }

        // 最终权重
        System.out.println("\n=== 当前演化后权重 ===");
        Map<StudentTier, Double> finalWeights = layer.getTierWeights();
        double sum = 0;
        for (StudentTier t : StudentTier.values()) {
            double w = finalWeights.getOrDefault(t, 0.0);
            sum += w;
            System.out.printf("  %-8s: %.3f\n", t.name(), w);
        }
        System.out.printf("  总和: %.3f\n", sum);
    }

    private static Map<StudentTier, Integer> countEffectiveTiers(List<Student> students) {
        Map<StudentTier, Integer> counts = new EnumMap<>(StudentTier.class);
        for (StudentTier t : StudentTier.values()) counts.put(t, 0);
        for (Student s : students) {
            StudentTier t = MobilityLayer.getEffectiveTier(s);
            counts.put(t, counts.get(t) + 1);
        }
        return counts;
    }
}
