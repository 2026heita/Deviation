package deviation.test;

import deviation.config.DistributionConfig;
import deviation.config.FinalNormalizationConfig;
import deviation.engine.DistributionLock;
import deviation.engine.FinalNormalizationLayer;
import deviation.model.*;
import deviation.util.ExamScoreRules;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * 分布锁定和归一化回归测试
 */
public class DistributionNormalizationRegressionTest {

    private static final Random testRandom = new Random();

    public static void main(String[] args) {
        System.out.println("=== DistributionNormalization 回归测试 ===\n");
        
        int passed = 0;
        int failed = 0;
        
        // Test 1: expectedTotal 保持
        passed += runTest("Test 1: expectedTotal 保持不变", () -> testExpectedTotalPreserved());
        
        // Test 2: 科目不越界
        passed += runTest("Test 2: 所有科目分数在合法范围内", () -> testSubjectScoresInBounds());
        
        // Test 3: 满分动态计算
        passed += runTest("Test 3: 满分总分动态计算正确", () -> testMaxTotalCalculation());
        
        // Test 4: DistributionLock 不发生维度灾难
        passed += runTest("Test 4: DistributionLock 未发生维度灾难", () -> testDistributionLockNoDimensionDisaster());
        
        // Test 5: 高分异常值压力测试（真实 population）
        passed += runTest("Test 5: 高分异常值被 DistributionLock 压低", () -> testHighOutlierPressure());
        
        // Test 5B: 低分异常值压力测试（真实 population）
        passed += runTest("Test 5B: 低分异常值被 DistributionLock 拉高", () -> testLowOutlierPressure());
        
        // Test 6: FinalNormalization 总分守恒
        passed += runTest("Test 6: FinalNormalization 严格保持总分", () -> testFinalNormalizationTotalConservation());
        
        // Test 7: FinalNormalization 单科不越界
        passed += runTest("Test 7: FinalNormalization 后所有科目在合法范围内", () -> testFinalNormalizationSubjectBounds());
        
        // Test 8: 150/100 满分尺度公平
        passed += runTest("Test 8: 150/100 满分尺度公平性验证通过", () -> testScoreRatioFairness());
        
        // Test 9: Balancer 加分 precision
        passed += runTest("Test 9: SubjectScoreBalancer 加分精度验证通过", () -> testBalancerIncreasePrecision());
        
        // Test 10: Balancer 降分 precision
        passed += runTest("Test 10: SubjectScoreBalancer 降分精度验证通过", () -> testBalancerDecreasePrecision());
        
        // Test 11: Balancer 不修改输入 Map
        passed += runTest("Test 11: SubjectScoreBalancer 不修改输入 Map", () -> testBalancerImmutableInput());
        
        // Test 12: Distribution→FinalNormalization pipeline 不变量
        passed += runTest("Test 12: Pipeline 不变量（expectedTotal/examWeek/difficulty/total/bounds）", () -> testPipelineInvariants());
        
        int total = passed + failed;
        failed = total - passed;
        
        System.out.println("\n=== 测试结果 ===");
        System.out.println("通过: " + passed);
        System.out.println("失败: " + failed);
        System.out.println("总计: " + total);
        
        if (failed > 0) {
            System.exit(1);
        }
    }
    
    /**
     * 统一测试运行器：捕获 AssertionError 和 Exception（不吞掉 JVM Error）
     */
    private static int runTest(String label, TestRunnable test) {
        try {
            test.run();
            System.out.println("✓ " + label);
            return 1;
        } catch (AssertionError | Exception e) {
            System.out.println("✗ " + label + " FAIL: " + e.getMessage());
            e.printStackTrace();
            return 0;
        }
    }
    
    @FunctionalInterface
    private interface TestRunnable {
        void run() throws AssertionError, Exception;
    }
    
