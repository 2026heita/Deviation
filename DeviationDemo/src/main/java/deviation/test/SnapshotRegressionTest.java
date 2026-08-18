package deviation.test;

import deviation.config.SnapshotConfig;
import deviation.data.WeekCalendar;
import deviation.engine.*;
import deviation.gameplay.effect.EffectModifier;
import deviation.gameplay.effect.EffectType;
import deviation.model.*;
import deviation.model.snapshot.GameSnapshot;
import deviation.util.ExamScoreRules;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * 第三批 G 回归测试：GameSnapshot capture/restore 一致性与完整性。
 */
public class SnapshotRegressionTest {

    public static void main(String[] args) {
        System.out.println("=== Snapshot 回归测试 ===\n");
        int passed = 0;
        int failed = 0;

        String[] names = {
            "Test 1: 基础 week/termCompleted round-trip",
            "Test 2: Student SubjectState round-trip",
            "Test 3: ExamProfile + AcademicBaseline → effectiveAbility 一致",
            "Test 4: latest ExamResult round-trip",
            "Test 5: 历史周计划（2/3）分别正确",
            "Test 6: Effect remaining duration 保存/继续过期",
            "Test 7: Mobility active state 恢复不丢",
            "Test 8: Event once-only 保存后不再触发",
            "Test 9: Event delayed action save/load 不重置",
            "Test 10: RuleEngine BaseState round-trip",
            "Test 11: Snapshot defensive copy（改 live 不影响快照）",
            "Test 12: 非法 schema 拒绝",
            "Test 13: Save→Load→Continue（Week8→12）",
            "Test 14: termCompleted snapshot 恢复后能 Ending",
            "Test 15: Observation node round-trip",
            "Test 16: Method node round-trip",
            "Test 17: Research modifier/feature derived 状态 round-trip",
            "Test 18: restore 不重复 complete reward",
            "Test 19: restore 不产生 Rule/UI event",
            "Test 20: Research defensive copy",
            "Test 21: unknown research node 拒绝",
            "Test 22: schema v1/v999 行为",
            "Test 23: 不存在不可持久化 future（Runnable 生产路径已禁）",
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
            case 1: t1Basic(); return;
            case 2: t2SubjectState(); return;
            case 3: t3EffectiveAbility(); return;
            case 4: t4ExamResult(); return;
            case 5: t5WeekPlans(); return;
            case 6: t6EffectDuration(); return;
            case 7: t7Mobility(); return;
            case 8: t8EventOnceOnly(); return;
            case 9: t9EventDelayed(); return;
            case 10: t10RuleBaseState(); return;
            case 11: t11DefensiveCopy(); return;
            case 12: t12IllegalSchema(); return;
            case 13: t13SaveLoadContinue(); return;
            case 14: t14TermCompleted(); return;
            case 15: t15ObservationRoundTrip(); return;
            case 16: t16MethodRoundTrip(); return;
            case 17: t17ResearchDerived(); return;
            case 18: t18NoRewardDouble(); return;
            case 19: t19NoRuleUiEventOnRestore(); return;
            case 20: t20ResearchDefensiveCopy(); return;
            case 21: t21UnknownResearchNode(); return;
            case 22: t22SchemaV1V999(); return;
            case 23: t23NoRunnableFutureProduction(); return;
            default: throw new IllegalStateException();
        }
    }

    private static void t1Basic() {
        GameEngine ge = new GameEngine();
        GameSnapshot s = SnapshotService.capture(ge);
        GameEngine r = SnapshotService.restore(s);
        if (r.getCurrentWeek() != ge.getCurrentWeek())
            throw new AssertionError("currentWeek 不一致: " + r.getCurrentWeek() + " vs " + ge.getCurrentWeek());
        if (r.getGameState().isTermCompleted() != false)
            throw new AssertionError("termCompleted 应为 false");
        if (r.getPlayer() == null || r.getAllStudents().isEmpty())
            throw new AssertionError("restore 后 population 为空");
    }

