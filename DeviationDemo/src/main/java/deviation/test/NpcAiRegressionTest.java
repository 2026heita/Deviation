package deviation.test;

import deviation.data.WeekCalendar;
import deviation.engine.AcademicAbilityResolver;
import deviation.engine.GameEngine;
import deviation.engine.GrowthEngine;
import deviation.engine.NpcAcademicAssessmentResolver;
import deviation.engine.NpcEngine;
import deviation.engine.SnapshotService;
import deviation.model.ExamType;
import deviation.model.NpcPlanningStyle;
import deviation.model.NpcProfile;
import deviation.model.Strategy;
import deviation.model.Student;
import deviation.model.StudyAllocation;
import deviation.model.Subject;
import deviation.model.SubjectState;
import deviation.model.WeeklyPlan;

import java.util.HashMap;
import java.util.Map;

/**
 * NPC AI 回归测试：动态规划真实化 + 只读决策（不直接改分 / 不改学业状态）。
 */
public class NpcAiRegressionTest {

    public static void main(String[] args) {
        System.out.println("=== NpcAi 回归测试 ===\n");
        int passed = 0;
        int failed = 0;
        String[] names = {
            "Test 1: 无固定三科占位（按状态选科）",
            "Test 2: weak 正确响应 MATH 最弱",
            "Test 3: 弱科改变后 AI 会重新规划",
            "Test 4: main/keep/weak 不重复",
            "Test 5: 计划权重合法（非负、和≈1）",
            "Test 6: 不同学业状态产生不同 plan",
            "Test 7: 不同 planning style 有可观察差异",
            "Test 8: 高 fatigue 只改强度不改分",
            "Test 9: NpcEngine 纯规划不改 SubjectState",
            "Test 10: 正式 Growth 才会改变学业",
            "Test 11: 计划变化最终能影响 effectiveAbility",
            "Test 12: AI 不改变 official totalScore（非考试周）",
            "Test 13: 考试后 AI 能基于新状态继续规划",
            "Test 14: 无姓名分支",
        };
        for (int i = 0; i < names.length; i++) {
            int n = i + 1;
            try {
                invoke(n);
                System.out.println("✓ " + names[i] + " PASS");
                passed++;
            } catch (AssertionError e) {
                System.out.println("✗ " + names[i] + " FAIL: " + e.getMessage());
                e.printStackTrace();
                failed++;
            } catch (Exception e) {
                System.out.println("✗ " + names[i] + " ERROR: " + e);
                e.printStackTrace();
                failed++;
            }
        }
        System.out.println("\n=== 通过=" + passed + " 失败=" + failed + " ===");
        if (failed > 0) System.exit(1);
    }

    private static void invoke(int n) {
        switch (n) {
            case 1: t1NoFixedPlaceholder(); return;
            case 2: t2WeakReponse(); return;
            case 3: t3WeakReplan(); return;
            case 4: t4Distinct(); return;
            case 5: t5LegalWeights(); return;
            case 6: t6DifferentStateDifferentPlan(); return;
            case 7: t7DifferentStyle(); return;
            case 8: t8FatigueNoScoreChange(); return;
            case 9: t9PlanningReadOnlySubjectState(); return;
            case 10: t10GrowthChangesAcademicOnly(); return;
            case 11: t11PlanAffectsEffectiveAbility(); return;
            case 12: t12NoOfficialScoreChange(); return;
            case 13: t13PostExamContinuePlanning(); return;
            case 14: t14NoNameBranch(); return;
            default: throw new IllegalStateException();
        }
    }

    // ==================== 工具 ====================

    private static Student npc(NpcProfile profile) {
        return new Student("NPC_" + profile.name(), false, profile);
    }

    private static void setState(Student s, Subject sub,
                                 double m, double p, double f, double c, double t) {
        SubjectState st = s.getSubjectState(sub);
        st.setMastery(m);
        st.setProficiency(p);
        st.setForgetting(f);
        st.setConfidence(c);
        st.setTrend(t);
    }

    private static void flatten(Student s, double m, double p, double f, double c, double t) {
        for (Subject sub : Subject.coreSubjects()) setState(s, sub, m, p, f, c, t);
    }

