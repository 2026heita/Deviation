package deviation.test;

import deviation.config.AcademicProgressConfig;
import deviation.data.DemoDataFactory;
import deviation.engine.AcademicAbilityResolver;
import deviation.engine.GrowthEngine;
import deviation.model.*;

import java.util.EnumMap;
import java.util.Map;

/**
 * 学业能力回归测试
 * 验证 AcademicAbilityResolver 和 effectiveAbility 计算
 */
public class AcademicAbilityRegressionTest {

    public static void main(String[] args) {
        System.out.println("=== AcademicAbility 回归测试 ===\n");
        
        int passed = 0;
        int failed = 0;
        
        // Test 1: 初始 effectiveAbility 等于 profile ability
        try {
            testInitialEffectiveAbility();
            System.out.println("✓ Test 1 PASS: 初始 effectiveAbility 等于 profile ability");
            passed++;
        } catch (Exception e) {
            System.out.println("✗ Test 1 FAIL: " + e.getMessage());
            e.printStackTrace();
            failed++;
        }
        
        // Test 2: BASELINE 考试使用 baseAbility
        try {
            testBaselineExamType();
            System.out.println("✓ Test 2 PASS: BASELINE 考试使用 baseAbility");
            passed++;
        } catch (Exception e) {
            System.out.println("✗ Test 2 FAIL: " + e.getMessage());
            e.printStackTrace();
            failed++;
        }
        
        // Test 3: 学习提升动态 ability
        try {
            testLearningImprovesAbility();
            System.out.println("✓ Test 3 PASS: 学习提升动态 ability");
            passed++;
        } catch (Exception e) {
            System.out.println("✗ Test 3 FAIL: " + e.getMessage());
            e.printStackTrace();
            failed++;
        }
        
        // Test 4: 遗忘降低 ability
        try {
            testForgettingReducesAbility();
            System.out.println("✓ Test 4 PASS: 遗忘降低 ability");
            passed++;
        } catch (Exception e) {
            System.out.println("✗ Test 4 FAIL: " + e.getMessage());
            e.printStackTrace();
            failed++;
        }
        
        // Test 5: effectiveAbility 在 [MIN, MAX] 范围内
        try {
            testEffectiveAbilityClamp();
            System.out.println("✓ Test 5 PASS: effectiveAbility 在 [MIN, MAX] 范围内");
            passed++;
        } catch (Exception e) {
            System.out.println("✗ Test 5 FAIL: " + e.getMessage());
            e.printStackTrace();
            failed++;
        }
        
        // Test 6: baseline 缺失时不偷捕获
        try {
            testMissingBaselineNoCapture();
            System.out.println("✓ Test 6 PASS: baseline 缺失时不偷捕获");
            passed++;
        } catch (Exception e) {
            System.out.println("✗ Test 6 FAIL: " + e.getMessage());
            e.printStackTrace();
            failed++;
        }
        
        // Test 7: 真实 DemoDataFactory 玩家 baseline 完整
        try {
            testRealPlayerBaselineComplete();
            System.out.println("✓ Test 7 PASS: 真实玩家 baseline 完整");
            passed++;
        } catch (Exception e) {
            System.out.println("✗ Test 7 FAIL: " + e.getMessage());
            e.printStackTrace();
            failed++;
        }
        
        // Test 8: baseline 不可被重复覆盖
        try {
            testBaselineCannotBeOverwritten();
            System.out.println("✓ Test 8 PASS: baseline 不可被重复覆盖");
            passed++;
        } catch (Exception e) {
            System.out.println("✗ Test 8 FAIL: " + e.getMessage());
            e.printStackTrace();
            failed++;
        }
        
        // Test 9: 真实玩家学习后 ability 会变化
        try {
            testRealPlayerAbilityChangesAfterLearning();
            System.out.println("✓ Test 9 PASS: 真实玩家学习后 ability 会变化");
            passed++;
        } catch (Exception e) {
            System.out.println("✗ Test 9 FAIL: " + e.getMessage());
            e.printStackTrace();
            failed++;
        }
        
        // Test 10: resolveAll 返回不可修改 Map
        try {
            testResolveAllReturnsUnmodifiableMap();
            System.out.println("✓ Test 10 PASS: resolveAll 返回不可修改 Map");
            passed++;
        } catch (Exception e) {
            System.out.println("✗ Test 10 FAIL: " + e.getMessage());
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
     * Test 1: 初始状态下 effectiveAbility 应该等于 profile ability
     */
    private static void testInitialEffectiveAbility() {
        Student student = createTestStudent();
        
        for (Subject subject : Subject.coreSubjects()) {
            double profileAbility = student.getExamProfile().getAbility(subject);
            double effectiveAbility = AcademicAbilityResolver.resolve(student, subject, ExamType.MONTHLY);
            
            // 允许浮点误差
            if (Math.abs(profileAbility - effectiveAbility) > 0.01) {
                throw new AssertionError(subject.getChineseName() + 
                    " 初始 effectiveAbility (" + effectiveAbility + 
                    ") 应该等于 profile ability (" + profileAbility + ")");
            }
        }
    }
    
    /**
     * Test 2: BASELINE 考试类型应该使用 baseAbility，不受 SubjectState 影响
     */
    private static void testBaselineExamType() {
        Student student = createTestStudent();
        
        // 记录初始 ability
        double initialMathAbility = student.getExamProfile().getAbility(Subject.MATH);
        
        // 大幅提升 SubjectState
        SubjectState mathState = student.getSubjectState(Subject.MATH);
        mathState.setMastery(90);
        mathState.setProficiency(85);
        mathState.setConfidence(80);
        mathState.setForgetting(5);
        mathState.setTrend(10);
        
        // BASELINE 考试应该返回 baseAbility
        double baselineAbility = AcademicAbilityResolver.resolve(student, Subject.MATH, ExamType.BASELINE);
        
        if (Math.abs(baselineAbility - initialMathAbility) > 0.01) {
            throw new AssertionError("BASELINE effectiveAbility (" + baselineAbility + 
                ") 应该等于 baseAbility (" + initialMathAbility + ")");
        }
        
        // 非 BASELINE 考试应该返回不同的值
        double monthlyAbility = AcademicAbilityResolver.resolve(student, Subject.MATH, ExamType.MONTHLY);
        if (Math.abs(monthlyAbility - initialMathAbility) < 0.01) {
            throw new AssertionError("MONTHLY effectiveAbility (" + monthlyAbility + 
                ") 应该不等于 baseAbility (" + initialMathAbility + ")");
        }
    }
    
    /**
     * Test 3: 学习提升应该增加 effectiveAbility
     */
    private static void testLearningImprovesAbility() {
        Student student = createTestStudent();
        
        double initialAbility = AcademicAbilityResolver.resolve(student, Subject.MATH, ExamType.MONTHLY);
        
        // 提升 SubjectState
        SubjectState mathState = student.getSubjectState(Subject.MATH);
        mathState.addMastery(15);
        mathState.addProficiency(10);
        mathState.addConfidence(5);
        
        double improvedAbility = AcademicAbilityResolver.resolve(student, Subject.MATH, ExamType.MONTHLY);
        
        if (improvedAbility <= initialAbility) {
            throw new AssertionError("学习提升后 effectiveAbility (" + improvedAbility + 
                ") 应该大于初始值 (" + initialAbility + ")");
        }
    }
    
    /**
     * Test 4: 遗忘应该降低 effectiveAbility
     */
    private static void testForgettingReducesAbility() {
        Student student = createTestStudent();
        
        double initialAbility = AcademicAbilityResolver.resolve(student, Subject.MATH, ExamType.MONTHLY);
        
        // 增加遗忘
        SubjectState mathState = student.getSubjectState(Subject.MATH);
        mathState.addForgetting(20);
        
        double forgottenAbility = AcademicAbilityResolver.resolve(student, Subject.MATH, ExamType.MONTHLY);
        
        if (forgottenAbility >= initialAbility) {
            throw new AssertionError("遗忘增加后 effectiveAbility (" + forgottenAbility + 
                ") 应该小于初始值 (" + initialAbility + ")");
        }
    }
    
    /**
     * Test 5: effectiveAbility 应该在配置范围内
     */
    private static void testEffectiveAbilityClamp() {
        Student student = createTestStudent();
        
        // 极端提升
        SubjectState mathState = student.getSubjectState(Subject.MATH);
        mathState.setMastery(100);
        mathState.setProficiency(100);
        mathState.setConfidence(100);
        mathState.setForgetting(0);
        mathState.setTrend(50);
        
        double highAbility = AcademicAbilityResolver.resolve(student, Subject.MATH, ExamType.MONTHLY);
        if (highAbility < AcademicProgressConfig.MIN_EFFECTIVE_ABILITY || 
            highAbility > AcademicProgressConfig.MAX_EFFECTIVE_ABILITY) {
            throw new AssertionError("极高 effectiveAbility (" + highAbility + 
                ") 超出范围 [" + AcademicProgressConfig.MIN_EFFECTIVE_ABILITY + 
                ", " + AcademicProgressConfig.MAX_EFFECTIVE_ABILITY + "]");
        }
        
        // 极端降低
        mathState.setMastery(0);
        mathState.setProficiency(0);
        mathState.setConfidence(0);
        mathState.setForgetting(100);
        mathState.setTrend(-50);
        
        double lowAbility = AcademicAbilityResolver.resolve(student, Subject.MATH, ExamType.MONTHLY);
        if (lowAbility < AcademicProgressConfig.MIN_EFFECTIVE_ABILITY || 
            lowAbility > AcademicProgressConfig.MAX_EFFECTIVE_ABILITY) {
            throw new AssertionError("极低 effectiveAbility (" + lowAbility + 
                ") 超出范围 [" + AcademicProgressConfig.MIN_EFFECTIVE_ABILITY + 
                ", " + AcademicProgressConfig.MAX_EFFECTIVE_ABILITY + "]");
        }
    }
    
    /**
     * Test 6: baseline 缺失时不应该偷偷捕获
     */
    private static void testMissingBaselineNoCapture() {
        // 创建没有 baseline 的学生
        Student student = new Student("测试学生", true);
        EnumMap<Subject, Double> ability = new EnumMap<>(Subject.class);
        EnumMap<Subject, Double> bias = new EnumMap<>(Subject.class);
        for (Subject s : Subject.coreSubjects()) {
            ability.put(s, 60.0);
            bias.put(s, 0.0);
        }
        student.setExamProfile(new ExamProfile(ability, 0.7, bias));
        
        // 确认没有 baseline
        if (student.hasAcademicBaseline(Subject.MATH)) {
            throw new AssertionError("测试学生不应该有 baseline");
        }
        
        // 调用 resolver
        double effectiveAbility = AcademicAbilityResolver.resolve(student, Subject.MATH, ExamType.MONTHLY);
        
        // 确认仍然没有 baseline（没有被偷偷捕获）
        if (student.hasAcademicBaseline(Subject.MATH)) {
            throw new AssertionError("resolver 不应该偷偷捕获 baseline");
        }
        
        // 应该返回 baseAbility（因为 baseline 缺失时 progressDelta = 0）
        double baseAbility = student.getExamProfile().getAbility(Subject.MATH);
        if (Math.abs(effectiveAbility - baseAbility) > 0.01) {
            throw new AssertionError("baseline 缺失时 effectiveAbility (" + effectiveAbility + 
                ") 应该等于 baseAbility (" + baseAbility + ")");
        }
    }
    
    /**
     * Test 7: 真实 DemoDataFactory 玩家 baseline 完整
     */
    private static void testRealPlayerBaselineComplete() {
        // 使用 DemoDataFactory 创建真实玩家
        GameState state = DemoDataFactory.createInitialGameState();
        Student player = state.getPlayer();
        
        if (player == null) {
            throw new AssertionError("DemoDataFactory 创建的玩家为 null");
        }
        
        // 检查玩家所有核心科目都有 baseline
        for (Subject subject : Subject.coreSubjects()) {
            if (!player.hasAcademicBaseline(subject)) {
                throw new AssertionError("真实玩家缺少 " + subject.getChineseName() + " 的 baseline");
            }
        }
        
        // 检查所有 NPC 也都有 baseline
        for (Student npc : state.getAllStudents()) {
            if (npc.isPlayer()) continue;
            
            for (Subject subject : Subject.coreSubjects()) {
                if (!npc.hasAcademicBaseline(subject)) {
                    throw new AssertionError("NPC " + npc.getName() + " 缺少 " + 
                        subject.getChineseName() + " 的 baseline");
                }
            }
        }
    }
    
    /**
     * Test 8: baseline 不可被重复覆盖
     */
    private static void testBaselineCannotBeOverwritten() {
        Student student = createTestStudent();
        
        // 记录初始 baseline
        AcademicBaseline oldBaseline = student.getAcademicBaseline(Subject.MATH);
        double oldMastery = oldBaseline.getMastery();
        double oldProficiency = oldBaseline.getProficiency();
        
        // 大幅修改 SubjectState
        SubjectState mathState = student.getSubjectState(Subject.MATH);
        mathState.setMastery(90);
        mathState.setProficiency(85);
        mathState.setConfidence(80);
        mathState.setForgetting(5);
        mathState.setTrend(10);
        
        // 再次调用 captureAcademicBaseline
        student.captureAcademicBaseline();
        
        // 验证 baseline 没有改变
        AcademicBaseline newBaseline = student.getAcademicBaseline(Subject.MATH);
        
        if (Math.abs(newBaseline.getMastery() - oldMastery) > 0.01) {
            throw new AssertionError("baseline mastery 被覆盖: 旧值=" + oldMastery + 
                ", 新值=" + newBaseline.getMastery());
        }
        
        if (Math.abs(newBaseline.getProficiency() - oldProficiency) > 0.01) {
            throw new AssertionError("baseline proficiency 被覆盖: 旧值=" + oldProficiency + 
                ", 新值=" + newBaseline.getProficiency());
        }
    }
    
    /**
     * Test 9: 真实玩家学习后 ability 会变化
     */
    private static void testRealPlayerAbilityChangesAfterLearning() {
        // 使用 DemoDataFactory 创建真实玩家
        GameState state = DemoDataFactory.createInitialGameState();
        Student player = state.getPlayer();
        
        // 记录初始 ability
        double beforeAbility = AcademicAbilityResolver.resolve(player, Subject.MATH, ExamType.MONTHLY);
        
        // 大幅提升数学 SubjectState（模拟学习）
        SubjectState mathState = player.getSubjectState(Subject.MATH);
        mathState.addMastery(20);
        mathState.addProficiency(15);
        mathState.addConfidence(10);
        mathState.addForgetting(-5);
        mathState.addTrend(5);
        
        // 再次计算 ability
        double afterAbility = AcademicAbilityResolver.resolve(player, Subject.MATH, ExamType.MONTHLY);
        
        // 验证 ability 确实增加了
        if (afterAbility <= beforeAbility) {
            throw new AssertionError("真实玩家学习后 effectiveAbility 没有增加: before=" + 
                beforeAbility + ", after=" + afterAbility);
        }
    }
    
    /**
     * Test 10: resolveAll 返回不可修改 Map
     */
    private static void testResolveAllReturnsUnmodifiableMap() {
        Student student = createTestStudent();
        
        // 调用 resolveAll
        java.util.Map<Subject, Double> abilities = AcademicAbilityResolver.resolveAll(student, ExamType.MONTHLY);
        
        // 验证返回的 Map 不为空
        if (abilities == null || abilities.isEmpty()) {
            throw new AssertionError("resolveAll 返回的 Map 为空");
        }
        
        // 验证尝试修改会抛出 UnsupportedOperationException
        boolean exceptionThrown = false;
        try {
            abilities.put(Subject.MATH, 100.0);
        } catch (UnsupportedOperationException e) {
            exceptionThrown = true;
        }
        
        if (!exceptionThrown) {
            throw new AssertionError("resolveAll 返回的 Map 应该是不可修改的，但成功执行了 put 操作");
        }
    }
    
    /**
     * 创建测试学生
     */
    private static Student createTestStudent() {
        Student student = new Student("测试学生", true);
        
        // 设置 ExamProfile
        EnumMap<Subject, Double> ability = new EnumMap<>(Subject.class);
        EnumMap<Subject, Double> bias = new EnumMap<>(Subject.class);
        for (Subject s : Subject.coreSubjects()) {
            ability.put(s, 60.0);
            bias.put(s, 0.0);
        }
        student.setExamProfile(new ExamProfile(ability, 0.7, bias));
        
        // 捕获 baseline
        student.captureAcademicBaseline();
        
        return student;
    }
}