    /**
     * Test 1: expectedTotal 保持
     */
    private static void testExpectedTotalPreserved() {
        Map<Student, ExamResult> results = new HashMap<>();
        Student student = createTestStudent("学生A", StudentTier.MID);
        
        Map<Subject, Double> scores = new HashMap<>();
        for (Subject sb : Subject.coreSubjects()) {
            scores.put(sb, 80.0);
        }
        
        double expectedTotal = 700.0;
        ExamResult result = new ExamResult(1, scores, expectedTotal, "C");
        results.put(student, result);
        
        // 执行 DistributionLock
        Map<Student, ExamResult> locked = DistributionLock.apply(results, ExamType.MONTHLY);
        
        // 验证 expectedTotal 不变
        double actualExpectedTotal = locked.get(student).getExpectedTotal();
        if (Math.abs(actualExpectedTotal - expectedTotal) > 0.01) {
            throw new AssertionError("expectedTotal 被修改: 期望=" + expectedTotal + 
                ", 实际=" + actualExpectedTotal);
        }
    }
    
    /**
     * Test 2: 科目不越界
     */
    private static void testSubjectScoresInBounds() {
        Map<Student, ExamResult> results = new HashMap<>();
        Student student = createTestStudent("学生A", StudentTier.MID);
        
        Map<Subject, Double> scores = new HashMap<>();
        for (Subject sb : Subject.coreSubjects()) {
            scores.put(sb, 80.0);
        }
        
        ExamResult result = new ExamResult(1, scores, 700.0, "C");
        results.put(student, result);
        
        // 执行 DistributionLock
        Map<Student, ExamResult> locked = DistributionLock.apply(results, ExamType.MONTHLY);
        
        // 验证所有科目在合法范围内
        for (Subject sb : Subject.coreSubjects()) {
            double score = locked.get(student).getSubjectScores().get(sb);
            double maxScore = sb.getMaxScore();
            if (score < 0 || score > maxScore) {
                throw new AssertionError("科目 " + sb + " 越界: " + score + 
                    " (范围: 0-" + maxScore + ")");
            }
        }
    }
    
    /**
     * Test 3: 满分动态计算
     */
    private static void testMaxTotalCalculation() {
        double computedMaxTotal = ExamScoreRules.getMaxTotal();
        
        // 验证公式：3*150 + 6*100 = 1050
        double expectedMaxTotal = 3 * 150.0 + 6 * 100.0;
        
        if (Math.abs(computedMaxTotal - expectedMaxTotal) > 0.01) {
            throw new AssertionError("满分总分计算错误: 期望=" + expectedMaxTotal + 
                ", 实际=" + computedMaxTotal);
        }
        
        // 验证当前值是 1050
        if (Math.abs(computedMaxTotal - 1050.0) > 0.01) {
            throw new AssertionError("满分总分应该是 1050, 实际=" + computedMaxTotal);
        }
    }
    
    /**
     * Test 4: DistributionLock 不发生维度灾难
     */
    private static void testDistributionLockNoDimensionDisaster() {
        Map<Student, ExamResult> results = new HashMap<>();
        Student student = createTestStudent("学生A", StudentTier.MID);
        
        // 构造中等成绩（60%-70%）
        Map<Subject, Double> scores = new HashMap<>();
        for (Subject sb : Subject.coreSubjects()) {
            double maxScore = sb.getMaxScore();
            scores.put(sb, maxScore * 0.65);
        }
        
        double originalTotal = scores.values().stream().mapToDouble(Double::doubleValue).sum();
        ExamResult result = new ExamResult(1, scores, originalTotal, "C");
        results.put(student, result);
        
        // 执行 DistributionLock
        Map<Student, ExamResult> locked = DistributionLock.apply(results, ExamType.MONTHLY);
        
        // 验证单科变化不超过合理上限
        double maxTotalCorrection = ExamScoreRules.getMaxTotal() * DistributionConfig.MAX_TOTAL_CORRECTION_RATIO;
        for (Subject sb : Subject.coreSubjects()) {
            double originalScore = scores.get(sb);
            double lockedScore = locked.get(student).getSubjectScores().get(sb);
            double change = Math.abs(lockedScore - originalScore);
            
            if (change > maxTotalCorrection) {
                throw new AssertionError("科目 " + sb + " 变化过大: " + change + 
                    " (上限=" + maxTotalCorrection + ")");
            }
        }
        
        // 验证总分变化不超过合理上限
        double lockedTotal = locked.get(student).getTotalScore();
        double totalChange = Math.abs(lockedTotal - originalTotal);
        if (totalChange > maxTotalCorrection) {
            throw new AssertionError("总分变化过大: " + totalChange + 
                " (上限=" + maxTotalCorrection + ")");
        }
    }
    