    private static Map<String, Double> academicSig(Student s) {
        Map<String, Double> sig = new HashMap<>();
        for (Subject sub : Subject.coreSubjects()) sig.put(sub.name(), NpcAcademicAssessmentResolver.academicIndex(s, sub));
        return sig;
    }

    // ==================== Test 1-14 ====================

    /** 构造 最弱=ENGLISH、最强=PHYSICS，计划必须由状态决定，而非固定 CHINESE/HISTORY。 */
    private static void t1NoFixedPlaceholder() {
        Student s = npc(NpcProfile.HIDDEN_WORKER); // BALANCED
        flatten(s, 50, 50, 20, 50, 0);
        setState(s, Subject.PHYSICS, 92, 90, 2, 95, 8);   // 最强
        setState(s, Subject.ENGLISH, 12, 10, 55, 10, -8); // 最弱

        WeeklyPlan plan = NpcEngine.generateNpcPlan(s, 3);
        if (plan.getWeakSubject() != Subject.ENGLISH) {
            throw new AssertionError("weak 应由最弱科 ENGLISH，实际=" + plan.getWeakSubject());
        }
        if (plan.getKeepSubject() != Subject.PHYSICS) {
            throw new AssertionError("keep 应由最强科 PHYSICS，实际=" + plan.getKeepSubject());
        }
        // 不再是固定占位（main=CHINESE / weak=HISTORY）
        if (plan.getWeakSubject() == Subject.HISTORY) {
            throw new AssertionError("弱科不应固定 HISTORY");
        }
    }

    /** MATH 明显最弱 → weak == MATH。 */
    private static void t2WeakReponse() {
        Student s = npc(NpcProfile.HIDDEN_WORKER);
        flatten(s, 50, 50, 20, 50, 0);
        setState(s, Subject.MATH, 5, 5, 60, 5, -10); // 明显最弱
        WeeklyPlan plan = NpcEngine.generateNpcPlan(s, 3);
        if (plan.getWeakSubject() != Subject.MATH) {
            throw new AssertionError("weak 应为 MATH，实际=" + plan.getWeakSubject());
        }
    }

    /** 弱科变化（MATH→ENGLISH）后，下一周 AI 应重新规划。 */
    private static void t3WeakReplan() {
        Student s = npc(NpcProfile.HIDDEN_WORKER);
        flatten(s, 50, 50, 20, 50, 0);
        setState(s, Subject.MATH, 5, 5, 60, 5, -10); // MATH 最弱
        WeeklyPlan plan1 = NpcEngine.generateNpcPlan(s, 3);

        // 人为改善 MATH，让 ENGLISH 成为最弱
        setState(s, Subject.MATH, 95, 90, 2, 90, 8);
        setState(s, Subject.ENGLISH, 8, 8, 65, 8, -12);
        WeeklyPlan plan2 = NpcEngine.generateNpcPlan(s, 4);

        if (plan1.getWeakSubject() == plan2.getWeakSubject()) {
            throw new AssertionError("弱科变化后 AI 必须重选 weak：" + plan1.getWeakSubject());
        }
        if (plan2.getWeakSubject() != Subject.ENGLISH) {
            throw new AssertionError("plan2.weak 应为 ENGLISH，实际=" + plan2.getWeakSubject());
        }
    }

    /** 正常 9 科环境：main/keep/weak 三者不同。 */
    private static void t4Distinct() {
        Student s = npc(NpcProfile.HIDDEN_WORKER);
        flatten(s, 50, 50, 20, 50, 0);
        WeeklyPlan plan = NpcEngine.generateNpcPlan(s, 3);
        Subject m = plan.getMainSubject(), k = plan.getKeepSubject(), w = plan.getWeakSubject();
        if (m == null || k == null || w == null) throw new AssertionError("科目不能为空");
        if (m == k || m == w || k == w) {
            throw new AssertionError("main/keep/weak 重复：" + m + "/" + k + "/" + w);
        }
    }

