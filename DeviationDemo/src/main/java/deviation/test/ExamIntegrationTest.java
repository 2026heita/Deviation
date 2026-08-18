package deviation.test;

import deviation.engine.AcademicAbilityResolver;
import deviation.engine.ExamConstraintSystem;
import deviation.engine.ExamGenerator;
import deviation.engine.ExamTopology;
import deviation.model.*;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * Exam 三层集成测试
 * 验证 ExamGenerator / ExamConstraintSystem / ExamTopology 使用动态 effectiveAbility
 */
public class ExamIntegrationTest {

    public static void main(String[] args) {
        System.out.println("=== Exam 三层集成测试 ===\n");
        
        int passed = 0;
        int failed = 0;
        
        // Test 10: ExamGenerator 使用动态 ability
        try {
            testExamGeneratorUsesDynamicAbility();
            System.out.println("✓ Test 10 PASS: ExamGenerator 使用动态 ability");
            passed++;
        } catch (Exception e) {
            System.out.println("✗ Test 10 FAIL: " + e.getMessage());
            e.printStackTrace();
            failed++;
        }
        
        // Test 11: ExamConstraintSystem 使用动态 ability
        try {
            testExamConstraintUsesDynamicAbility();
            System.out.println("✓ Test 11 PASS: ExamConstraintSystem 使用动态 ability");
            passed++;
        } catch (Exception e) {
            System.out.println("✗ Test 11 FAIL: " + e.getMessage());
            e.printStackTrace();
            failed++;
        }
        
        // Test 12: ExamTopology 使用动态 ability
        try {
            testExamTopologyUsesDynamicAbility();
            System.out.println("✓ Test 12 PASS: ExamTopology 使用动态 ability");
            passed++;
        } catch (Exception e) {
            System.out.println("✗ Test 12 FAIL: " + e.getMessage());
            e.printStackTrace();
            failed++;
        }
        
        System.out.println("\n=== 测试结果 ===");
        System.out.println("通过: " + passed);
        System.out.println("失败: " + failed);
        System.out.println("总计: " + (passed + failed));
        
        if (failed > 0) {
            System.exit(1);
        }
    }
    
    /**
     * Test 10: ExamGenerator 应该使用动态 effectiveAbility
     * 
     * 创建 A/B 两个学生：
     * - ExamProfile 完全相同
     * - AcademicBaseline 完全相同
     * - B 的数学 SubjectState 比 A 强
     * - 使用相同 seed 的 Random
     * 
     * 要求：B 的数学结果 > A
     */
    private static void testExamGeneratorUsesDynamicAbility() {
        // 创建学生 A
        Student studentA = createTestStudent("学生A");
        
        // 创建学生 B（与 A 完全相同）
        Student studentB = createTestStudent("学生B");
        
        // 确认初始 ability 相同
        double initialAbilityA = AcademicAbilityResolver.resolve(studentA, Subject.MATH, ExamType.MONTHLY);
        double initialAbilityB = AcademicAbilityResolver.resolve(studentB, Subject.MATH, ExamType.MONTHLY);
        
        if (Math.abs(initialAbilityA - initialAbilityB) > 0.01) {
            throw new AssertionError("初始 ability 应该相同: A=" + initialAbilityA + ", B=" + initialAbilityB);
        }
        
        // 大幅提升 B 的数学 SubjectState
        SubjectState mathStateB = studentB.getSubjectState(Subject.MATH);
        mathStateB.addMastery(25);
        mathStateB.addProficiency(20);
        mathStateB.addConfidence(15);
        mathStateB.addForgetting(-10);
        mathStateB.addTrend(10);
        
        // 确认 B 的 dynamic ability 现在高于 A
        double improvedAbilityA = AcademicAbilityResolver.resolve(studentA, Subject.MATH, ExamType.MONTHLY);
        double improvedAbilityB = AcademicAbilityResolver.resolve(studentB, Subject.MATH, ExamType.MONTHLY);
        
        if (improvedAbilityB <= improvedAbilityA) {
            throw new AssertionError("B 的动态 ability (" + improvedAbilityB + 
                ") 应该大于 A (" + improvedAbilityA + ")");
        }
        
        // 使用相同 seed 的 Random 生成考试结果
        long seed = 12345L;
        Random randomA = new Random(seed);
        Random randomB = new Random(seed);
        
        ExamResult resultA = ExamGenerator.generate(studentA, ExamType.MONTHLY, randomA, 1);
        ExamResult resultB = ExamGenerator.generate(studentB, ExamType.MONTHLY, randomB, 1);
        
        double mathScoreA = resultA.getSubjectScore(Subject.MATH);
        double mathScoreB = resultB.getSubjectScore(Subject.MATH);
        
        // 验证：B 的数学分数应该高于 A（因为 B 的动态 ability 更高）
        if (mathScoreB <= mathScoreA) {
            throw new AssertionError("ExamGenerator 未正确使用动态 ability: " +
                "B 数学分数 (" + mathScoreB + ") 应该大于 A (" + mathScoreA + "), " +
                "B ability=" + improvedAbilityB + ", A ability=" + improvedAbilityA);
        }
        
        System.out.println("  A 数学: ability=" + String.format("%.1f", improvedAbilityA) + 
            ", score=" + String.format("%.1f", mathScoreA));
        System.out.println("  B 数学: ability=" + String.format("%.1f", improvedAbilityB) + 
            ", score=" + String.format("%.1f", mathScoreB));
    }
    
