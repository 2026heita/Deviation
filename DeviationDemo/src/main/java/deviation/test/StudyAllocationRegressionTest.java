package deviation.test;

import deviation.engine.GrowthEngine;
import deviation.model.*;
import deviation.school.timetable.BlockType;
import deviation.school.timetable.ClassBlock;
import deviation.school.timetable.DaySchedule;
import deviation.school.timetable.WeekTimetable;
import deviation.school.timetable.WeekType;
import deviation.school.timetable.TimeSlot;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;

/**
 * StudyAllocation 回归测试
 * 验证自习分配解析逻辑和 GrowthEngine 集成
 */
public class StudyAllocationRegressionTest {

    public static void main(String[] args) {
        System.out.println("=== StudyAllocation 回归测试 ===\n");
        
        int passed = 0;
        int failed = 0;
        
        // Test 1: Resolver 过滤非法 block
        try {
            testResolverFiltering();
            System.out.println("✓ Test 1 PASS: Resolver 正确过滤非法 block");
            passed++;
        } catch (Exception e) {
            System.out.println("✗ Test 1 FAIL: " + e.getMessage());
            e.printStackTrace();
            failed++;
        }
        
        // Test 2: coverage 计算
        try {
            testCoverageCalculation();
            System.out.println("✓ Test 2 PASS: coverage 计算正确");
            passed++;
        } catch (Exception e) {
            System.out.println("✗ Test 2 FAIL: " + e.getMessage());
            e.printStackTrace();
            failed++;
        }
        
        // Test 3: subjectShare 计算
        try {
            testSubjectShareCalculation();
            System.out.println("✓ Test 3 PASS: subjectShare 计算正确");
            passed++;
        } catch (Exception e) {
            System.out.println("✗ Test 3 FAIL: " + e.getMessage());
            e.printStackTrace();
            failed++;
        }
        
        // Test 4: Growth 受安排影响
        try {
            testGrowthAffectedByAllocation();
            System.out.println("✓ Test 4 PASS: Growth 受自习安排影响");
            passed++;
        } catch (Exception e) {
            System.out.println("✗ Test 4 FAIL: " + e.getMessage());
            e.printStackTrace();
            failed++;
        }
        
        // Test 5: 其他科不能同增
        try {
            testOtherSubjectsNotAffected();
            System.out.println("✓ Test 5 PASS: 其他科目未获得相同 bonus");
            passed++;
        } catch (Exception e) {
            System.out.println("✗ Test 5 FAIL: " + e.getMessage());
            e.printStackTrace();
            failed++;
        }
        
        // Test 6: empty allocation 兼容旧逻辑
        try {
            testEmptyAllocationCompatibility();
            System.out.println("✓ Test 6 PASS: empty allocation 兼容旧逻辑");
            passed++;
        } catch (Exception e) {
            System.out.println("✗ Test 6 FAIL: " + e.getMessage());
            e.printStackTrace();
            failed++;
        }
        
        // Test 7: 端到端学习链（plan → allocation → growth → ability）
        try {
            testEndToEndLearningChain();
            System.out.println("✓ Test 7 PASS: 端到端学习链验证通过");
            passed++;
        } catch (Exception e) {
            System.out.println("✗ Test 7 FAIL: " + e.getMessage());
            e.printStackTrace();
            failed++;
        }
        
        // Test 8: StudyAllocation defensive copy
        try {
            testDefensiveCopy();
            System.out.println("✓ Test 8 PASS: StudyAllocation defensive copy");
            passed++;
        } catch (Exception e) {
            System.out.println("✗ Test 8 FAIL: " + e.getMessage());
            e.printStackTrace();
            failed++;
        }
        
        // Test 9: StudyAllocation validation
        try {
            testValidation();
            System.out.println("✓ Test 9 PASS: StudyAllocation validation");
            passed++;
        } catch (Exception e) {
            System.out.println("✗ Test 9 FAIL: " + e.getMessage());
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
     * Test 1: Resolver 应该只统计 STUDY 和 FREE_TIME 类型的 block
     */
    private static void testResolverFiltering() {
        PlayerWeekPlanState plan = new PlayerWeekPlanState(1);
        WeekTimetable timetable = createTestTimetable();
        
        // 设置自习选择
        plan.setStudyChoice(0, 0, "数学");  // Monday, STUDY block
        plan.setStudyChoice(0, 1, "英语");  // Monday, FREE_TIME block
        plan.setStudyChoice(1, 0, "数学");  // Tuesday, STUDY block
        plan.setStudyChoice(2, 0, "物理");  // Wednesday, CLASS block (应该被忽略)
        
        StudyAllocation allocation = StudyAllocationResolver.resolve(plan, timetable);
        
        // 验证：数学=2, 英语=1, 物理=0 (CLASS block 被忽略)
        if (allocation.getSubjectBlocks(Subject.MATH) != 2) {
            throw new AssertionError("数学期望 2 blocks, 实际 " + allocation.getSubjectBlocks(Subject.MATH));
        }
        if (allocation.getSubjectBlocks(Subject.ENGLISH) != 1) {
            throw new AssertionError("英语期望 1 blocks, 实际 " + allocation.getSubjectBlocks(Subject.ENGLISH));
        }
        if (allocation.getSubjectBlocks(Subject.PHYSICS) != 0) {
            throw new AssertionError("物理期望 0 blocks (CLASS 应被忽略), 实际 " + allocation.getSubjectBlocks(Subject.PHYSICS));
        }
    }
    
    /**
     * Test 2: coverage = assignedBlocks / eligibleBlocks
     */
    private static void testCoverageCalculation() {
        PlayerWeekPlanState plan = new PlayerWeekPlanState(1);
        WeekTimetable timetable = createTestTimetable();
        
        // 设置 2 个自习选择（总共 4 个 eligible blocks）
        plan.setStudyChoice(0, 0, "数学");
        plan.setStudyChoice(0, 1, "英语");
        
        StudyAllocation allocation = StudyAllocationResolver.resolve(plan, timetable);
        
        // eligible = 4 (2 STUDY + 2 FREE_TIME), assigned = 2
        double expectedCoverage = 0.5;
        double actualCoverage = allocation.getCoverage();
        
        if (Math.abs(actualCoverage - expectedCoverage) > 0.01) {
            throw new AssertionError("coverage 期望 " + expectedCoverage + ", 实际 " + actualCoverage);
        }
    }
    
    /**
     * Test 3: subjectShare = subjectBlocks / assignedBlocks
     */
    private static void testSubjectShareCalculation() {
        PlayerWeekPlanState plan = new PlayerWeekPlanState(1);
        WeekTimetable timetable = createTestTimetable();
        
        // 数学 3 blocks, 英语 1 block
        plan.setStudyChoice(0, 0, "数学");
        plan.setStudyChoice(0, 1, "数学");
        plan.setStudyChoice(1, 0, "数学");
        plan.setStudyChoice(1, 1, "英语");
        
        StudyAllocation allocation = StudyAllocationResolver.resolve(plan, timetable);
        
        double mathShare = allocation.getSubjectShare(Subject.MATH);
        double englishShare = allocation.getSubjectShare(Subject.ENGLISH);
        
        // 数学 share = 3/4 = 0.75, 英语 share = 1/4 = 0.25
        if (mathShare <= englishShare) {
            throw new AssertionError("数学 share (" + mathShare + ") 应该大于英语 share (" + englishShare + ")");
        }
        
        if (Math.abs(mathShare - 0.75) > 0.01) {
            throw new AssertionError("数学 share 期望 0.75, 实际 " + mathShare);
        }
    }
    
    /**
     * Test 4: 自习安排应该影响 Growth
     */
    private static void testGrowthAffectedByAllocation() {
        // 创建两个完全相同的学生
        Student studentA = createTestStudent("学生A");
        Student studentB = createTestStudent("学生B");
        
        // 创建相同的 WeeklyPlan
        WeeklyPlan planA = createTestWeeklyPlan(Subject.MATH, Subject.ENGLISH, Subject.PHYSICS);
        WeeklyPlan planB = createTestWeeklyPlan(Subject.MATH, Subject.ENGLISH, Subject.PHYSICS);
        studentA.setCurrentPlan(planA);
        studentB.setCurrentPlan(planB);
        
        // 学生A：数学分配 > 0
        EnumMap<Subject, Integer> blocksA = new EnumMap<>(Subject.class);
        blocksA.put(Subject.MATH, 3);
        blocksA.put(Subject.ENGLISH, 1);
        StudyAllocation allocationA = new StudyAllocation(blocksA, 0, 0, 4, 4);
        
        // 学生B：empty allocation
        StudyAllocation allocationB = StudyAllocation.empty();
        
        // 记录初始状态
        double initialMathMasteryA = studentA.getSubjectState(Subject.MATH).getMastery();
        double initialMathMasteryB = studentB.getSubjectState(Subject.MATH).getMastery();
        
        // 执行 GrowthEngine
        GrowthEngine.applyWeeklyGrowth(studentA, 1.0, 0.0, allocationA);
        GrowthEngine.applyWeeklyGrowth(studentB, 1.0, 0.0, allocationB);
        
        // 验证：A 的数学 mastery 增长应该大于 B
        double finalMathMasteryA = studentA.getSubjectState(Subject.MATH).getMastery();
        double finalMathMasteryB = studentB.getSubjectState(Subject.MATH).getMastery();
        
        double growthA = finalMathMasteryA - initialMathMasteryA;
        double growthB = finalMathMasteryB - initialMathMasteryB;
        
        if (growthA <= growthB) {
            throw new AssertionError("学生A数学增长 (" + growthA + ") 应该大于学生B (" + growthB + ")");
        }
    }
    
    /**
     * Test 5: 只安排数学，其他科目不应该获得相同的 bonus
     */
    private static void testOtherSubjectsNotAffected() {
        // 创建两个完全相同的学生
        Student studentA = createTestStudent("学生A");
        Student studentB = createTestStudent("学生B");
        
        // 创建相同的 WeeklyPlan
        WeeklyPlan planA = createTestWeeklyPlan(Subject.MATH, Subject.ENGLISH, Subject.PHYSICS);
        WeeklyPlan planB = createTestWeeklyPlan(Subject.MATH, Subject.ENGLISH, Subject.PHYSICS);
        studentA.setCurrentPlan(planA);
        studentB.setCurrentPlan(planB);
        
        // 学生A：只安排数学
        EnumMap<Subject, Integer> blocksA = new EnumMap<>(Subject.class);
        blocksA.put(Subject.MATH, 4);
        StudyAllocation allocationA = new StudyAllocation(blocksA, 0, 0, 4, 4);
        
        // 学生B：empty allocation
        StudyAllocation allocationB = StudyAllocation.empty();
        
        // 记录初始状态
        double initialMathMasteryA = studentA.getSubjectState(Subject.MATH).getMastery();
        double initialMathMasteryB = studentB.getSubjectState(Subject.MATH).getMastery();
        double initialHistoryMasteryA = studentA.getSubjectState(Subject.HISTORY).getMastery();
        double initialHistoryMasteryB = studentB.getSubjectState(Subject.HISTORY).getMastery();
        
        // 执行 GrowthEngine
        GrowthEngine.applyWeeklyGrowth(studentA, 1.0, 0.0, allocationA);
        GrowthEngine.applyWeeklyGrowth(studentB, 1.0, 0.0, allocationB);
        
        // 验证：数学增长差异
        double mathGrowthA = studentA.getSubjectState(Subject.MATH).getMastery() - initialMathMasteryA;
        double mathGrowthB = studentB.getSubjectState(Subject.MATH).getMastery() - initialMathMasteryB;
        
        if (mathGrowthA <= mathGrowthB) {
            throw new AssertionError("数学增长差异不正确: A=" + mathGrowthA + ", B=" + mathGrowthB);
        }
        
        // 验证：历史增长差异应该很小（不应该获得相同的 bonus）
        double historyGrowthA = studentA.getSubjectState(Subject.HISTORY).getMastery() - initialHistoryMasteryA;
        double historyGrowthB = studentB.getSubjectState(Subject.HISTORY).getMastery() - initialHistoryMasteryB;
        
        // 历史科目的增长差异应该小于数学科目的增长差异
        double mathDiff = mathGrowthA - mathGrowthB;
        double historyDiff = Math.abs(historyGrowthA - historyGrowthB);
        
        if (historyDiff >= mathDiff * 0.5) {
            throw new AssertionError("历史科目不应该获得接近数学的 bonus: 数学差异=" + mathDiff + ", 历史差异=" + historyDiff);
        }
    }
    
    /**
     * Test 6: empty allocation 应该兼容旧逻辑
     */
    private static void testEmptyAllocationCompatibility() {
        // 创建两个完全相同的学生
        Student studentA = createTestStudent("学生A");
        Student studentB = createTestStudent("学生B");
        
        // 创建相同的 WeeklyPlan
        WeeklyPlan planA = createTestWeeklyPlan(Subject.MATH, Subject.ENGLISH, Subject.PHYSICS);
        WeeklyPlan planB = createTestWeeklyPlan(Subject.MATH, Subject.ENGLISH, Subject.PHYSICS);
        studentA.setCurrentPlan(planA);
        studentB.setCurrentPlan(planB);
        
        // 学生A：使用旧 API（3参数）
        GrowthEngine.applyWeeklyGrowth(studentA, 1.0, 0.0);
        
        // 学生B：使用新 API + empty allocation
        GrowthEngine.applyWeeklyGrowth(studentB, 1.0, 0.0, StudyAllocation.empty());
        
        // 验证：所有科目状态应该在浮点误差范围内一致
        for (Subject subject : Subject.coreSubjects()) {
            SubjectState stateA = studentA.getSubjectState(subject);
            SubjectState stateB = studentB.getSubjectState(subject);
            
            double tolerance = 0.001;
            
            if (Math.abs(stateA.getMastery() - stateB.getMastery()) > tolerance) {
                throw new AssertionError(subject.getChineseName() + " mastery 不一致: A=" + stateA.getMastery() + ", B=" + stateB.getMastery());
            }
            if (Math.abs(stateA.getProficiency() - stateB.getProficiency()) > tolerance) {
                throw new AssertionError(subject.getChineseName() + " proficiency 不一致: A=" + stateA.getProficiency() + ", B=" + stateB.getProficiency());
            }
            if (Math.abs(stateA.getForgetting() - stateB.getForgetting()) > tolerance) {
                throw new AssertionError(subject.getChineseName() + " forgetting 不一致: A=" + stateA.getForgetting() + ", B=" + stateB.getForgetting());
            }
            if (Math.abs(stateA.getConfidence() - stateB.getConfidence()) > tolerance) {
                throw new AssertionError(subject.getChineseName() + " confidence 不一致: A=" + stateA.getConfidence() + ", B=" + stateB.getConfidence());
            }
            if (Math.abs(stateA.getTrend() - stateB.getTrend()) > tolerance) {
                throw new AssertionError(subject.getChineseName() + " trend 不一致: A=" + stateA.getTrend() + ", B=" + stateB.getTrend());
            }
        }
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
            ability.put(s, 60.0);
            bias.put(s, 0.0);
        }
        student.setExamProfile(new ExamProfile(ability, 0.7, bias));
        
        // 初始化 SubjectState
        for (Subject s : Subject.coreSubjects()) {
            SubjectState state = student.getSubjectState(s);
            state.setMastery(50.0);
            state.setProficiency(45.0);
            state.setConfidence(55.0);
            state.setForgetting(20.0);
            state.setTrend(0.0);
        }
        
        // 捕获 baseline
        student.captureAcademicBaseline();
        
        return student;
    }
    
    /**
     * 创建测试 WeeklyPlan
     */
    private static WeeklyPlan createTestWeeklyPlan(Subject main, Subject keep, Subject weak) {
        return new WeeklyPlan() {
            @Override
            public Subject getMainSubject() { return main; }
            @Override
            public Subject getKeepSubject() { return keep; }
            @Override
            public Subject getWeakSubject() { return weak; }
            @Override
            public Strategy getStrategy() { return Strategy.STABLE; }
            @Override
            public LifeMode getLifeMode() { return LifeMode.STABLE_ROUTINE; }
            @Override
            public String getGrowthNodeId() { return "default"; }
            @Override
            public boolean isSimilarTo(WeeklyPlan other) { return false; }
        };
    }
    
    /**
     * 创建测试课表
     * Monday: 1 STUDY + 1 FREE_TIME
     * Tuesday: 1 STUDY + 1 FREE_TIME
     * Wednesday: 1 CLASS (应该被忽略)
     */
    private static WeekTimetable createTestTimetable() {
        List<DaySchedule> days = new ArrayList<>();
        
        // Monday
        List<ClassBlock> mondayBlocks = new ArrayList<>();
        mondayBlocks.add(new ClassBlock(TimeSlot.period1(), null, BlockType.STUDY));
        mondayBlocks.add(new ClassBlock(TimeSlot.period2(), null, BlockType.FREE_TIME));
        DaySchedule monday = new DaySchedule("周一", mondayBlocks);
        days.add(monday);
        
        // Tuesday
        List<ClassBlock> tuesdayBlocks = new ArrayList<>();
        tuesdayBlocks.add(new ClassBlock(TimeSlot.period1(), null, BlockType.STUDY));
        tuesdayBlocks.add(new ClassBlock(TimeSlot.period2(), null, BlockType.FREE_TIME));
        DaySchedule tuesday = new DaySchedule("周二", tuesdayBlocks);
        days.add(tuesday);
        
        // Wednesday
        List<ClassBlock> wednesdayBlocks = new ArrayList<>();
        wednesdayBlocks.add(new ClassBlock(TimeSlot.period1(), Subject.PHYSICS, BlockType.CLASS));
        DaySchedule wednesday = new DaySchedule("周三", wednesdayBlocks);
        days.add(wednesday);
        
        return new WeekTimetable(WeekType.BALANCED_WEEK, 1, days, null, null, null);
    }
    
    /**
     * Test 7: 端到端学习链验证
     * 验证完整流程：plan → allocation → growth → ability
     */
    private static void testEndToEndLearningChain() {
        // 创建测试学生
        Student student = createTestStudent("端到端测试学生");
        
        // 记录初始数学能力
        double initialAbility = deviation.engine.AcademicAbilityResolver.resolve(
            student, Subject.MATH, deviation.model.ExamType.MONTHLY);
        
        // 创建 WeeklyPlan（数学为主科）
        WeeklyPlan plan = createTestWeeklyPlan(Subject.MATH, Subject.ENGLISH, Subject.PHYSICS);
        student.setCurrentPlan(plan);
        
        // 创建课表（包含 4 个可分配 blocks）
        WeekTimetable timetable = createTestTimetable();
        
        // 创建 PlayerWeekPlanState 并设置自习选择（全部选择数学）
        deviation.model.PlayerWeekPlanState playerPlan = 
            new deviation.model.PlayerWeekPlanState(1);
        playerPlan.setStudyChoice(0, 0, "数学");  // Monday STUDY
        playerPlan.setStudyChoice(0, 1, "数学");  // Monday FREE_TIME
        playerPlan.setStudyChoice(1, 0, "数学");  // Tuesday STUDY
        playerPlan.setStudyChoice(1, 1, "数学");  // Tuesday FREE_TIME
        
        // 解析 allocation
        StudyAllocation allocation = StudyAllocationResolver.resolve(playerPlan, timetable);
        
        // 验证 allocation 正确解析
        if (allocation.getSubjectBlocks(Subject.MATH) != 4) {
            throw new AssertionError("数学期望 4 blocks, 实际 " + allocation.getSubjectBlocks(Subject.MATH));
        }
        
        // 执行 GrowthEngine（带 allocation）
        GrowthEngine.applyWeeklyGrowth(student, 1.0, 0.0, allocation);
        
        // 计算新的数学能力
        double newAbility = deviation.engine.AcademicAbilityResolver.resolve(
            student, Subject.MATH, deviation.model.ExamType.MONTHLY);
        
        // 验证能力确实提升了
        if (newAbility <= initialAbility) {
            throw new AssertionError("端到端学习链失败: 初始能力=" + initialAbility + 
                ", 新能力=" + newAbility + " (应该提升)");
        }
        
        // 验证提升幅度合理（至少 0.5）
        double improvement = newAbility - initialAbility;
        if (improvement < 0.5) {
            throw new AssertionError("能力提升过小: " + improvement + " (期望至少 0.5)");
        }
        
        System.out.println("  初始能力: " + String.format("%.2f", initialAbility) + 
            ", 新能力: " + String.format("%.2f", newAbility) + 
            ", 提升: " + String.format("%.2f", improvement));
    }
    
    /**
     * Test 8: StudyAllocation defensive copy 验证
     * 验证构造器会复制传入的 map，外部修改不会影响已创建的 allocation
     */
    private static void testDefensiveCopy() {
        // 创建原始 map
        EnumMap<Subject, Integer> originalMap = new EnumMap<>(Subject.class);
        originalMap.put(Subject.MATH, 3);
        originalMap.put(Subject.ENGLISH, 2);
        
        // 创建 StudyAllocation
        StudyAllocation allocation = new StudyAllocation(originalMap, 0, 0, 5, 5);
        
        // 验证初始值正确
        if (allocation.getSubjectBlocks(Subject.MATH) != 3) {
            throw new AssertionError("初始数学期望 3, 实际 " + allocation.getSubjectBlocks(Subject.MATH));
        }
        
        // 修改原始 map
        originalMap.put(Subject.MATH, 99);
        originalMap.put(Subject.CHINESE, 5);
        
        // 验证 allocation 不受影响
        if (allocation.getSubjectBlocks(Subject.MATH) != 3) {
            throw new AssertionError("defensive copy 失败: 修改原始 map 后数学期望仍为 3, 实际 " + 
                allocation.getSubjectBlocks(Subject.MATH));
        }
        
        if (allocation.getSubjectBlocks(Subject.CHINESE) != 0) {
            throw new AssertionError("defensive copy 失败: 原始 map 新增的科目不应该出现在 allocation 中");
        }
    }
    
    /**
     * Test 9: StudyAllocation validation 验证
     * 验证构造器会拒绝非法参数
     */
    private static void testValidation() {
        EnumMap<Subject, Integer> validMap = new EnumMap<>(Subject.class);
        validMap.put(Subject.MATH, 2);
        
        // 测试 1: assignedBlocks > eligibleBlocks 应该抛出异常
        boolean caught1 = false;
        try {
            new StudyAllocation(validMap, 0, 0, 10, 5);  // assigned=10 > eligible=5
        } catch (IllegalArgumentException e) {
            caught1 = true;
        }
        if (!caught1) {
            throw new AssertionError("assignedBlocks > eligibleBlocks 应该抛出 IllegalArgumentException");
        }
        
        // 测试 2: 负数 assignedBlocks 应该抛出异常
        boolean caught2 = false;
        try {
            new StudyAllocation(validMap, 0, 0, -1, 5);
        } catch (IllegalArgumentException e) {
            caught2 = true;
        }
        if (!caught2) {
            throw new AssertionError("负数 assignedBlocks 应该抛出 IllegalArgumentException");
        }
        
        // 测试 3: 负数 eligibleBlocks 应该抛出异常
        boolean caught3 = false;
        try {
            new StudyAllocation(validMap, 0, 0, 0, -1);
        } catch (IllegalArgumentException e) {
            caught3 = true;
        }
        if (!caught3) {
            throw new AssertionError("负数 eligibleBlocks 应该抛出 IllegalArgumentException");
        }
        
        // 测试 4: 合法参数应该正常创建
        try {
            StudyAllocation valid = new StudyAllocation(validMap, 1, 0, 3, 5);
            if (valid.getAssignedBlocks() != 3 || valid.getEligibleBlocks() != 5) {
                throw new AssertionError("合法参数创建失败");
            }
        } catch (Exception e) {
            throw new AssertionError("合法参数不应该抛出异常: " + e.getMessage());
        }
    }
}