    /**
     * Test 5: 高分异常值压力测试
     * 
     * 构造 15 个正常 MID 学生（600~700 总分）+ 1 个高分 outlier（950+ 总分）。
     * 验证 DistributionLock 将 outlier 的总分压低。
     * 
     * 设计原则：outlier 与 population 的 gap 足够大，
     * CROSS_TIER_PENALTY 产生的向下压力 > 最大正向 drift。
     */
    private static void testHighOutlierPressure() {
        Map<Student, ExamResult> results = new HashMap<>();
        
        // 15 个正常 MID 学生，总分集中在 600~700
        for (int i = 0; i < 15; i++) {
            Student student = createTestStudent("正常学生" + i, StudentTier.MID);
            double targetTotal = 600 + testRandom.nextInt(101); // 600~700
            Map<Subject, Double> scores = buildScoresForTotal(targetTotal);
            results.put(student, new ExamResult(1, scores, targetTotal, "C"));
        }
        
        // 高分 outlier：MID tier，总分 950+
        Student outlier = createTestStudent("高分异常", StudentTier.MID);
        Map<Subject, Double> outlierScores = buildScoresForTotal(960.0);
        double outlierOriginalTotal = outlierScores.values().stream()
            .mapToDouble(Double::doubleValue).sum();
        results.put(outlier, new ExamResult(1, outlierScores, outlierOriginalTotal, "C"));
        
        // 执行 DistributionLock
        Map<Student, ExamResult> locked = DistributionLock.apply(results, ExamType.MONTHLY);
        double outlierLockedTotal = locked.get(outlier).getTotalScore();
        
        System.out.println("  [Test 5] 高分 outlier: original=" + String.format("%.1f", outlierOriginalTotal) +
            ", locked=" + String.format("%.1f", outlierLockedTotal));
        
        // 验证异常高总分被压低
        if (outlierLockedTotal >= outlierOriginalTotal) {
            throw new AssertionError("高分异常值未被压低: 原始=" + String.format("%.1f", outlierOriginalTotal) + 
                ", 锁定后=" + String.format("%.1f", outlierLockedTotal));
        }
    }
    
    /**
     * Test 5B: 低分异常值压力测试
     * 
     * 构造 15 个正常 MID 学生（600~700 总分）+ 1 个低分 outlier（200 总分）。
     * 验证 DistributionLock 将 outlier 的总分拉高。
     * 
     * 设计原则：outlier 与 population 的 gap 足够大，
     * CROSS_TIER_PENALTY 产生的向上压力 > 最大负向 drift。
     */
    private static void testLowOutlierPressure() {
        Map<Student, ExamResult> results = new HashMap<>();
        
        // 15 个正常 MID 学生，总分集中在 600~700
        for (int i = 0; i < 15; i++) {
            Student student = createTestStudent("正常学生" + i, StudentTier.MID);
            double targetTotal = 600 + testRandom.nextInt(101); // 600~700
            Map<Subject, Double> scores = buildScoresForTotal(targetTotal);
            results.put(student, new ExamResult(1, scores, targetTotal, "C"));
        }
        
        // 低分 outlier：MID tier，总分 200
        Student outlier = createTestStudent("低分异常", StudentTier.MID);
        Map<Subject, Double> outlierScores = buildScoresForTotal(200.0);
        double outlierOriginalTotal = outlierScores.values().stream()
            .mapToDouble(Double::doubleValue).sum();
        results.put(outlier, new ExamResult(1, outlierScores, outlierOriginalTotal, "C"));
        
        // 执行 DistributionLock
        Map<Student, ExamResult> locked = DistributionLock.apply(results, ExamType.MONTHLY);
        double outlierLockedTotal = locked.get(outlier).getTotalScore();
        
        System.out.println("  [Test 5B] 低分 outlier: original=" + String.format("%.1f", outlierOriginalTotal) +
            ", locked=" + String.format("%.1f", outlierLockedTotal));
        
        // 验证异常低总分被拉高
        if (outlierLockedTotal <= outlierOriginalTotal) {
            throw new AssertionError("低分异常值未被拉高: 原始=" + String.format("%.1f", outlierOriginalTotal) + 
                ", 锁定后=" + String.format("%.1f", outlierLockedTotal));
        }
    }
    