    private static void t2SubjectState() {
        GameEngine ge = new GameEngine();
        Student p = ge.getPlayer();
        SubjectState st = p.getSubjectState(Subject.MATH);
        st.setMastery(61); st.setProficiency(42); st.setForgetting(33);
        st.setConfidence(77); st.setTrend(9); st.setLastScore(88); st.setCurrentScore(66);

        GameEngine r = SnapshotService.restore(SnapshotService.capture(ge));
        SubjectState rs = r.getPlayer().getSubjectState(Subject.MATH);
        assertEq(rs.getMastery(), 61, "mastery");
        assertEq(rs.getProficiency(), 42, "proficiency");
        assertEq(rs.getForgetting(), 33, "forgetting");
        assertEq(rs.getConfidence(), 77, "confidence");
        assertEq(rs.getTrend(), 9, "trend");
        assertEq(rs.getLastScore(), 88, "lastScore");
        assertEq(rs.getCurrentScore(), 66, "currentScore");
    }

    private static void t3EffectiveAbility() {
        GameEngine ge = new GameEngine();
        Student p = ge.getPlayer();
        // 固定科目状态与 profile，保证 before/after 确定性
        p.getSubjectState(Subject.MATH).setMastery(60);
        p.getSubjectState(Subject.MATH).setProficiency(55);
        p.getSubjectState(Subject.MATH).setConfidence(60);
        p.getSubjectState(Subject.MATH).setForgetting(20);
        p.getSubjectState(Subject.MATH).setTrend(0);
        EnumMap<Subject, Double> ability = new EnumMap<>(Subject.class);
        EnumMap<Subject, Double> bias = new EnumMap<>(Subject.class);
        for (Subject s : Subject.coreSubjects()) { ability.put(s, 55.0); bias.put(s, 0.0); }
        ability.put(Subject.MATH, 62.0);
        p.setExamProfile(new ExamProfile(ability, 0.7, bias));
        p.captureAcademicBaseline();

        double before = AcademicAbilityResolver.resolve(p, Subject.MATH, ExamType.MONTHLY);
        GameEngine r = SnapshotService.restore(SnapshotService.capture(ge));
        double after = AcademicAbilityResolver.resolve(r.getPlayer(), Subject.MATH, ExamType.MONTHLY);
        if (Math.abs(before - after) > 1e-6) {
            throw new AssertionError("effectiveAbility before=" + before + " after=" + after + " 不一致（baseline 可能被重新捕获）");
        }
    }

    private static void t4ExamResult() {
        GameEngine ge = new GameEngine();
        Student p = ge.getPlayer();
        Map<Subject, Double> scores = buildForTotal(800);
        ExamResult ex = new ExamResult(WeekCalendar.getTotalWeeks(), scores, 700.0, "B");
        p.setLatestExamResult(ex);
        p.setTotalScore(ex.getTotalScore());

        GameEngine r = SnapshotService.restore(SnapshotService.capture(ge));
        ExamResult re = r.getPlayer().getLatestExamResult();
        if (re == null) throw new AssertionError("latest ExamResult 丢失");
        if (re.getExamWeek() != WeekCalendar.getTotalWeeks()) throw new AssertionError("examWeek 不一致");
        if (Math.abs(re.getExpectedTotal() - 700.0) > 1e-6) throw new AssertionError("expectedTotal 不一致");
        if (!"B".equals(re.getDifficultyLabel())) throw new AssertionError("difficultyLabel 不一致");
        if (Math.abs(re.getTotalScore() - ex.getTotalScore()) > 1e-6) throw new AssertionError("totalScore 不一致");
    }

    private static void t5WeekPlans() {
        GameEngine ge = new GameEngine();
        // 先推进到 Week3，确保 1..3 的 PlayerWeekPlan 均存在
        while (ge.getCurrentWeek() < 3) ge.advance(0.0);
        PlayerWeekPlanState w2 = ge.getGameState().getWeekPlan(2);
        PlayerWeekPlanState w3 = ge.getGameState().getWeekPlan(3);
        w2.setStudyChoice(0, 0, "数学");
        w3.setStudyChoice(1, 1, "英语");

        GameEngine r = SnapshotService.restore(SnapshotService.capture(ge));
        PlayerWeekPlanState r2 = r.getGameState().getWeekPlan(2);
        PlayerWeekPlanState r3 = r.getGameState().getWeekPlan(3);
        if (r2 == null || !"数学".equals(r2.getStudyChoice(0, 0)))
            throw new AssertionError("week2 plan 未恢复 studyChoice");
        if (r3 == null || !"英语".equals(r3.getStudyChoice(1, 1)))
            throw new AssertionError("week3 plan 未恢复 studyChoice");
        if (r2 == r3) throw new AssertionError("周计划不应都指向同一对象");
        // 历史 plan 仍可按 getWeekPlan 访问，且不等于 current pointer 语义错位
        if (r.getGameState().getWeekPlan(2) != r2) throw new AssertionError("week2 plan 访问应稳定");
    }

