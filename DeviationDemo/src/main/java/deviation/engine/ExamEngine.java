package deviation.engine;

import deviation.data.WeekCalendar;
import deviation.model.*;

import java.util.*;

public class ExamEngine {



    /** 统计最近100场考试的TOP5数据 */
    private static final List<ExamAuditRecord> auditHistory = new ArrayList<>();
    private static final int MAX_AUDIT = 100;

    public static void processExam(Student student, int week) {
        ExamType examType = WeekCalendar.getExamType(week);
        if (examType == ExamType.NONE) return;

        // 保存旧分数用于后续对比
        for (Subject s : Subject.values()) {
            SubjectState state = student.getSubjectState(s);
            state.setLastScore(state.getCurrentScore());
        }

        // 生成独立考试快照（结构化公式，不参与 ranking）
        ExamResult rawResult = ExamGenerator.generate(student, examType, new Random(), week);

        // 施加考试环境约束（难度压缩、时间损失、能力断层）
        ExamResult constrainedResult = ExamConstraintSystem.apply(rawResult, examType, student);

        // 施加考试拓扑结构（题型分布、时间压力、认知摩擦）
        ExamResult finalResult = ExamTopology.apply(constrainedResult, examType, student);

        student.setLatestExamResult(finalResult);

        // 用 ExamResult 的结构化成绩更新 latent state（用于 growth/ranking 系统）
        Map<Subject, Double> examScores = finalResult.getSubjectScores();
        for (Subject s : Subject.coreSubjects()) {
            SubjectState state = student.getSubjectState(s);
            double examScore = examScores.get(s);
            // 将卷面分数映射回 0~100 的 latent 尺度
            double maxScore = s.getMaxScore();
            double latentScore = (examScore / maxScore) * 100.0;
            state.setCurrentScore(latentScore);
        }

        // 更新总分（基于结构化考试结果）
        student.setTotalScore(finalResult.getTotalScore());
    }

    /**
     * 批量考试处理：先生成所有学生结果，再施加分布锁定
     *
     * 数据流：
     *   ExamGenerator → ExamConstraintSystem → ExamTopology → DistributionLock → FinalNormalization → Mobility → final
     */
    public static void processBatchExam(List<Student> students, int week) {
        processBatchExam(students, week, new Random(), new Random(), new Random());
    }

    public static void processBatchExam(List<Student> students, int week, SimulationRandomContext ctx) {
        processBatchExam(students, week,
            ctx.get(RandomChannel.EXAM),
            ctx.get(RandomChannel.DISTRIBUTION),
            ctx.get(RandomChannel.MOBILITY));
    }