    /**
     * Test 11: ExamConstraintSystem 应该使用动态 effectiveAbility
     * 
     * 构造相同固定 raw ExamResult：
     * - A/B ExamProfile 一样
     * - A 的数学 effectiveAbility 明确低于 50（进入 TimeLoss 分支）
     * - B 的数学 effectiveAbility 明确高于 50（不进入 TimeLoss 分支）
     * 
     * 要求：
     * 1. mathScoreA < rawMathScore（A 确实受到惩罚）
     * 2. mathScoreB > mathScoreA（B 受到的惩罚更少）
     */
    private static void testExamConstraintUsesDynamicAbility() {
        // 创建学生 A（低能力，会进入 TimeLoss 分支）
        Student studentA = createTestStudent("学生A");
        SubjectState mathStateA = studentA.getSubjectState(Subject.MATH);
        mathStateA.setMastery(20);
        mathStateA.setProficiency(15);
        mathStateA.setConfidence(30);
        mathStateA.setForgetting(40);
        mathStateA.setTrend(-5);
        
        // 创建学生 B（高能力，不会进入 TimeLoss 分支）
        Student studentB = createTestStudent("学生B");
        SubjectState mathStateB = studentB.getSubjectState(Subject.MATH);
        mathStateB.setMastery(85);
        mathStateB.setProficiency(80);
        mathStateB.setConfidence(75);
        mathStateB.setForgetting(5);
        mathStateB.setTrend(10);
        
        // 确认 A 的 ability 低于 50，B 的 ability 高于 50
        double abilityA = AcademicAbilityResolver.resolve(studentA, Subject.MATH, ExamType.MONTHLY);
        double abilityB = AcademicAbilityResolver.resolve(studentB, Subject.MATH, ExamType.MONTHLY);
        
        if (abilityA >= 50.0) {
            throw new AssertionError("A 的 ability (" + abilityA + ") 应该低于 50 以进入 TimeLoss 分支");
        }
        if (abilityB <= 50.0) {
            throw new AssertionError("B 的 ability (" + abilityB + ") 应该高于 50 以避免 TimeLoss 分支");
        }
        
        // 构造相同的 raw ExamResult（模拟 ExamGenerator 输出）
        double rawMathScore = 90.0;
        Map<Subject, Double> rawScores = new HashMap<>();
        for (Subject s : Subject.coreSubjects()) {
            rawScores.put(s, rawMathScore);
        }
        ExamResult rawResult = new ExamResult(1, rawScores, 630.0, "C");
        
        // 应用约束系统
        ExamResult constrainedA = ExamConstraintSystem.apply(rawResult, ExamType.MONTHLY, studentA);
        ExamResult constrainedB = ExamConstraintSystem.apply(rawResult, ExamType.MONTHLY, studentB);
        
        double mathScoreA = constrainedA.getSubjectScore(Subject.MATH);
        double mathScoreB = constrainedB.getSubjectScore(Subject.MATH);
        
        // 验证 1: A 的数学分数应该 < rawMathScore（A 确实受到惩罚）
        if (mathScoreA >= rawMathScore) {
            throw new AssertionError("A 的数学分数 (" + mathScoreA + 
                ") 应该小于 raw (" + rawMathScore + ")，说明 A 进入了惩罚分支");
        }
        
        // 验证 2: B 的数学分数应该 > A（B 受到的惩罚更少）
        if (mathScoreB <= mathScoreA) {
            throw new AssertionError("ExamConstraintSystem 未正确使用动态 ability: " +
                "B 数学分数 (" + mathScoreB + ") 应该大于 A (" + mathScoreA + "), " +
                "B ability=" + abilityB + ", A ability=" + abilityA);
        }
        
        System.out.println("  A 数学: ability=" + String.format("%.1f", abilityA) + 
            ", raw=" + String.format("%.1f", rawMathScore) + 
            ", constrained=" + String.format("%.1f", mathScoreA));
        System.out.println("  B 数学: ability=" + String.format("%.1f", abilityB) + 
            ", raw=" + String.format("%.1f", rawMathScore) + 
            ", constrained=" + String.format("%.1f", mathScoreB));
    }
    