    private static void t6EffectDuration() {
        GameEngine ge = new GameEngine();
        Student p = ge.getPlayer();
        p.addEffect(EffectModifier.lasting("le", EffectType.LEARNING_EFFICIENCY, 0.1, 2));
        p.setEffectContainer(p.getEffectContainer().tickDown()); // remaining=1

        GameEngine r = SnapshotService.restore(SnapshotService.capture(ge));
        List<deviation.gameplay.effect.EffectModifier> effs = r.getPlayer().getEffectContainer().getActiveEffects();
        if (effs.size() != 1) throw new AssertionError("effect 丢失: size=" + effs.size());
        if (effs.get(0).getDuration() != 1)
            throw new AssertionError("remaining duration 应=1，实际=" + effs.get(0).getDuration());
        // 继续消费一周应过期
        r.getPlayer().setEffectContainer(r.getPlayer().getEffectContainer().tickDown());
        if (!r.getPlayer().getEffectContainer().isEmpty())
            throw new AssertionError("duration=1 消费一周后应过期");
    }

    private static void t7Mobility() {
        GameEngine ge = new GameEngine();
        Student p = ge.getPlayer();
        p.setTier(StudentTier.MID);
        // 两次强 UP 证据，alwaysRoll → MID→MID_HIGH
        feedMobility(ge.getGameState().getAllStudents(), p, 800, 500);
        feedMobility(ge.getGameState().getAllStudents(), p, 810, 500);
        if (EffectiveTierResolver.resolve(p) != StudentTier.MID_HIGH)
            throw new AssertionError("应已跃迁 MID_HIGH，实际=" + EffectiveTierResolver.resolve(p));

        GameEngine r = SnapshotService.restore(SnapshotService.capture(ge));
        Student rp = r.getPlayer();
        if (EffectiveTierResolver.resolve(rp) != StudentTier.MID_HIGH)
            throw new AssertionError("Mobility active 状态 load 后丢失: " + EffectiveTierResolver.resolve(rp));
    }

    private static void t8EventOnceOnly() {
        // EventEngine 级 once-only 持久化（SnapshotService 走同一 export/import）
        List<Event> pool = new ArrayList<>();
        Event once = new Event("once_x", "once_x", "d", Event.EventType.NORMAL, Event.Category.ACADEMIC_PRESSURE);
        once.setOnceOnly(true);
        pool.add(once);
        Random rng = new Random() {
            @Override public double nextDouble() { return 0.05; } // roll NORMAL
            @Override public int nextInt(int b) { return 0; }
        };
        EventEngine a = new EventEngine(rng, pool);
        if (a.tryTriggerEvent() == null) throw new AssertionError("首次应触发 once-only");

        GameSnapshot.EventStateSnapshot es = a.exportState(new ArrayList<>());

        EventEngine b = new EventEngine(rng, pool);
        b.importState(es, new ArrayList<>());
        if (b.tryTriggerEvent() != null)
            throw new AssertionError("once-only event 在 save/load 后不应再次触发");
    }