    public static void processBatchExam(List<Student> students, int week,
                                        Random examRandom, Random distributionRandom, Random mobilityRandom) {
        ExamType examType = WeekCalendar.getExamType(week);
        if (examType == ExamType.NONE) return;

        // Phase 1: 逐学生生成拓扑结果（不含分布锁定）
        Map<Student, ExamResult> generatorResults = new HashMap<>();
        Map<Student, ExamResult> constraintResults = new HashMap<>();
        Map<Student, ExamResult> topologyResults = new HashMap<>();
        for (Student student : students) {
            // 保存旧分数
            for (Subject s : Subject.values()) {
                SubjectState state = student.getSubjectState(s);
                state.setLastScore(state.getCurrentScore());
            }

            ExamResult generated = ExamGenerator.generate(student, examType, examRandom, week);
            ExamResult constrained = ExamConstraintSystem.apply(generated, examType, student);
            ExamResult topoResult = ExamTopology.apply(constrained, examType, student);
            generatorResults.put(student, generated);
            constraintResults.put(student, constrained);
            topologyResults.put(student, topoResult);
        }

        // 打印 TOP 学生六科明细
        printTopStudentSubjectDetails(students, generatorResults, constraintResults, topologyResults, week, examType);

        // Phase 2: 分布锁定（全班维度，含弱扰动）；按稳定 population index 逐学生消费 RNG，保证跨运行可复现
        Map<Student, ExamResult> lockedResults = DistributionLock.apply(topologyResults, examType, distributionRandom, students);

        // Phase 3: 最终归一化（保留 TOP/SPECIAL 差异，防止分布塌缩）
        Map<Student, ExamResult> normalizedResults = FinalNormalizationLayer.apply(lockedResults);

        // Phase 4: 状态层（临时层级跃迁）
        // Mobility 只更新结构状态，不修改任何考试分数；
        // 证据使用分布锁定前的 topologyResults，避免 DistributionLock 掩盖真实偏离。
        MobilityLayer.updateMobilityState(topologyResults, examType, students, mobilityRandom);

        // === 增益审计：打印 TOP5 学生全链路分数 ===
        auditAndPrintTop5(students, topologyResults, lockedResults, normalizedResults, week);

        // === Tier 级别诊断：按有效 Tier 分组输出完整统计 ===
        printTierDistribution(students, normalizedResults, week);

        // Phase 5: 写回 Student（latent state + totalScore）
        // Final == FinalNorm（Mobility 不再修改本场考试分数，只是状态层）
        for (Student student : students) {
            ExamResult locked = normalizedResults.get(student);
            if (locked == null) continue;

            student.setLatestExamResult(locked);

            Map<Subject, Double> examScores = locked.getSubjectScores();
            for (Subject s : Subject.coreSubjects()) {
                SubjectState state = student.getSubjectState(s);
                double examScore = examScores.get(s);
                double maxScore = s.getMaxScore();
                double latentScore = (examScore / maxScore) * 100.0;
                state.setCurrentScore(latentScore);
            }
            student.setTotalScore(locked.getTotalScore());
        }
    }

    /** 打印 TOP 学生六科明细（Generator → Constraint → Topology 逐层追踪） */
    private static void printTopStudentSubjectDetails(List<Student> students,
            Map<Student, ExamResult> generatorResults,
            Map<Student, ExamResult> constraintResults,
            Map<Student, ExamResult> topologyResults, int week, ExamType examType) {
        if (topologyResults.isEmpty()) return;

        // 找到最终分数最高的学生
        Student topStudent = null;
        double topScore = -1;
        for (Student s : students) {
            ExamResult r = topologyResults.get(s);
            if (r != null && r.getTotalScore() > topScore) {
                topScore = r.getTotalScore();
                topStudent = s;
            }
        }
        if (topStudent == null) return;

        ExamResult genR = generatorResults.get(topStudent);
        ExamResult constraintR = constraintResults.get(topStudent);
        ExamResult topoR = topologyResults.get(topStudent);
        if (genR == null || constraintR == null || topoR == null) return;

        System.out.println("========== [SUBJECT-AUDIT] Week " + week + " ExamType=" + examType + " TOP=" + topStudent.getName()
            + " (baseTier=" + topStudent.getTier() + ", effTier=" + EffectiveTierResolver.resolve(topStudent) + ") ==========");

        for (Subject sb : Subject.coreSubjects()) {
            double genScore = genR.getSubjectScores().get(sb);
            double constraintScore = constraintR.getSubjectScores().get(sb);
            double topoScore = topoR.getSubjectScores().get(sb);

            // 获取 base ability（静态）
            double baseAbility = 0;
            if (topStudent.getExamProfile() != null) {
                baseAbility = topStudent.getExamProfile().getAbility(sb);
            }
            
            // 获取 effective ability（动态）- 使用真实考试类型
            double effectiveAbility = AcademicAbilityResolver.resolve(topStudent, sb, examType);

            System.out.printf("  %-8s: base=%.0f  effective=%.0f  Generator=%.1f  Constraint=%.1f  Topology=%.1f%n",
                sb, baseAbility, effectiveAbility, genScore, constraintScore, topoScore);
        }
        System.out.println();
    }