    /**
     * Test 6: FinalNormalization 总分守恒
     */
    private static void testFinalNormalizationTotalConservation() {
        Map<Student, ExamResult> results = new HashMap<>();
        Student student = createTestStudent("学生A", StudentTier.SPECIAL);
        
        // 构造明显偏科
        Map<Subject, Double> scores = new HashMap<>();
        scores.put(Subject.MATH, 140.0); // 数学很高
        scores.put(Subject.HISTORY, 40.0); // 历史很低
        scores.put(Subject.CHINESE, 100.0);
        scores.put(Subject.ENGLISH, 100.0);
        scores.put(Subject.PHYSICS, 80.0);
        scores.put(Subject.CHEMISTRY, 80.0);
        scores.put(Subject.BIOLOGY, 80.0);
        scores.put(Subject.GEOGRAPHY, 80.0);
        scores.put(Subject.POLITICS, 80.0);
        
        double originalTotal = scores.values().stream().mapToDouble(Double::doubleValue).sum();
        ExamResult result = new ExamResult(1, scores, originalTotal, "C");
        results.put(student, result);
        
        // 执行 FinalNormalization
        Map<Student, ExamResult> normalized = FinalNormalizationLayer.apply(results);
        double normalizedTotal = normalized.get(student).getTotalScore();
        
        // 验证总分守恒（使用配置常量，不重复硬编码）
        if (Math.abs(normalizedTotal - originalTotal) > FinalNormalizationConfig.TOTAL_CONSERVATION_EPSILON) {
            throw new AssertionError("总分不守恒: 原始=" + originalTotal + 
                ", 归一化后=" + normalizedTotal + 
                ", 差异=" + Math.abs(normalizedTotal - originalTotal));
        }
    }
    
    /**
     * Test 7: FinalNormalization 单科不越界
     */
    private static void testFinalNormalizationSubjectBounds() {
        Map<Student, ExamResult> results = new HashMap<>();
        Student student = createTestStudent("学生A", StudentTier.SPECIAL);
        
        Map<Subject, Double> scores = new HashMap<>();
        scores.put(Subject.MATH, 140.0);
        scores.put(Subject.HISTORY, 40.0);
        for (Subject sb : Subject.coreSubjects()) {
            if (!scores.containsKey(sb)) {
                scores.put(sb, 80.0);
            }
        }
        
        double originalTotal = scores.values().stream().mapToDouble(Double::doubleValue).sum();
        ExamResult result = new ExamResult(1, scores, originalTotal, "C");
        results.put(student, result);
        
        // 执行 FinalNormalization
        Map<Student, ExamResult> normalized = FinalNormalizationLayer.apply(results);
        
        // 验证所有科目在合法范围内
        for (Subject sb : Subject.coreSubjects()) {
            double score = normalized.get(student).getSubjectScores().get(sb);
            double maxScore = sb.getMaxScore();
            if (score < 0 || score > maxScore) {
                throw new AssertionError("科目 " + sb + " 越界: " + score + 
                    " (范围: 0-" + maxScore + ")");
            }
        }
    }
    