    /**
     * Test 12: ExamTopology 应该使用动态 effectiveAbility
     * 
     * 相同固定输入：
     * - A/B 静态 profile 相同
     * - A 的数学 effectiveAbility 明确低于 65（进入 TimePressure 后期崩盘区间）
     * - B 的数学 effectiveAbility 明确高于 65（不进入崩盘区间）
     * 
     * 要求：
     * 1. A topology < input score（A 确实受到拓扑影响）
     * 2. B topology > A topology（B 表现更好）
     * 3. 差异必须明显（至少 2.0 分）
     */
    private static void testExamTopologyUsesDynamicAbility() {
        // 创建学生 A（低能力，会触发 TimePressure 后期崩盘）
        Student studentA = createTestStudent("学生A");
        SubjectState mathStateA = studentA.getSubjectState(Subject.MATH);
        mathStateA.setMastery(25);
        mathStateA.setProficiency(20);
        mathStateA.setConfidence(35);
        mathStateA.setForgetting(35);
        mathStateA.setTrend(-8);
        
        // 创建学生 B（高能力，不会触发崩盘）
        Student studentB = createTestStudent("学生B");
        SubjectState mathStateB = studentB.getSubjectState(Subject.MATH);
        mathStateB.setMastery(90);
        mathStateB.setProficiency(85);
        mathStateB.setConfidence(80);
        mathStateB.setForgetting(3);
        mathStateB.setTrend(12);
        
        // 确认 A 的 ability 低于 65，B 的 ability 高于 65
        double abilityA = AcademicAbilityResolver.resolve(studentA, Subject.MATH, ExamType.MONTHLY);
        double abilityB = AcademicAbilityResolver.resolve(studentB, Subject.MATH, ExamType.MONTHLY);
        
        if (abilityA >= 65.0) {
            throw new AssertionError("A 的 ability (" + abilityA + ") 应该低于 65 以进入 TimePressure 崩盘区间");
        }
        if (abilityB <= 65.0) {
            throw new AssertionError("B 的 ability (" + abilityB + ") 应该高于 65 以避免 TimePressure 崩盘区间");
        }
        
        // 构造相同的 constrained ExamResult（模拟 ExamConstraintSystem 输出）
        double inputScore = 85.0;
        Map<Subject, Double> constrainedScores = new HashMap<>();
        for (Subject s : Subject.coreSubjects()) {
            constrainedScores.put(s, inputScore);
        }
        ExamResult constrainedResult = new ExamResult(1, constrainedScores, 595.0, "C");
        
        // 应用拓扑层
        ExamResult topologyA = ExamTopology.apply(constrainedResult, ExamType.MONTHLY, studentA);
        ExamResult topologyB = ExamTopology.apply(constrainedResult, ExamType.MONTHLY, studentB);
        
        double mathScoreA = topologyA.getSubjectScore(Subject.MATH);
        double mathScoreB = topologyB.getSubjectScore(Subject.MATH);
        
        // 验证 1: A 的数学分数应该 < inputScore（A 确实受到拓扑影响）
        if (mathScoreA >= inputScore) {
            throw new AssertionError("A 的数学分数 (" + mathScoreA + 
                ") 应该小于 input (" + inputScore + ")，说明 A 进入了拓扑影响分支");
        }
        
        // 验证 2: B 的数学分数应该 > A（B 表现更好）
        if (mathScoreB <= mathScoreA) {
            throw new AssertionError("ExamTopology 未正确使用动态 ability: " +
                "B 数学分数 (" + mathScoreB + ") 应该大于 A (" + mathScoreA + "), " +
                "B ability=" + abilityB + ", A ability=" + abilityA);
        }
        
        // 验证 3: 差异必须明显（至少 2.0 分）
        double scoreDiff = mathScoreB - mathScoreA;
        if (scoreDiff < 2.0) {
            throw new AssertionError("A/B 数学分数差异太小 (" + scoreDiff + 
                ")，可能未真正触发拓扑差异机制");
        }
        
        System.out.println("  A 数学: ability=" + String.format("%.1f", abilityA) + 
            ", input=" + String.format("%.1f", inputScore) + 
            ", topology=" + String.format("%.1f", mathScoreA));
        System.out.println("  B 数学: ability=" + String.format("%.1f", abilityB) + 
            ", input=" + String.format("%.1f", inputScore) + 
            ", topology=" + String.format("%.1f", mathScoreB));
        System.out.println("  差异: " + String.format("%.1f", scoreDiff));
    }
    
    /**
     * 创建测试学生
     */
    private static Student createTestStudent(String name) {
        Student student = new Student(name, true);
        
        // 设置 ExamProfile
        EnumMap<Subject, Double> ability = new EnumMap<>(Subject.class);
        EnumMap<Subject, Double> bias = new EnumMap<>(Subject.class);
        for (Subject s : Subject.coreSubjects()) {
            ability.put(s, 55.0); // 中等能力
            bias.put(s, 0.0);
        }
        student.setExamProfile(new ExamProfile(ability, 0.7, bias));
        
        // 捕获 baseline
        student.captureAcademicBaseline();
        
        return student;
    }
}
