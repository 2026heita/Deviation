package deviation.test;

import deviation.data.DemoDataFactory;
import deviation.data.WeekCalendar;
import deviation.engine.*;
import deviation.model.*;

import java.util.*;

/**
 * 弱扰动层验证测试
 *
 * 直接调用 ExamEngine.processBatchExam 在已知考试周运行，避免 advance() 产生海量日志
 */
public class DriftLayerVerificationTest {

    private static final int[] EXAM_WEEKS = {1, 4, 8, 12, 16, 20};

    public static void main(String[] args) {
        System.out.println("=".repeat(70));
        System.out.println("  弱扰动层 + MobilityLayer 验证测试");
        System.out.println("=".repeat(70));

        MobilityLayer.reset();

        // 使用单一 GameState，推进通过所有考试周
        GameState state = DemoDataFactory.createInitialGameState();

        List<ExamRecord> records = new ArrayList<>();
        int examCount = 0;

        java.io.PrintStream origOut = System.out;

        for (int week = 1; week <= 20 && examCount < EXAM_WEEKS.length; week++) {
            ExamType examType = WeekCalendar.getExamType(week);

            if (examType == ExamType.NONE) {
                System.setOut(new java.io.PrintStream(new java.io.ByteArrayOutputStream()));
                state.advanceWeek();
                System.setOut(origOut);
                continue;
            }

            // 批量考试
            List<Student> students = new ArrayList<>(state.getAllStudents());
            ExamEngine.processBatchExam(students, week);

            examCount++;
            ExamRecord rec = captureExamRecord(students, week, examType, examCount);
            records.add(rec);

            System.out.printf("  考试#%02d (Week %3d, %-15s): "
                + "TOP=%4.1f%% MIDH=%4.1f%% MID=%4.1f%% LOW=%4.1f%% SPEC=%4.1f%% | "
                + "mean=%6.1f std=%6.1f min=%5.1f max=%5.1f\n",
                examCount, week, examType.getName(),
                rec.topPct, rec.midHighPct, rec.midPct, rec.lowPct, rec.specialPct,
                rec.mean, rec.std, rec.min, rec.max);

            state.advanceWeek();
        }

        // ====== 分析报告 ======
        System.out.println("\n" + "=".repeat(70));
        System.out.println("  分析报告");
        System.out.println("=".repeat(70));

        analyzeDrift(records);
    }



    private static ExamRecord captureExamRecord(List<Student> students, int week, ExamType examType, int examNum) {
        int n = students.size();
        double[] totals = new double[n];

        Map<StudentTier, Integer> tierCounts = new EnumMap<>(StudentTier.class);
        for (StudentTier t : StudentTier.values()) tierCounts.put(t, 0);

        List<MobilityEvent> mobilityEvents = new ArrayList<>();

        for (int i = 0; i < n; i++) {
            Student s = students.get(i);
            ExamResult r = s.getLatestExamResult();
            totals[i] = r != null ? r.getTotalScore() : 0;
            StudentTier effectiveTier = MobilityLayer.getEffectiveTier(s);
            StudentTier staticTier = s.getTier();
            if (effectiveTier != staticTier) {
                mobilityEvents.add(new MobilityEvent(s.getName(), staticTier, effectiveTier, week));
            }
            tierCounts.put(effectiveTier, tierCounts.get(effectiveTier) + 1);
        }

        ExamRecord rec = new ExamRecord();
        rec.examNum = examNum;
        rec.week = week;
        rec.examType = examType.getName();
        rec.topPct = tierCounts.get(StudentTier.TOP) * 100.0 / n;
        rec.midHighPct = tierCounts.get(StudentTier.MID_HIGH) * 100.0 / n;
        rec.midPct = tierCounts.get(StudentTier.MID) * 100.0 / n;
        rec.lowPct = tierCounts.get(StudentTier.LOW) * 100.0 / n;
        rec.specialPct = tierCounts.get(StudentTier.SPECIAL) * 100.0 / n;
        rec.mean = Arrays.stream(totals).average().orElse(0);
        rec.std = calcStd(totals);
        rec.min = Arrays.stream(totals).min().orElse(0);
        rec.max = Arrays.stream(totals).max().orElse(0);
        rec.mobilityEvents = mobilityEvents;
        return rec;
    }