    /** 增益审计：打印 TOP5 学生在各层的分数，并统计历史分布 */
    private static void auditAndPrintTop5(
            List<Student> students,
            Map<Student, ExamResult> topoResults,
            Map<Student, ExamResult> lockedResults,
            Map<Student, ExamResult> normalizedResults,
            int week) {

        // 按最终分数排序
        List<AuditEntry> entries = new ArrayList<>();
        for (Student s : students) {
            ExamResult finalR = normalizedResults.get(s);
            if (finalR == null) continue;
            entries.add(new AuditEntry(
                s,
                topoResults.get(s).getTotalScore(),
                lockedResults.get(s).getTotalScore(),
                finalR.getTotalScore(),
                getMaxSubject(topoResults.get(s)),
                getMaxSubject(finalR)
            ));
        }
        entries.sort((a, b) -> Double.compare(b.normTotal, a.normTotal));

        // 打印 TOP5
        System.out.println("========== [AUDIT] Week " + week + " TOP5 ==========");
        int count = Math.min(5, entries.size());
        for (int i = 0; i < count; i++) {
            AuditEntry e = entries.get(i);
            StudentTier baseTier = e.student.getTier();
            StudentTier effectiveTier = EffectiveTierResolver.resolve(e.student);
            System.out.printf("  %s: baseTier=%s effectiveTier=%s%n", e.student.getName(), baseTier, effectiveTier);
            System.out.printf("    Topology     = %.1f  (maxSubject=%.1f)%n", e.topoTotal, e.topoMaxSubject);
            System.out.printf("    Distribution = %.1f  (Δ=%.1f)%n", e.lockedTotal, e.lockedTotal - e.topoTotal);
            System.out.printf("    FinalNorm    = %.1f  (Δ=%.1f)%n", e.normTotal, e.normTotal - e.lockedTotal);
            System.out.printf("    Final        = %.1f  (== FinalNorm)%n%n", e.normTotal);

            // 记录审计数据
            auditHistory.add(new ExamAuditRecord(
                week, e.student.getName(), effectiveTier,
                e.topoTotal, e.lockedTotal, e.normTotal,
                e.topoMaxSubject, e.normMaxSubject
            ));
        }

        // 清理历史记录
        while (auditHistory.size() > MAX_AUDIT) {
            auditHistory.remove(0);
        }

        // 每10场考试打印一次统计汇总
        if (week % 5 == 0 && auditHistory.size() > 10) {
            printAuditSummary();
        }
    }

    private static double getMaxSubject(ExamResult result) {
        double max = 0;
        for (double v : result.getSubjectScores().values()) {
            if (v > max) max = v;
        }
        return max;
    }

    /** 统计汇总 */
    private static void printAuditSummary() {
        if (auditHistory.isEmpty()) return;

        double[] finals = auditHistory.stream().mapToDouble(a -> a.normTotal).toArray();
        double[] subjMaxs = auditHistory.stream().mapToDouble(a -> a.normMaxSubject).toArray();

        Arrays.sort(finals);
        Arrays.sort(subjMaxs);

        int n = finals.length;
        System.out.println("========== [AUDIT SUMMARY] n=" + n + " ==========");
        System.out.printf("  TOP1 Mean=%.1f  P95=%.1f  Max=%.1f%n",
            mean(finals), p95(finals), max(finals));
        System.out.printf("  SubjectMax Mean=%.1f  P95=%.1f  Max=%.1f%n",
            mean(subjMaxs), p95(subjMaxs), max(subjMaxs));
        System.out.printf("  现实校验: TOP1 Mean∈[850,930] P95<950 Max<980%n");
        System.out.printf("  单科校验: SubjectMax Mean∈[130,145] P95<148 Max≤150%n");
        System.out.println("================================================");
    }

    private static double mean(double[] arr) {
        if (arr.length == 0) return 0;
        double sum = 0;
        for (double v : arr) sum += v;
        return sum / arr.length;
    }

    private static double p95(double[] sorted) {
        if (sorted.length == 0) return 0;
        int idx = (int) Math.ceil(sorted.length * 0.95) - 1;
        return sorted[Math.max(0, Math.min(idx, sorted.length - 1))];
    }