    private static void t9EventDelayed() {
        Student s = new Student("S", true);
        EventEngine a = new EventEngine(new Random(9));
        a.scheduleFuture(2, EventEngine.FutureActionType.CONFIDENCE, 2.0, s);
        a.advanceWeek();                // remaining 2→1
        GameSnapshot.EventStateSnapshot es = a.exportState(List.of(s));

        int[] fired = {0};
        EventEngine b = new EventEngine(new Random(10));
        b.importState(es, List.of(s));
        // 因为 import 重建的是 DTO future（target=s），成熟时对 s 加 confidence
        b.advanceWeek();                // remaining 1→0 → 执行
        double after = s.getConfidence();
        if (Math.abs(after - (50 + 2.0)) > 1e-9) {
            throw new AssertionError("delayed action 应在 load 后执行一次，confidence=" + after);
        }
        // 已移除，不再执行
        b.advanceWeek();
        if (Math.abs(s.getConfidence() - (50 + 2.0)) > 1e-9)
            throw new AssertionError("delayed action 不应重复执行");
    }

    private static void t10RuleBaseState() {
        GameEngine ge = new GameEngine();
        var bs = ge.getRuleEngine().getStateEvolutionEngine().getBaseState();
        bs.setConfidence(33); bs.setFatigue(7); bs.setEmotion(0.4); bs.setRisk(-2);
        GameEngine r = SnapshotService.restore(SnapshotService.capture(ge));
        var rbs = r.getRuleEngine().getStateEvolutionEngine().getBaseState();
        assertEq(rbs.getConfidence(), 33, "rule.confidence");
        assertEq(rbs.getFatigue(), 7, "rule.fatigue");
        assertEq(rbs.getEmotion(), 0.4, "rule.emotion");
        assertEq(rbs.getRisk(), -2, "rule.risk");
    }

    private static void t11DefensiveCopy() {
        GameEngine ge = new GameEngine();
        Student p = ge.getPlayer();
        p.setTotalScore(600);
        double masteryBefore = p.getSubjectState(Subject.MATH).getMastery();
        GameSnapshot s = SnapshotService.capture(ge);
        // 修改 live
        p.setTotalScore(999);
        p.getSubjectState(Subject.MATH).setMastery(99);
        GameEngine r = SnapshotService.restore(s);
        if (Math.abs(r.getPlayer().getTotalScore() - 600) > 1e-9)
            throw new AssertionError("live mutation 不应反向改 snapshot，restored total=" + r.getPlayer().getTotalScore());
        if (Math.abs(r.getPlayer().getSubjectState(Subject.MATH).getMastery() - masteryBefore) > 1e-9)
            throw new AssertionError("live mutation 不应反向改 snapshot，restored mastery="
                + r.getPlayer().getSubjectState(Subject.MATH).getMastery() + " (before=" + masteryBefore + ")");
    }

    private static void t12IllegalSchema() {
        GameSnapshot bad = new GameSnapshot(999, 1, false, 0, List.of(),
            Map.of(), List.of(),
            new GameSnapshot.MobilityStateSnapshot(List.of()),
            new GameSnapshot.EventStateSnapshot(List.of(), 0, 0, List.of()),
            new GameSnapshot.RuleStateSnapshot(0,0,0,0),
            new GameSnapshot.ResearchSnapshot(Map.of(), Map.of()));
        boolean threw = false;
        try { SnapshotService.restore(bad); } catch (IllegalArgumentException e) { threw = true; }
        if (!threw) throw new AssertionError("非法 schema 应被拒绝");
    }

    private static void t13SaveLoadContinue() {
        GameEngine ge = new GameEngine();
        while (ge.getCurrentWeek() < 8) ge.advance(0.0);
        GameSnapshot s = SnapshotService.capture(ge);
        GameEngine r = SnapshotService.restore(s);
        if (r.getCurrentWeek() != 8) throw new AssertionError("restore 后应停留在 Week8，实际=" + r.getCurrentWeek());
        while (r.getCurrentWeek() < 12 && !r.getGameState().isTermCompleted()) r.advance(0.0);
        if (r.getCurrentWeek() != 12) throw new AssertionError("继续推进应到 Week12，实际=" + r.getCurrentWeek());
        if (r.getGameState().getWeekPlan(12) == null)
            throw new AssertionError("恢复后继续推进缺 Week12 学周计划");
        if (r.getGameState().getCurrentWeekPlan() == null)
            throw new AssertionError("恢复后缺当前周计划");
    }