    /** 权重由 Strategy 提供，非负且和≈1。 */
    private static void t5LegalWeights() {
        for (Strategy st : Strategy.values()) {
            double mw = st.getMainWeight(), kw = st.getKeepWeight(), ww = st.getWeakWeight();
            if (mw < 0 || kw < 0 || ww < 0) throw new AssertionError("负权重: " + st);
            if (Math.abs((mw + kw + ww) - 1.0) > 1e-9) {
                throw new AssertionError("权重和≠1: " + st + " sum=" + (mw + kw + ww));
            }
        }
        // generate 一个 plan 也验证其 strategy 权重在合法区间
        Student s = npc(NpcProfile.HIDDEN_WORKER);
        flatten(s, 50, 50, 20, 50, 0);
        WeeklyPlan plan = NpcEngine.generateNpcPlan(s, 3);
        Strategy st = plan.getStrategy();
        double mw = st.getMainWeight(), kw = st.getKeepWeight(), ww = st.getWeakWeight();
        if (mw < 0 || kw < 0 || ww < 0) throw new AssertionError("plan 权重非负");
        if (Math.abs((mw + kw + ww) - 1.0) > 1e-9) throw new AssertionError("plan 权重和≠1");
    }

    /** 相同 style、不同学业状态（强弱科序不同）→ 计划不同。 */
    private static void t6DifferentStateDifferentPlan() {
        Student a = npc(NpcProfile.HIDDEN_WORKER); // BALANCED
        Student b = npc(NpcProfile.HIDDEN_WORKER);
        flatten(a, 50, 50, 20, 50, 0);
        flatten(b, 50, 50, 20, 50, 0);
        setState(a, Subject.PHYSICS, 90, 90, 2, 90, 8);   // A 最强物理、最弱英语
        setState(a, Subject.ENGLISH, 10, 10, 60, 10, -10);
        setState(b, Subject.HISTORY, 90, 90, 2, 90, 8);   // B 最强历史、最弱数学
        setState(b, Subject.MATH, 10, 10, 60, 10, -10);

        WeeklyPlan pa = NpcEngine.generateNpcPlan(a, 3);
        WeeklyPlan pb = NpcEngine.generateNpcPlan(b, 3);
        if (pa.getWeakSubject() != Subject.ENGLISH) throw new AssertionError("A 弱科应为 ENGLISH: " + pa.getWeakSubject());
        if (pb.getWeakSubject() != Subject.MATH) throw new AssertionError("B 弱科应为 MATH: " + pb.getWeakSubject());
        boolean same = pa.getMainSubject() == pb.getMainSubject()
            && pa.getKeepSubject() == pb.getKeepSubject()
            && pa.getWeakSubject() == pb.getWeakSubject()
            && pa.getStrategy() == pb.getStrategy();
        if (same) throw new AssertionError("不同学业状态不应产生机械相同计划");
    }

    /** 相同学业状态，WEAKNESS_RECOVERY 与 STRENGTH_FOCUS 需有可观察差异。 */
    private static void t7DifferentStyle() {
        Student rec = npc(NpcProfile.ENGLISH_STABLE);   // WEAKNESS_RECOVERY
        Student str = npc(NpcProfile.MATH_MONSTER);     // STRENGTH_FOCUS
        flatten(rec, 50, 50, 20, 50, 0);
        flatten(str, 50, 50, 20, 50, 0);

        WeeklyPlan pr = NpcEngine.generateNpcPlan(rec, 3);
        WeeklyPlan ps = NpcEngine.generateNpcPlan(str, 3);
        boolean diff = pr.getMainSubject() != ps.getMainSubject()
            || pr.getStrategy() != ps.getStrategy();
        if (!diff) {
            throw new AssertionError("不同 planning style 应产生可观察差异");
        }
        if (NpcPlanningStyle.fromProfile(NpcProfile.ENGLISH_STABLE) != NpcPlanningStyle.WEAKNESS_RECOVERY
            || NpcPlanningStyle.fromProfile(NpcProfile.MATH_MONSTER) != NpcPlanningStyle.STRENGTH_FOCUS) {
            throw new AssertionError("style 映射错误");
        }
    }