    /**
     * Test 8: 150/100 满分尺度公平
     */
    private static void testScoreRatioFairness() {
        Map<Student, ExamResult> results = new HashMap<>();
        Student student = createTestStudent("学生A", StudentTier.MID);
        
        // 构造相同得分率：数学 120/150 = 80%，历史 80/100 = 80%
        Map<Subject, Double> scores = new HashMap<>();
        scores.put(Subject.MATH, 120.0); // 80%
        scores.put(Subject.HISTORY, 80.0); // 80%
        for (Subject sb : Subject.coreSubjects()) {
            if (!scores.containsKey(sb)) {
                scores.put(sb, sb.getMaxScore() * 0.8);
            }
        }
        
        double originalTotal = scores.values().stream().mapToDouble(Double::doubleValue).sum();
        ExamResult result = new ExamResult(1, scores, originalTotal, "C");
        results.put(student, result);
        
        // 执行 FinalNormalization
        Map<Student, ExamResult> normalized = FinalNormalizationLayer.apply(results);
        
        // 验证数学和历史的得分率差异不会仅因为原始分数不同而被识别为一高一低
        double mathRatio = normalized.get(student).getSubjectScores().get(Subject.MATH) / Subject.MATH.getMaxScore();
        double historyRatio = normalized.get(student).getSubjectScores().get(Subject.HISTORY) / Subject.HISTORY.getMaxScore();
        
        // 由于初始得分率相同，归一化后差异应该很小
        double ratioDiff = Math.abs(mathRatio - historyRatio);
        if (ratioDiff > 0.05) {
            throw new AssertionError("相同得分率的科目被不公平对待: 数学=" + mathRatio + 
                ", 历史=" + historyRatio + ", 差异=" + ratioDiff);
        }
    }
    
    /**
     * Test 9: Balancer 加分 precision
     */
    private static void testBalancerIncreasePrecision() {
        Map<Subject, Double> scores = new HashMap<>();
        for (Subject sb : Subject.coreSubjects()) {
            scores.put(sb, sb.getMaxScore() * 0.9); // 90% 得分率
        }
        
        double originalTotal = scores.values().stream().mapToDouble(Double::doubleValue).sum();
        double targetTotal = originalTotal + 50.0; // 增加 50 分
        
        Map<Subject, Double> rebalanced = deviation.util.SubjectScoreBalancer.rebalanceToTotal(scores, targetTotal);
        double rebalancedTotal = rebalanced.values().stream().mapToDouble(Double::doubleValue).sum();
        
        // 验证总分接近目标
        if (Math.abs(rebalancedTotal - targetTotal) > FinalNormalizationConfig.TOTAL_CONSERVATION_EPSILON) {
            throw new AssertionError("加分后总分不精确: 目标=" + targetTotal + 
                ", 实际=" + rebalancedTotal + ", 差异=" + Math.abs(rebalancedTotal - targetTotal));
        }
        
        // 验证所有科目仍在合法范围内
        for (Subject sb : Subject.coreSubjects()) {
            double score = rebalanced.get(sb);
            if (score < 0 || score > sb.getMaxScore()) {
                throw new AssertionError("加分后科目越界: " + sb + "=" + score);
            }
        }
    }
    
    /**
     * Test 10: Balancer 降分 precision
     */
    private static void testBalancerDecreasePrecision() {
        Map<Subject, Double> scores = new HashMap<>();
        for (Subject sb : Subject.coreSubjects()) {
            scores.put(sb, sb.getMaxScore() * 0.9);
        }
        
        double originalTotal = scores.values().stream().mapToDouble(Double::doubleValue).sum();
        double targetTotal = originalTotal - 50.0; // 减少 50 分
        
        Map<Subject, Double> rebalanced = deviation.util.SubjectScoreBalancer.rebalanceToTotal(scores, targetTotal);
        double rebalancedTotal = rebalanced.values().stream().mapToDouble(Double::doubleValue).sum();
        
        // 验证总分接近目标
        if (Math.abs(rebalancedTotal - targetTotal) > FinalNormalizationConfig.TOTAL_CONSERVATION_EPSILON) {
            throw new AssertionError("降分后总分不精确: 目标=" + targetTotal + 
                ", 实际=" + rebalancedTotal + ", 差异=" + Math.abs(rebalancedTotal - targetTotal));
        }
        
        // 验证所有科目仍在合法范围内
        for (Subject sb : Subject.coreSubjects()) {
            double score = rebalanced.get(sb);
            if (score < 0 || score > sb.getMaxScore()) {
                throw new AssertionError("降分后科目越界: " + sb + "=" + score);
            }
        }
    }
    