    private static void t14TermCompleted() {
        GameEngine ge = new GameEngine();
        int guard = 0;
        while (!ge.getGameState().isTermCompleted() && guard < 30) { ge.advance(0.0); guard++; }
        GameSnapshot s = SnapshotService.capture(ge);
        GameEngine r = SnapshotService.restore(s);
        if (!r.getGameState().isTermCompleted()) throw new AssertionError("termCompleted 未恢复");
        if (r.getCurrentWeek() != WeekCalendar.getTotalWeeks()) throw new AssertionError("currentWeek 应为 totalWeeks");
        EndingEngine.EndingResult ending = EndingEngine.calculateEnding(r.getGameState());
        if (ending == null || ending.type == null) throw new AssertionError("Ending 无法计算");
    }

    // ==================== Research Snapshot（Test 15-23） ====================

    private static void t15ObservationRoundTrip() {
        GameEngine ge = new GameEngine();
        GrowthNode node = firstUnlockedObservableNode(ge);
        // 设置真实 runtime：unlocked（进度>0）/progress/completed
        node.restoreProgress(node.getRequiredWeeks()); // 恰好满进度 → completed
        Map<String, Integer> before = ge.getObservationTreeEngine().exportResearchProgress();

        GameEngine r = SnapshotService.restore(SnapshotService.capture(ge));
        Map<String, Integer> after = r.getObservationTreeEngine().exportResearchProgress();
        if (!before.equals(after)) {
            throw new AssertionError("Observation progress 不一致: before=" + before + " after=" + after);
        }
        GrowthNode rn = r.getObservationTreeEngine().getNode(node.getId());
        if (rn == null) throw new AssertionError("restore 后 observation node 丢失: " + node.getId());
        if (rn.getProgressWeeks() != node.getRequiredWeeks()) throw new AssertionError("progress 不一致");
        if (!rn.isCompleted()) throw new AssertionError("completed 未恢复");
        if (!rn.isUnlocked(rn == null ? Map.of() : r.getObservationTreeEngine().getAllNodes()))
            throw new AssertionError("unlocked 未恢复");
    }

    private static void t16MethodRoundTrip() {
        GameEngine ge = new GameEngine();
        MethodTreeEngine mt = ge.getMethodTreeEngine();
        for (GrowthNode gn : mt.getAllNodes().values()) {
            gn.restoreProgress(gn.getRequiredWeeks()); // 满进度 → completed
            break;
        }
        Map<String, Integer> before = mt.exportResearchProgress();
        GameEngine r = SnapshotService.restore(SnapshotService.capture(ge));
        Map<String, Integer> after = r.getMethodTreeEngine().exportResearchProgress();
        if (!before.equals(after)) throw new AssertionError("Method progress 不一致: " + before + " vs " + after);
        // 只要任一方法节点被推进过，其 progress/completed 必须一致
        if (!before.isEmpty()) {
            String anyId = before.keySet().iterator().next();
            GrowthNode rn = r.getMethodTreeEngine().getNode(anyId);
            if (rn == null || rn.getProgressWeeks() != before.get(anyId)) throw new AssertionError("method progress 未恢复");
        }
    }

    private static void t17ResearchDerived() {
        GameEngine ge = new GameEngine();
        ObservationTreeEngine ot = ge.getObservationTreeEngine();
        // 选一个带 unlockedFeatures / modifiers 的正式节点
        GrowthNode sel = null;
        for (GrowthNode gn : ot.getAllNodes().values()) {
            if (!gn.getUnlockedFeatures().isEmpty() || !gn.getModifiers().isEmpty()) { sel = gn; break; }
        }
        if (sel == null) throw new AssertionError("observation 树无含 feature/modifier 的节点");
        sel.restoreProgress(sel.getRequiredWeeks()); // 完成影响 feature/modifier

        String feature = sel.getUnlockedFeatures().isEmpty() ? null : sel.getUnlockedFeatures().get(0);
        String modKey = sel.getModifiers().isEmpty() ? null : sel.getModifiers().keySet().iterator().next();
        double modValue = sel.getModifier(modKey == null ? "" : modKey);

        GameEngine r = SnapshotService.restore(SnapshotService.capture(ge));
        GrowthNode rs = r.getObservationTreeEngine().getNode(sel.getId());
        if (feature != null && !rs.getUnlockedFeatures().contains(feature))
            throw new AssertionError("derived feature 丢失: " + feature);
        if (modKey != null && Math.abs(rs.getModifier(modKey) - modValue) > 1e-9)
            throw new AssertionError("derived modifier 不一致: " + modKey);
        if (!rs.isCompleted()) throw new AssertionError("completed 丢失");
    }