    /** 高 fatigue：只改计划强度/倾向，不改总分。 */
    private static void t8FatigueNoScoreChange() {
        Student s = npc(NpcProfile.HIDDEN_WORKER);
        flatten(s, 50, 50, 20, 50, 0);
        s.setTotalScore(520.0);
        s.setFatigue(85.0); // 高疲劳
        double before = s.getTotalScore();
        WeeklyPlan plan = NpcEngine.generateNpcPlan(s, 3);
        if (Math.abs(s.getTotalScore() - before) > 1e-9) {
            throw new AssertionError("高 fatigue 不应改分，实际变化: " + before + "→" + s.getTotalScore());
        }
        // 高疲劳应倾向恢复/低耗（计划强度降低），但不扣分
        if (plan.getStrategy() != Strategy.RECOVERY) {
            throw new AssertionError("高疲劳 plan 应为 RECOVERY，实际=" + plan.getStrategy());
        }
    }

    /** 纯 generateNpcPlan 不改任何 SubjectState。 */
    private static void t9PlanningReadOnlySubjectState() {
        Student s = npc(NpcProfile.HIDDEN_WORKER);
        flatten(s, 55, 45, 25, 60, 3);
        Map<String, Double> before = new HashMap<>();
        Map<String, double[]> beforeFull = new HashMap<>();
        for (Subject sub : Subject.coreSubjects()) {
            SubjectState st = s.getSubjectState(sub);
            before.put(sub.name(), st.getMastery());
            beforeFull.put(sub.name(), new double[]{st.getMastery(), st.getProficiency(), st.getForgetting(),
                st.getConfidence(), st.getTrend()});
        }

        NpcEngine.generateNpcPlan(s, 3);

        for (Subject sub : Subject.coreSubjects()) {
            SubjectState st = s.getSubjectState(sub);
            double[] b = beforeFull.get(sub.name());
            if (Math.abs(st.getMastery() - b[0]) > 1e-9 || Math.abs(st.getProficiency() - b[1]) > 1e-9
                || Math.abs(st.getForgetting() - b[2]) > 1e-9 || Math.abs(st.getConfidence() - b[3]) > 1e-9
                || Math.abs(st.getTrend() - b[4]) > 1e-9) {
                throw new AssertionError("AI planning 不应修改 SubjectState: " + sub);
            }
        }
    }

    /** 只规划不改学业；走正式 Growth 才会变。 */
    private static void t10GrowthChangesAcademicOnly() {
        // A：只 generate plan
        Student a = npc(NpcProfile.HIDDEN_WORKER);
        flatten(a, 50, 50, 20, 50, 0);
        Map<String, Double> aBefore = academicSig(a);
        NpcEngine.generateNpcPlan(a, 3);
        Map<String, Double> aAfter = academicSig(a);
        for (String k : aBefore.keySet()) {
            if (Math.abs(aAfter.get(k) - aBefore.get(k)) > 1e-9) {
                throw new AssertionError("A 只规划不应改变学业: " + k);
            }
        }

        // B：generate plan + GrowthEngine
        Student b = npc(NpcProfile.HIDDEN_WORKER);
        flatten(b, 50, 50, 20, 50, 0);
        WeeklyPlan pb = NpcEngine.generateNpcPlan(b, 3);
        GrowthEngine.applyWeeklyGrowth(b, 1.0, 0.0, StudyAllocation.empty());
        // 对比 B 与 A 的任一科 index 差异（B 有 growth，A 没有）
        boolean changed = false;
        for (Subject sub : Subject.coreSubjects()) {
            if (Math.abs(NpcAcademicAssessmentResolver.academicIndex(b, sub) - aBefore.get(sub.name())) > 1e-9) {
                changed = true;
                break;
            }
        }
        if (!changed) throw new AssertionError("走正式 Growth 后学业应发生变化");
    }