    /**
     * Test 11: Balancer 不修改输入 Map
     */
    private static void testBalancerImmutableInput() {
        Map<Subject, Double> scores = new HashMap<>();
        for (Subject sb : Subject.coreSubjects()) {
            scores.put(sb, 80.0);
        }
        
        // 保存原始副本
        Map<Subject, Double> originalCopy = new HashMap<>(scores);
        
        double targetTotal = 800.0;
        deviation.util.SubjectScoreBalancer.rebalanceToTotal(scores, targetTotal);
        
        // 验证输入 Map 未被修改
        for (Subject sb : Subject.coreSubjects()) {
            double original = originalCopy.get(sb);
            double current = scores.get(sb);
            if (Math.abs(original - current) > 0.01) {
                throw new AssertionError("输入 Map 被修改: " + sb + " 原始=" + original + 
                    ", 当前=" + current);
            }
        }
    }
    
    /**
     * Test 12: Distribution→FinalNormalization pipeline 不变量
     * 
     * 构造一批学生 + ExamResult，经过 DistributionLock 和 FinalNormalization 后，
     * 对每一个学生断言：
     *   - expectedTotal 不变
     *   - examWeek 不变
     *   - difficultyLabel 不变
     *   - FinalNormalization 严格保持 DistributionLock 后的 total
     *   - 所有科目 0 <= score <= maxScore
     */
    private static void testPipelineInvariants() {
        Map<Student, ExamResult> results = new HashMap<>();
        
        // 构造 10 个学生，包含不同 tier 和不同分数段
        Student[] students = new Student[10];
        double[] inputTotals = new double[10];
        int[] inputWeeks = new int[10];
        String[] inputLabels = new String[10];
        
        StudentTier[] tiers = {StudentTier.TOP, StudentTier.MID_HIGH, StudentTier.MID, StudentTier.MID, StudentTier.MID,
                               StudentTier.MID, StudentTier.MID, StudentTier.LOW, StudentTier.SPECIAL, StudentTier.MID};
        double[] totals = {850, 750, 650, 680, 620, 700, 660, 400, 550, 690};
        int[] weeks = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10};
        String[] labels = {"A", "B", "C", "C", "D", "C", "B", "D", "C", "C"};
        
        for (int i = 0; i < 10; i++) {
            students[i] = createTestStudent("Pipeline学生" + i, tiers[i]);
            inputTotals[i] = totals[i];
            inputWeeks[i] = weeks[i];
            inputLabels[i] = labels[i];
            
            Map<Subject, Double> scores = buildScoresForTotal(totals[i]);
            ExamResult result = new ExamResult(weeks[i], scores, totals[i], labels[i]);
            results.put(students[i], result);
        }
        
        // Phase 1: DistributionLock
        Map<Student, ExamResult> locked = DistributionLock.apply(results, ExamType.MONTHLY);
        
        // Phase 2: FinalNormalization
        Map<Student, ExamResult> normalized = FinalNormalizationLayer.apply(locked);
        
