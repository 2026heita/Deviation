package deviation.test;

import deviation.config.WeeklyLearningConfig;
import deviation.engine.*;
import deviation.gameplay.effect.EffectModifier;
import deviation.gameplay.effect.EffectType;
import deviation.gameplay.weekend.WeekendActionResolver;
import deviation.gameplay.weekend.WeekendActionSelection;
import deviation.gameplay.weekend.WeekendActionType;
import deviation.model.*;

import java.util.List;
import java.util.Random;

/**
 * 第三批 C 回归测试：Weekend Effect 生命周期 + Perturbation 学习效率链 + 学科身份。
 *
 * 覆盖：
 *   1-5  Effect duration 生命周期（不创建后立即 tick）
 *   6-8  Perturbation multiplier 进入 Growth + 状态只执行一次
 *   9    base × effect × perturbation → final 组合公式
 *   10-12 Weekend 学科身份（Subject 保留 / 深研只影响所选科 / 非学科无 Subject）
 */
public class WeeklyModifierRegressionTest {

    public static void main(String[] args) {
        System.out.println("=== WeeklyModifier 回归测试 ===\n");

        int passed = 0;
        int failed = 0;

        String[] testNames = {
            "Test 1: duration=1 创建后不会立即消失",
            "Test 2: 下一周 Growth 能读到该 Effect",
            "Test 3: 一周完整消费后 duration=1 消失",
            "Test 4: duration=2 生命周期（两周边界）",
            "Test 5: 新 weekend effect 不会在创建周被 tick",
            "Test 6: perturbationMultiplier 真正进入 Growth",
            "Test 7: 正向 perturbation → 成长 > neutral",
            "Test 8: Perturbation 状态只执行一次",
            "Test 9: finalEfficiency = base × effect × perturbation",
            "Test 10: 数学 DEEP_STUDY 保留 Subject=MATH",
            "Test 11: 数学周末学习不误伤英语（学科定向）",
            "Test 12: 非学科周末动作无 Subject",
        };

        for (int i = 0; i < testNames.length; i++) {
            int testNo = i + 1;
            try {
                invoke(testNo);
                System.out.println("✓ " + testNames[i] + " PASS");
                passed++;
            } catch (AssertionError e) {
                System.out.println("✗ " + testNames[i] + " FAIL: " + e.getMessage());
                e.printStackTrace();
                failed++;
            } catch (Exception e) {
                System.out.println("✗ " + testNames[i] + " ERROR: " + e.getMessage());
                e.printStackTrace();
                failed++;
            }
        }

        System.out.println("\n=== 测试结果 ===");
        System.out.println("通过: " + passed);
        System.out.println("失败: " + failed);
        System.out.println("总计: " + (passed + failed));

        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void invoke(int testNo) {
        switch (testNo) {
            case 1: testDuration1NotImmediatelyGone(); return;
            case 2: testNextWeekGrowthReadsEffect(); return;
            case 3: testDuration1ConsumedAfterOneWeek(); return;
            case 4: testDuration2Lifecycle(); return;
            case 5: testNewEffectNotTickedInCreationWeek(); return;
            case 6: testPerturbationEntersGrowth(); return;
            case 7: testPositivePerturbationGrowth(); return;
            case 8: testPerturbationStateAppliedOnce(); return;
            case 9: testFinalEfficiencyFormula(); return;
            case 10: testSelectionSubjectIdentity(); return;
            case 11: testDeepStudySubjectDirection(); return;
            case 12: testNonSubjectSelectionEmpty(); return;
            default: throw new IllegalStateException("未知测试: " + testNo);
        }
    }

    // ==================== Test 1-5: Effect 生命周期 ====================

    /** Test 1: duration=1 创建后仍 active（不会创建后立即消失） */
    private static void testDuration1NotImmediatelyGone() {
        Student s = createStudent("T1");
        s.addEffect(EffectModifier.lasting("le", EffectType.LEARNING_EFFICIENCY, 0.1, 1));

        int activeCount = s.getEffectContainer().getActiveEffects().size();
        if (activeCount != 1) {
            throw new AssertionError("duration=1 创建后应立即为 active，实际 active=" + activeCount);
        }
        if (learningMultiplier(s) <= 1.0) {
            throw new AssertionError("active effect 应被读到（multiplier > 1.0）");
        }
    }

    /** Test 2: 下一周 Growth 前能读到该 effect（multiplier != 1.0 且进入 finalEfficiency） */
    private static void testNextWeekGrowthReadsEffect() {
        Student s = createStudent("T2");
        s.addEffect(EffectModifier.lasting("le", EffectType.LEARNING_EFFICIENCY, 0.1, 2));

        double effectMultiplier = learningMultiplier(s);
        if (Math.abs(effectMultiplier - 1.0) < 1e-9) {
            throw new AssertionError("下一周 Growth 应读到 learning effect，multiplier=1.0 说明未消费");
        }

        WeeklyLearningModifiers m = WeeklyLearningModifiers.compose(1.0, effectMultiplier, 1.0);
        if (Math.abs(m.getFinalEfficiency() - 1.0) < 1e-9) {
            throw new AssertionError("finalEfficiency 应包含该 Effect");
        }
    }

    /** Test 3: 一周完整消费（tick 一次）后 duration=1 消失 */
    private static void testDuration1ConsumedAfterOneWeek() {
        Student s = createStudent("T3");
        s.addEffect(EffectModifier.lasting("le", EffectType.LEARNING_EFFICIENCY, 0.1, 1));

        s.setEffectContainer(s.getEffectContainer().tickDown());

        if (learningMultiplier(s) != 1.0) {
            throw new AssertionError("duration=1 消费一周后应消失，multiplier=" + learningMultiplier(s));
        }
        if (!s.getEffectContainer().isEmpty()) {
            throw new AssertionError("duration=1 消费一周后容器应为空");
        }
    }

    /** Test 4: duration=2：tick 一次仍在（第2周生效），tick 两次消失（第3周后不再生效） */
    private static void testDuration2Lifecycle() {
        Student s = createStudent("T4");
        s.addEffect(EffectModifier.lasting("le", EffectType.LEARNING_EFFICIENCY, 0.1, 2));

        s.setEffectContainer(s.getEffectContainer().tickDown()); // 第2周结束
        if (learningMultiplier(s) == 1.0) {
            throw new AssertionError("duration=2 在消费一周后仍应生效（第3周还有剩余）");
        }

        s.setEffectContainer(s.getEffectContainer().tickDown()); // 第3周结束
        if (learningMultiplier(s) != 1.0) {
            throw new AssertionError("duration=2 消费两周后不应再生效（第4周开始）");
        }
    }

    /** Test 5: 遵循"先 tick 旧 Effect、再创建新 Effect"顺序，新 Effect 不被当场 tick */
    private static void testNewEffectNotTickedInCreationWeek() {
        Student s = createStudent("T5");
        s.addEffect(EffectModifier.lasting("old_effect", EffectType.LEARNING_EFFICIENCY, 0.1, 1));

        // 本周结束：先 tick 旧的 active effects
        s.setEffectContainer(s.getEffectContainer().tickDown());

        // 再创建下周的新 effect（不应被刚才的 tick 影响）
        List<EffectModifier> before = s.getEffectContainer().getActiveEffects();
        if (!before.isEmpty()) {
            throw new AssertionError("旧 effect 消费后应被移除，实际剩余=" + before.size());
        }
        s.addEffect(EffectModifier.lasting("new_effect", EffectType.LEARNING_EFFICIENCY, 0.1, 1));

        List<EffectModifier> after = s.getEffectContainer().getActiveEffects();
        if (after.size() != 1) {
            throw new AssertionError("新 effect 应保留，实际 active=" + after.size());
        }
        if (after.get(0).getRemainingDuration() != 1) {
            throw new AssertionError("新 effect 不应被创建周 tick，remainingDuration 应为 1，实际="
                + after.get(0).getRemainingDuration());
        }
    }

    // ==================== Test 6-8: Perturbation ====================

    /** Test 6: perturbationMultiplier 真正进入 Growth（B<1.0 → 主科成长 < A） */
    private static void testPerturbationEntersGrowth() {
        Student a = createStudent("T6A");
        Student b = createStudent("T6B");
        attachPlan(a, Subject.MATH, Subject.ENGLISH, Subject.HISTORY);
        attachPlan(b, Subject.MATH, Subject.ENGLISH, Subject.HISTORY);

        double initMasteryA = a.getSubjectState(Subject.MATH).getMastery();
        double initMasteryB = b.getSubjectState(Subject.MATH).getMastery();

        WeeklyLearningModifiers modA = WeeklyLearningModifiers.compose(1.0, 1.0, 1.0); // neutral
        WeeklyLearningModifiers modB = WeeklyLearningModifiers.compose(1.0, 1.0, 0.8); // 低效

        GrowthEngine.applyWeeklyGrowth(a, modA.getFinalEfficiency(), 0.0, StudyAllocation.empty());
        GrowthEngine.applyWeeklyGrowth(b, modB.getFinalEfficiency(), 0.0, StudyAllocation.empty());

        double growthA = a.getSubjectState(Subject.MATH).getMastery() - initMasteryA;
        double growthB = b.getSubjectState(Subject.MATH).getMastery() - initMasteryB;

        if (growthB >= growthA) {
            throw new AssertionError("低 perturbation 的学生主科成长应更小：A=" + growthA + ", B=" + growthB);
        }
    }

    /** Test 7: 正向 perturbation（>1.0）→ 成长 > neutral */
    private static void testPositivePerturbationGrowth() {
        Student neutral = createStudent("T7N");
        Student boosted = createStudent("T7P");
        attachPlan(neutral, Subject.MATH, Subject.ENGLISH, Subject.HISTORY);
        attachPlan(boosted, Subject.MATH, Subject.ENGLISH, Subject.HISTORY);

        double initNeutral = neutral.getSubjectState(Subject.MATH).getMastery();
        double initBoosted = boosted.getSubjectState(Subject.MATH).getMastery();

        GrowthEngine.applyWeeklyGrowth(neutral, WeeklyLearningModifiers.compose(1.0, 1.0, 1.0).getFinalEfficiency(), 0.0, StudyAllocation.empty());
        GrowthEngine.applyWeeklyGrowth(boosted, WeeklyLearningModifiers.compose(1.0, 1.0, 1.1).getFinalEfficiency(), 0.0, StudyAllocation.empty());

        double growthNeutral = neutral.getSubjectState(Subject.MATH).getMastery() - initNeutral;
        double growthBoosted = boosted.getSubjectState(Subject.MATH).getMastery() - initBoosted;

        if (growthBoosted <= growthNeutral) {
            throw new AssertionError("正向 perturbation 应带来更高成长：boosted=" + growthBoosted + ", neutral=" + growthNeutral);
        }
    }

    /** Test 8: Perturbation 状态只执行一次（不 double apply） */
    private static void testPerturbationStateAppliedOnce() {
        Student s = createStudent("T8");
        s.setFatigue(20.0);
        s.setEmotion(40.0);

        Random constant = new Random() {
            @Override public double nextDouble() { return 0.7; }
            @Override public boolean nextBoolean() { return true; }
            @Override public int nextInt(int bound) { return 0; }
        };

        PerturbationEngine.WeeklyPerturbationResult r =
            PerturbationEngine.applyWeeklyPerturbations(s, constant);

        // 0.85 + 0.7*0.30 = 1.06
        if (Math.abs(r.efficiencyMultiplier - 1.06) > 1e-9) {
            throw new AssertionError("efficiencyMultiplier 应=1.06，实际=" + r.efficiencyMultiplier);
        }
        // 状态扰动一次：fatigue +1.2, emotion +2.0（单次 perturbation，非 double）
        if (Math.abs(s.getFatigue() - 21.2) > 1e-6 || Math.abs(s.getEmotion() - 42.0) > 1e-6) {
            throw new AssertionError("状态应只施加一次：fatigue=" + s.getFatigue() + ", emotion=" + s.getEmotion()
                + "（期望 21.2/42.0，若 double 则为 22.4/44.0）");
        }
    }

    // ==================== Test 9: 组合公式 ====================

    /** Test 9: finalEfficiency = base × effect × perturbation（clamp），不丢向、不重复乘 */
    private static void testFinalEfficiencyFormula() {
        double base = 1.0;
        double effect = 1.1;
        double perturb = 0.9;
        WeeklyLearningModifiers m = WeeklyLearningModifiers.compose(base, effect, perturb);

        double expected = base * effect * perturb; // 0.99
        if (Math.abs(m.getFinalEfficiency() - expected) > 1e-9) {
            throw new AssertionError("finalEfficiency 应=base×effect×perturb=" + expected
                + ", 实际=" + m.getFinalEfficiency());
        }
        // 不能"只取最后一个 multiplier"，也不能重复乘
        if (Math.abs(m.getFinalEfficiency() - perturb) < 1e-9) {
            throw new AssertionError("finalEfficiency 不能只取 perturbation=" + perturb);
        }
        if (Math.abs(m.getEffectMultiplier() - effect) > 1e-9 || Math.abs(m.getPerturbationMultiplier() - perturb) > 1e-9) {
            throw new AssertionError("effect/perturbation 倍率应原样保存");
        }
        // clamp 边界测试：超出上限被 clamp
        double clamped = WeeklyLearningModifiers.compose(2.0, 1.0, 1.0).getFinalEfficiency();
        if (clamped > WeeklyLearningConfig.MAX_LEARNING_EFFICIENCY + 1e-9) {
            throw new AssertionError("finalEfficiency 超出上限应被 clamp");
        }
    }

    // ==================== Test 10-12: Weekend 学科身份 ====================

    /** Test 10: 数学 DEEP_STUDY → type=DEEP_STUDY, subject=MATH */
    private static void testSelectionSubjectIdentity() {
        WeekendActionSelection sel = WeekendActionResolver.resolveSelection("数学");
        if (sel == null || sel.getType() != WeekendActionType.DEEP_STUDY || sel.getSubject() != Subject.MATH) {
            throw new AssertionError("数学应解析为 DEEP_STUDY + Subject.MATH，实际=" + sel);
        }
    }

    /** Test 11: 数学 DEEP_STUDY 只提高数学；英语 DEEP_STUDY 只提高英语 */
    private static void testDeepStudySubjectDirection() {
        Student a = createStudent("T11A"); // 数学 deep study
        Student b = createStudent("T11B"); // 英语 deep study

        double aMathBefore = a.getSubjectState(Subject.MATH).getMastery();
        double bMathBefore = b.getSubjectState(Subject.MATH).getMastery();
        double aEngBefore = a.getSubjectState(Subject.ENGLISH).getMastery();
        double bEngBefore = b.getSubjectState(Subject.ENGLISH).getMastery();

        WeekendDeepStudyApplier.applySubjectGrowth(a, Subject.MATH);
        WeekendDeepStudyApplier.applySubjectGrowth(b, Subject.ENGLISH);

        double aMathAfter = a.getSubjectState(Subject.MATH).getMastery();
        double bMathAfter = b.getSubjectState(Subject.MATH).getMastery();
        double aEngAfter = a.getSubjectState(Subject.ENGLISH).getMastery();
        double bEngAfter = b.getSubjectState(Subject.ENGLISH).getMastery();

        double mathGainA = aMathAfter - aMathBefore;
        double mathGainB = bMathAfter - bMathBefore;
        double engGainA = aEngAfter - aEngBefore;
        double engGainB = bEngAfter - bEngBefore;

        if (mathGainA <= mathGainB) {
            throw new AssertionError("数学深研应使 A 数学成长 > B：A=" + mathGainA + ", B=" + mathGainB);
        }
        if (engGainB <= engGainA) {
            throw new AssertionError("英语深研应使 B 英语成长 > A：B=" + engGainB + ", A=" + engGainA);
        }
        // 深研不误伤未选科：A 未选英语，B 未选数学，二者对应科目应无差（都未对该科深研）
        if (mathGainB != 0.0 || engGainA != 0.0) {
            throw new AssertionError("深研不应带来未选科目成长：B数学=" + mathGainB + ", A英语=" + engGainA);
        }
    }

    /** Test 12: 非学科周末动作（补觉/社交）无 Subject */
    private static void testNonSubjectSelectionEmpty() {
        WeekendActionSelection sleep = WeekendActionResolver.resolveSelection("补觉");
        WeekendActionSelection social = WeekendActionResolver.resolveSelection("社交");

        if (sleep == null || sleep.getType() != WeekendActionType.SLEEP_RECOVERY || sleep.hasSubject()) {
            throw new AssertionError("补觉应解析为 SLEEP_RECOVERY 且无 Subject，实际=" + sleep);
        }
        if (social == null || social.getType() != WeekendActionType.SOCIAL_ACTIVITY || social.hasSubject()) {
            throw new AssertionError("社交应解析为 SOCIAL_ACTIVITY 且无 Subject，实际=" + social);
        }
    }

    // ==================== 工具函数 ====================

    private static Student createStudent(String name) {
        Student s = new Student(name, true);
        for (Subject subj : Subject.coreSubjects()) {
            SubjectState st = s.getSubjectState(subj);
            st.setMastery(50.0);
            st.setProficiency(45.0);
            st.setConfidence(55.0);
            st.setForgetting(20.0);
            st.setTrend(0.0);
        }
        return s;
    }

    private static void attachPlan(Student s, Subject main, Subject keep, Subject weak) {
        WeeklyPlan plan = new WeeklyPlan();
        plan.setStrategy(Strategy.STABLE);
        plan.setMainSubject(main);
        plan.setKeepSubject(keep);
        plan.setWeakSubject(weak);
        plan.setLifeMode(LifeMode.STABLE_ROUTINE);
        plan.setGrowthNodeId("default");
        s.setCurrentPlan(plan);
    }

    private static double learningMultiplier(Student s) {
        return EffectModifierResolver.learningMultiplier(s);
    }
}