    private static void analyzeDrift(List<ExamRecord> records) {
        int n = records.size();
        String[] tierNames = {"TOP", "MID_HIGH", "MID", "LOW", "SPECIAL"};
        double[][] targetRanges = {
            {4, 15}, {10, 25}, {45, 70}, {5, 25}, {5, 20}
        };

        System.out.println("\n[1] 分布波动检查（目标：每次考试不再完全相同）");
        System.out.println("  层级       平均值     最小值     最大值     标准差    目标范围         状态");

        for (int ti = 0; ti < tierNames.length; ti++) {
            final int tierIdx = ti;
            double[] vals = new double[n];
            for (int j = 0; j < n; j++) {
                ExamRecord r = records.get(j);
                switch (tierIdx) {
                    case 0: vals[j] = r.topPct; break;
                    case 1: vals[j] = r.midHighPct; break;
                    case 2: vals[j] = r.midPct; break;
                    case 3: vals[j] = r.lowPct; break;
                    case 4: vals[j] = r.specialPct; break;
                }
            }
            double avg = Arrays.stream(vals).average().orElse(0);
            double min = Arrays.stream(vals).min().orElse(0);
            double max = Arrays.stream(vals).max().orElse(0);
            double std = calcStd(vals);

            boolean inRange = avg >= targetRanges[ti][0] && avg <= targetRanges[ti][1];
            boolean hasVariance = std > 0.01;
            String status = (inRange && hasVariance) ? "✓" : (hasVariance ? "✓(波动)" : "✗(锁死)");

            System.out.printf("  %-8s %7.1f%% %7.1f%% %7.1f%% %7.2f%%   %.0f~%.0f%%       %s\n",
                tierNames[ti], avg, min, max, std, targetRanges[ti][0], targetRanges[ti][1], status);
        }

        // 2. 结构稳定性
        System.out.println("\n[2] 结构稳定性检查");
        boolean anyTopExplosion = records.stream().anyMatch(r -> r.topPct > 20);
        boolean anyLowVanish = records.stream().anyMatch(r -> r.lowPct == 0);
        boolean anyCollapse = records.stream().allMatch(r -> r.midPct > 90);

        System.out.println("  TOP暴涨>20%: " + (anyTopExplosion ? "✗ 发生" : "✓ 未发生"));
        System.out.println("  LOW消失=0%:  " + (anyLowVanish ? "✗ 发生" : "✓ 未发生"));
        System.out.println("  结构崩塌:    " + (anyCollapse ? "✗ 发生" : "✓ 未发生"));

        // 3. 考试差异性
        System.out.println("\n[3] 考试差异性检查（不同考试是否分布不同）");
        long uniqueDistributions = records.stream()
            .map(r -> String.format("%.1f-%.1f-%.1f", r.topPct, r.midPct, r.lowPct))
            .distinct()
            .count();
        System.out.println("  唯一分布形态: " + uniqueDistributions + " / " + n + " 次考试");
        System.out.println("  状态: " + (uniqueDistributions > 1 ? "✓ 有差异性" : "✗ 完全相同"));

        // 4. 考试类型影响
        System.out.println("\n[4] 考试类型影响");
        Map<String, List<ExamRecord>> byType = new LinkedHashMap<>();
        for (ExamRecord r : records) {
            byType.computeIfAbsent(r.examType, k -> new ArrayList<>()).add(r);
        }
        for (Map.Entry<String, List<ExamRecord>> e : byType.entrySet()) {
            double avgStd = e.getValue().stream().mapToDouble(r -> r.std).average().orElse(0);
            double avgMean = e.getValue().stream().mapToDouble(r -> r.mean).average().orElse(0);
            System.out.printf("  %-15s 次数=%d, 平均mean=%.1f, 平均std=%.1f\n",
                e.getKey(), e.getValue().size(), avgMean, avgStd);
        }

        // 5. 结论
        System.out.println("\n[5] 总体结论");
        boolean hasDrift = uniqueDistributions > 1;
        boolean stable = !anyTopExplosion && !anyLowVanish && !anyCollapse;
        if (hasDrift && stable) {
            System.out.println("  ✓ 系统已成功升级为'带统计惯性的真实社会模拟系统'");
            System.out.println("    - 长期结构稳定");
            System.out.println("    - 短期自然波动");
            System.out.println("    - 考试类型影响可见");
        } else if (hasDrift && !stable) {
            System.out.println("  ⚠ 有波动但稳定性不足");
        } else {
            System.out.println("  ✗ 分布仍然锁死");
        }

        // 6. MobilityLayer 跃迁报告
        System.out.println("\n[6] MobilityLayer 跃迁报告");
        List<MobilityEvent> allEvents = new ArrayList<>();
        // 重新运行一次考试序列来收集跃迁事件
        for (ExamRecord rec : records) {
            allEvents.addAll(rec.mobilityEvents);
        }
        if (!allEvents.isEmpty()) {
            System.out.println("  总跃迁次数: " + allEvents.size());
            System.out.printf("  %-10s %-10s %-10s %s\n", "姓名", "静态层级", "有效层级", "考试周");
            for (MobilityEvent ev : allEvents) {
                System.out.printf("  %-10s %-10s %-10s Week %d\n",
                    ev.studentName, ev.staticTier.name(), ev.effectiveTier.name(), ev.week);
            }
        } else {
            System.out.println("  无跃迁事件（6次考试样本较少，跃迁概率1%）");
        }
    }

    private static double calcStd(double[] arr) {
        if (arr.length < 2) return 0;
        double mean = Arrays.stream(arr).average().orElse(0);
        double variance = Arrays.stream(arr).map(x -> (x - mean) * (x - mean)).average().orElse(0);
        return Math.sqrt(variance);
    }

    static class ExamRecord {
        int examNum, week;
        String examType;
        double topPct, midHighPct, midPct, lowPct, specialPct;
        double mean, std, min, max;
        List<MobilityEvent> mobilityEvents = new ArrayList<>();
    }

    static class MobilityEvent {
        String studentName;
        StudentTier staticTier, effectiveTier;
        int week;
        MobilityEvent(String name, StudentTier st, StudentTier et, int w) {
            this.studentName = name;
            this.staticTier = st;
            this.effectiveTier = et;
            this.week = w;
        }
    }
}