    private static void t18NoRewardDouble() {
        GameEngine ge = new GameEngine();
        GrowthNode sel = firstUnlockedObservableNode(ge);
        // 完成一次：进度恰好加满（restore 若错误地再次 addProgress 会 > requiredWeeks）
        sel.restoreProgress(sel.getRequiredWeeks());
        int saved = sel.getProgressWeeks();

        GameEngine r = SnapshotService.restore(SnapshotService.capture(ge));
        GrowthNode rs = r.getObservationTreeEngine().getNode(sel.getId());
        if (rs.getProgressWeeks() != saved) {
            throw new AssertionError("restore 不应重复叠加 progress：saved=" + saved
                + " after=" + rs.getProgressWeeks());
        }
        if (rs.getProgressWeeks() > rs.getRequiredWeeks())
            throw new AssertionError("进度超过 requiredWeeks，存在重复 completed");
    }

    private static void t19NoRuleUiEventOnRestore() {
        GameEngine ge = new GameEngine();
        // 制造完成的 research 节点（save 前 reward 只计一次）
        ObservationTreeEngine ot = ge.getObservationTreeEngine();
        for (GrowthNode gn : ot.getAllNodes().values()) {
            if (!gn.isUnlocked(ot.getAllNodes())) continue;
            if (!gn.getUnlockedFeatures().isEmpty() || !gn.getModifiers().isEmpty()) {
                gn.restoreProgress(gn.getRequiredWeeks());
                break;
            }
        }
        // RuleEngine pending ActionEvent 在 save 前确认无残留；restore 后也必须为 0
        int beforePending = ge.getRuleEngine().getActionEvents().size();
        GameEngine r = SnapshotService.restore(SnapshotService.capture(ge));
        if (r.getRuleEngine().getActionEvents().size() != 0) {
            throw new AssertionError("restore 后应无 pending Rule ActionEvent，实际="
                + r.getRuleEngine().getActionEvents().size());
        }
        if (beforePending != 0) throw new AssertionError("save 前 pending 应已清空，实际=" + beforePending);
    }

    private static void t20ResearchDefensiveCopy() {
        GameEngine ge = new GameEngine();
        GrowthNode node = firstUnlockedObservableNode(ge);
        node.restoreProgress(1);
        GameSnapshot s = SnapshotService.capture(ge);
        int savedProgress = s.getResearch().getObservation().get(node.getId());
        // capture 后修改 live
        node.restoreProgress(node.getRequiredWeeks());
        GameEngine r = SnapshotService.restore(s);
        int restoredProgress = r.getObservationTreeEngine().getNode(node.getId()).getProgressWeeks();
        if (restoredProgress != savedProgress)
            throw new AssertionError("live 修改不应反向改 snapshot：saved=" + savedProgress + " restored=" + restoredProgress);
    }

    private static void t21UnknownResearchNode() {
        GameEngine ge = new GameEngine();
        GameSnapshot s = SnapshotService.capture(ge);
        Map<String, Integer> obs = new HashMap<>(s.getResearch().getObservation());
        obs.put("__UNKNOWN_NODE__", 1);
        GameSnapshot bad = copyWithResearch(s,
            new GameSnapshot.ResearchSnapshot(obs, s.getResearch().getMethod()));
        boolean threw = false;
        try { SnapshotService.restore(bad); } catch (IllegalArgumentException e) { threw = true; }
        if (!threw) throw new AssertionError("unknown research node 应被拒绝");
    }