        // 对每一个学生断言不变量
        for (int i = 0; i < 10; i++) {
            Student s = students[i];
            ExamResult inputResult = results.get(s);
            ExamResult lockedResult = locked.get(s);
            ExamResult normalizedResult = normalized.get(s);
            
            // expectedTotal 不变
            if (Math.abs(lockedResult.getExpectedTotal() - inputResult.getExpectedTotal()) > 0.01) {
                throw new AssertionError("Pipeline: " + s.getName() + " locked expectedTotal 变化: " +
                    inputResult.getExpectedTotal() + " -> " + lockedResult.getExpectedTotal());
            }
            if (Math.abs(normalizedResult.getExpectedTotal() - inputResult.getExpectedTotal()) > 0.01) {
                throw new AssertionError("Pipeline: " + s.getName() + " normalized expectedTotal 变化: " +
                    inputResult.getExpectedTotal() + " -> " + normalizedResult.getExpectedTotal());
            }
            
            // examWeek 不变
            if (lockedResult.getExamWeek() != inputResult.getExamWeek()) {
                throw new AssertionError("Pipeline: " + s.getName() + " locked examWeek 变化: " +
                    inputResult.getExamWeek() + " -> " + lockedResult.getExamWeek());
            }
            if (normalizedResult.getExamWeek() != inputResult.getExamWeek()) {
                throw new AssertionError("Pipeline: " + s.getName() + " normalized examWeek 变化: " +
                    inputResult.getExamWeek() + " -> " + normalizedResult.getExamWeek());
            }
            
            // difficultyLabel 不变
            if (!lockedResult.getDifficultyLabel().equals(inputResult.getDifficultyLabel())) {
                throw new AssertionError("Pipeline: " + s.getName() + " locked difficultyLabel 变化: " +
                    inputResult.getDifficultyLabel() + " -> " + lockedResult.getDifficultyLabel());
            }
            if (!normalizedResult.getDifficultyLabel().equals(inputResult.getDifficultyLabel())) {
                throw new AssertionError("Pipeline: " + s.getName() + " normalized difficultyLabel 变化: " +
                    inputResult.getDifficultyLabel() + " -> " + normalizedResult.getDifficultyLabel());
            }
            
            // FinalNormalization 严格保持 DistributionLock 后的 total
            double lockedTotal = lockedResult.getTotalScore();
            double normalizedTotal = normalizedResult.getTotalScore();
            double conservationError = Math.abs(normalizedTotal - lockedTotal);
            if (conservationError > FinalNormalizationConfig.TOTAL_CONSERVATION_EPSILON) {
                throw new AssertionError("Pipeline: " + s.getName() + " FinalNormalization 总分不守恒: " +
                    "locked=" + String.format("%.2f", lockedTotal) +
                    ", normalized=" + String.format("%.2f", normalizedTotal) +
                    ", error=" + conservationError);
            }
            
            // 所有科目 0 <= score <= maxScore（locked 和 normalized 都要检查）
            for (Subject sb : Subject.coreSubjects()) {
                double lockedScore = lockedResult.getSubjectScores().get(sb);
                if (lockedScore < 0 || lockedScore > sb.getMaxScore()) {
                    throw new AssertionError("Pipeline: " + s.getName() + " locked 科目 " + sb + " 越界: " + lockedScore);
                }
                double normalizedScore = normalizedResult.getSubjectScores().get(sb);
                if (normalizedScore < 0 || normalizedScore > sb.getMaxScore()) {
                    throw new AssertionError("Pipeline: " + s.getName() + " normalized 科目 " + sb + " 越界: " + normalizedScore);
                }
            }
        }
    }
    
    /**
     * 创建测试学生
     */
    private static Student createTestStudent(String name, StudentTier tier) {
        Student student = new Student(name, true);
        student.setTier(tier);
        
        // 设置 ExamProfile
        EnumMap<Subject, Double> ability = new EnumMap<>(Subject.class);
        EnumMap<Subject, Double> bias = new EnumMap<>(Subject.class);
        for (Subject s : Subject.coreSubjects()) {
            ability.put(s, 60.0);
            bias.put(s, 0.0);
        }
        student.setExamProfile(new ExamProfile(ability, 0.7, bias));
        
        return student;
    }
    
    /**
     * 构造一组科目分数，使总分接近目标值。
     * 按科目满分比例分配，确保所有科目在合法范围内。
     */
    private static Map<Subject, Double> buildScoresForTotal(double targetTotal) {
        double maxTotal = ExamScoreRules.getMaxTotal();
        double ratio = targetTotal / maxTotal;
        
        Map<Subject, Double> scores = new HashMap<>();
        for (Subject sb : Subject.coreSubjects()) {
            scores.put(sb, sb.getMaxScore() * ratio);
        }
        return scores;
    }
}