    private static double max(double[] arr) {
        double m = Double.NEGATIVE_INFINITY;
        for (double v : arr) if (v > m) m = v;
        return m;
    }

    private static class AuditEntry {
        final Student student;
        final double topoTotal, lockedTotal, normTotal;
        final double topoMaxSubject, normMaxSubject;
        AuditEntry(Student s, double topo, double locked, double norm, double topoMax, double normMax) {
            this.student = s;
            this.topoTotal = topo; this.lockedTotal = locked; this.normTotal = norm;
            this.topoMaxSubject = topoMax; this.normMaxSubject = normMax;
        }
    }

    private static class ExamAuditRecord {
        final int week;
        final String name;
        final StudentTier tier;
        final double topoTotal, lockedTotal, normTotal;
        final double topoMaxSubject, normMaxSubject;
        ExamAuditRecord(int week, String name, StudentTier tier,
                        double topo, double locked, double norm,
                        double topoMax, double normMax) {
            this.week = week; this.name = name; this.tier = tier;
            this.topoTotal = topo; this.lockedTotal = locked; this.normTotal = norm;
            this.topoMaxSubject = topoMax; this.normMaxSubject = normMax;
        }
    }

    /** 按 Tier 分组输出完整统计 + 理论目标区间对比 */
    private static void printTierDistribution(List<Student> students, Map<Student, ExamResult> results, int week) {
        if (results == null || results.isEmpty()) return;

        // 按有效 Tier 分组
        Map<StudentTier, List<Double>> tierScores = new TreeMap<>();
        for (Student s : students) {
            ExamResult r = results.get(s);
            if (r == null) continue;
            StudentTier tier = EffectiveTierResolver.resolve(s);
            tierScores.computeIfAbsent(tier, k -> new ArrayList<>()).add(r.getTotalScore());
        }

        // 理论目标区间
        String[] tierNames = {"TOP", "MID_HIGH", "MID", "LOW", "SPECIAL"};
        double[] targetMin = {850, 720, 550, 350, 400};
        double[] targetMax = {930, 850, 720, 550, 750};

        System.out.println("========== [TIER-DIAG] Week " + week + " ==========");
        for (int i = 0; i < tierNames.length; i++) {
            StudentTier tier = StudentTier.valueOf(tierNames[i]);
            List<Double> scores = tierScores.get(tier);
            if (scores == null || scores.isEmpty()) {
                System.out.printf("  %-10s: [无学生]  目标区间: %.0f~%.0f%n", tierNames[i], targetMin[i], targetMax[i]);
                continue;
            }

            Collections.sort(scores);
            double mean = mean(scores);
            double median = scores.get(scores.size() / 2);
            double max = scores.get(scores.size() - 1);
            double p95Idx = Math.ceil(scores.size() * 0.95) - 1;
            double p95 = scores.get((int) Math.max(0, Math.min(p95Idx, scores.size() - 1)));

            System.out.printf("  %-10s: n=%d  Mean=%.0f  P50=%.0f  P95=%.0f  Max=%.0f  目标区间: %.0f~%.0f%n",
                tierNames[i], scores.size(), mean, median, p95, max, targetMin[i], targetMax[i]);
            System.out.printf("             学生: ");
            for (Student s : students) {
                StudentTier baseTier = s.getTier();
                if (EffectiveTierResolver.resolve(s) == tier) {
                    ExamResult r = results.get(s);
                    if (r != null) {
                        String marker = (baseTier != tier) ? "(" + baseTier + "→eff" + tier + ")" : "";
                        System.out.printf("%s=%.0f%s  ", s.getName(), r.getTotalScore(), marker);
                    }
                }
            }
            System.out.println();
        }
        System.out.println("================================================");
    }

    private static double mean(List<Double> list) {
        if (list.isEmpty()) return 0;
        double sum = 0;
        for (double v : list) sum += v;
        return sum / list.size();
    }
}