    /** 计划补数学 → 真实执行一周 Growth → MATH effectiveAbility 提升。 */
    private static void t11PlanAffectsEffectiveAbility() {
        Student s = npc(NpcProfile.HIDDEN_WORKER); // BALANCED
        flatten(s, 50, 50, 20, 50, 0);
        setState(s, Subject.MATH, 30, 25, 40, 30, 0); // MATH 明显最弱
        s.captureAcademicBaseline();

        WeeklyPlan plan = NpcEngine.generateNpcPlan(s, 5);
        if (plan.getWeakSubject() != Subject.MATH && plan.getMainSubject() != Subject.MATH) {
            throw new AssertionError("补数学计划应至少覆盖 MATH：main=" + plan.getMainSubject()
                + " weak=" + plan.getWeakSubject());
        }
        double before = AcademicAbilityResolver.resolve(s, Subject.MATH, ExamType.MONTHLY);
        GrowthEngine.applyWeeklyGrowth(s, 1.0, 0.0, StudyAllocation.empty());
        double after = AcademicAbilityResolver.resolve(s, Subject.MATH, ExamType.MONTHLY);
        if (after <= before) {
            throw new AssertionError("补数学计划应提升 MATH effectiveAbility：before=" + before + " after=" + after);
        }
    }

    /** 非考试周：AI 计划 + weekly growth 不改变 official totalScore。 */
    private static void t12NoOfficialScoreChange() {
        Student s = npc(NpcProfile.HIDDEN_WORKER);
        flatten(s, 50, 50, 20, 50, 0);
        int nonExamWeek = 3; // WeekCalendar.getExamType(3) == NONE
        if (WeekCalendar.getExamType(nonExamWeek) != ExamType.NONE) throw new AssertionError("预置周应为非考试周");
        s.setTotalScore(505.0);
        double before = s.getTotalScore();

        NpcEngine.generateNpcPlan(s, nonExamWeek);
        GrowthEngine.applyWeeklyGrowth(s, 1.0, 0.0, StudyAllocation.empty());

        if (Math.abs(s.getTotalScore() - before) > 1e-9) {
            throw new AssertionError("AI 计划/widget 成长不应直接改 official totalScore: before=" + before
                + " after=" + s.getTotalScore());
        }
    }

    /** 走真实 Engine 推进数个考试周期后，下一周继续规划应合法无 stale/NPE。 */
    private static void t13PostExamContinuePlanning() {
        GameEngine ge = new GameEngine();
        int guard = 0;
        while (ge.getCurrentWeek() < 12 && !ge.getGameState().isTermCompleted() && guard < 20) {
            ge.advance(0.0);
            guard++;
        }
        for (Student npc : ge.getGameState().getAllStudents()) {
            if (npc.isPlayer()) continue;
            WeeklyPlan plan = NpcEngine.generateNpcPlan(npc, ge.getCurrentWeek());
            if (plan.getMainSubject() == null || plan.getKeepSubject() == null || plan.getWeakSubject() == null) {
                throw new AssertionError("考试后继续规划出现空科目: " + npc.getName());
            }
            if (plan.getMainSubject() == plan.getKeepSubject()
                || plan.getMainSubject() == plan.getWeakSubject()
                || plan.getKeepSubject() == plan.getWeakSubject()) {
                throw new AssertionError("规划命中偶像重复科目: " + npc.getName());
            }
        }
    }

    /** 名字不同但状态/profile/style/fatigue 相同 → 计划必须一致（确定性）。 */
    private static void t14NoNameBranch() {
        Student a = npc(NpcProfile.HIDDEN_WORKER);
        Student b = npc(NpcProfile.HIDDEN_WORKER);
        flatten(a, 50, 50, 20, 50, 0);
        flatten(b, 50, 50, 20, 50, 0);
        WeeklyPlan pa = NpcEngine.generateNpcPlan(a, 3);
        WeeklyPlan pb = NpcEngine.generateNpcPlan(b, 3);
        if (pa.getMainSubject() != pb.getMainSubject() || pa.getKeepSubject() != pb.getKeepSubject()
            || pa.getWeakSubject() != pb.getWeakSubject() || pa.getStrategy() != pb.getStrategy()) {
            throw new AssertionError("姓名不应影响规划（确定性被破坏）");
        }
    }
}