    private static void t22SchemaV1V999() {
        GameEngine ge = new GameEngine();
        GameSnapshot v2 = SnapshotService.capture(ge);
        // v999 明确拒绝（非法/过高版本 → IllegalArgumentException；绝不 NPE）
        GameSnapshot v999 = copyWithSchema(v2, 999);
        boolean threw999 = false;
        try { SnapshotService.restore(v999); } catch (RuntimeException e) { threw999 = true; }
        if (!threw999) throw new AssertionError("v999 应被明确拒绝");
        // v1 明确 unsupported（过旧 → 专用 UnsupportedSnapshotVersionException）
        GameSnapshot v1 = copyWithSchema(v2, SnapshotConfig.FIRST_SUPPORTED_SCHEMA_VERSION - 1);
        boolean threwV1 = false;
        try { SnapshotService.restore(v1); } catch (UnsupportedSnapshotVersionException e) { threwV1 = true; }
        if (!threwV1) throw new AssertionError("v1 应抛 UnsupportedSnapshotVersionException");
    }

    private static void t23NoRunnableFutureProduction() {
        GameEngine ge = new GameEngine();
        Student target = ge.getPlayer();
        // 生产唯一路径是 DTO future —— 全部可持久化，capture 必须成功且不丢
        ge.getEventEngine().scheduleFuture(3, EventEngine.FutureActionType.CONFIDENCE, 2.0, target);
        GameEngine r = SnapshotService.restore(SnapshotService.capture(ge));
        if (r.getEventEngine().getPendingFutureCount() != 1)
            throw new AssertionError("DTO future 应被持久化还原，count=" + r.getEventEngine().getPendingFutureCount());
        // 旧 Runnable 生产路径被禁：调用即失败，不再可能产生"capture 后静默 skip"
        boolean threw = false;
        try { r.getEventEngine().scheduleFuture(1, (Runnable) null); }
        catch (UnsupportedOperationException e) { threw = true; }
        if (!threw) throw new AssertionError("Runnable 生产路径应被明确禁止");
    }

    private static GameSnapshot copyWithResearch(GameSnapshot s, GameSnapshot.ResearchSnapshot research) {
        return new GameSnapshot(s.getSchemaVersion(), s.getCurrentWeek(), s.isTermCompleted(),
            s.getPlayerIndex(), s.getStudents(), s.getWeekPlans(), s.getTimetableWeeks(),
            s.getMobility(), s.getEventState(), s.getRuleState(), research);
    }

    private static GameSnapshot copyWithSchema(GameSnapshot s, int schema) {
        return new GameSnapshot(schema, s.getCurrentWeek(), s.isTermCompleted(),
            s.getPlayerIndex(), s.getStudents(), s.getWeekPlans(), s.getTimetableWeeks(),
            s.getMobility(), s.getEventState(), s.getRuleState(), s.getResearch());
    }

    /** 挑选 observation 树中第一个「前置已满足即已解锁」的节点（不写死 nodeId）。 */
    private static GrowthNode firstUnlockedObservableNode(GameEngine ge) {
        ObservationTreeEngine ot = ge.getObservationTreeEngine();
        Map<String, GrowthNode> all = ot.getAllNodes();
        for (GrowthNode gn : all.values()) {
            if (gn.getPrerequisites().isEmpty() && !gn.getUnlockedFeatures().isEmpty()) {
                gn.restoreProgress(1);
                return gn;
            }
        }
        return all.isEmpty() ? null : all.values().iterator().next();
    }

    // ==================== 工具 ====================

    private static void feedMobility(List<Student> students, Student p, double total, double expected) {
        Random always = new Random() {
            @Override public double nextDouble() { return 0.0; }
        };
        Map<Student, ExamResult> m = new HashMap<>();
        m.put(p, new ExamResult(1, buildForTotal(total), expected, "C"));
        MobilityLayer.updateMobilityState(m, ExamType.MONTHLY, students, always);
    }

    private static Map<Subject, Double> buildForTotal(double total) {
        double max = ExamScoreRules.getMaxTotal();
        double r = max > 0 ? total / max : 0;
        Map<Subject, Double> m = new HashMap<>();
        for (Subject s : Subject.coreSubjects()) m.put(s, s.getMaxScore() * r);
        return m;
    }

    private static void assertEq(double a, double b, String label) {
        if (Math.abs(a - b) > 1e-6) throw new AssertionError(label + " 不一致: " + a + " vs " + b);
    }
}