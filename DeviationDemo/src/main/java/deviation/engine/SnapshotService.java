package deviation.engine;

import deviation.config.SnapshotConfig;
import deviation.data.WeekCalendar;
import deviation.gameplay.effect.EffectContainer;
import deviation.gameplay.effect.EffectLayer;
import deviation.gameplay.effect.EffectModifier;
import deviation.gameplay.effect.EffectType;
import deviation.model.*;
import deviation.model.PlayerWeekPlanState;
import deviation.model.snapshot.GameSnapshot;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * SnapshotService：正式存档 capture / restore。
 *
 * 职责：
 *   capture(GameEngine) → GameSnapshot（纯 DTO，不含 Engine/Random/UI）
 *   restore(GameSnapshot) → 全新 GameEngine（重建 GameState + 导入 runtime 状态）
 *
 * 恢复后需 Context 调方持有新 GameEngine（旧 Engine 引用不复用）。
 */
public final class SnapshotService {

    private SnapshotService() {}

    // ==================== Capture ====================

    public static GameSnapshot capture(GameEngine ge) {
        GameState state = ge.getGameState();
        List<Student> students = state.getAllStudents();

        List<GameSnapshot.StudentSnapshot> studentSnaps = new java.util.ArrayList<>();
        for (Student s : students) {
            studentSnaps.add(captureStudent(s));
        }

        Map<Integer, GameSnapshot.WeekPlanSnapshot> weekPlans = new LinkedHashMap<>();
        for (int w = 1; w <= state.getCurrentWeek(); w++) {
            PlayerWeekPlanState plan = state.getWeekPlan(w);
            if (plan != null) {
                weekPlans.put(w, new GameSnapshot.WeekPlanSnapshot(
                    plan.getWeekIndex(),
                    new LinkedHashMap<>(plan.getStudyChoices()),
                    plan.getWeekendActions() != null
                        ? new LinkedHashMap<>(plan.getWeekendActions()) : new LinkedHashMap<>()));
            }
        }

        List<Integer> timetableWeeks = new java.util.ArrayList<>(state.getAllTimetables().keySet());
        java.util.Collections.sort(timetableWeeks);

        int playerIndex = 0;
        Student player = state.getPlayer();
        for (int i = 0; i < students.size(); i++) {
            if (students.get(i) == player) { playerIndex = i; break; }
        }

        GameSnapshot.MobilityStateSnapshot mobility = new GameSnapshot.MobilityStateSnapshot(
            MobilityLayer.exportState(students));
        GameSnapshot.EventStateSnapshot eventState = ge.getEventEngine().exportState(students);
        GameSnapshot.RuleStateSnapshot ruleState = ge.getRuleEngine().exportRuleState();
        GameSnapshot.ResearchSnapshot research = new GameSnapshot.ResearchSnapshot(
            ge.getObservationTreeEngine().exportResearchProgress(),
            ge.getMethodTreeEngine().exportResearchProgress());

        return new GameSnapshot(
            SnapshotConfig.SAVE_SCHEMA_VERSION,
            state.getCurrentWeek(),
            state.isTermCompleted(),
            playerIndex,
            studentSnaps,
            weekPlans,
            timetableWeeks,
            mobility,
            eventState,
            ruleState,
            research);
    }

    private static GameSnapshot.StudentSnapshot captureStudent(Student s) {
        Map<String, GameSnapshot.SubjectStateSnapshot> subjects = new LinkedHashMap<>();
        for (Subject sub : Subject.values()) {
            SubjectState st = s.getSubjectState(sub);
            subjects.put(sub.name(), new GameSnapshot.SubjectStateSnapshot(
                st.getMastery(), st.getProficiency(), st.getForgetting(),
                st.getConfidence(), st.getTrend(), st.getLastScore(), st.getCurrentScore()));
        }

        ExamProfile profile = s.getExamProfile();
        GameSnapshot.ExamProfileSnapshot profileSnap = null;
        if (profile != null) {
            Map<String, Double> ability = new LinkedHashMap<>();
            Map<String, Double> bias = new LinkedHashMap<>();
            for (Subject sub : Subject.values()) {
                ability.put(sub.name(), profile.getAbility(sub));
                bias.put(sub.name(), profile.getBias(sub));
            }
            profileSnap = new GameSnapshot.ExamProfileSnapshot(ability, profile.getConsistency(), bias);
        }

        Map<String, GameSnapshot.AcademicBaselineSnapshot> baselines = new LinkedHashMap<>();
        for (Subject sub : Subject.values()) {
            AcademicBaseline bl = s.getAcademicBaseline(sub);
            if (bl != null) {
                baselines.put(sub.name(), new GameSnapshot.AcademicBaselineSnapshot(
                    bl.getMastery(), bl.getProficiency(), bl.getConfidence(),
                    bl.getForgetting(), bl.getTrend()));
            }
        }

        ExamResult latest = s.getLatestExamResult();
        GameSnapshot.ExamResultSnapshot examSnap = null;
        if (latest != null) {
            Map<String, Double> scores = new LinkedHashMap<>();
            for (Subject sub : Subject.values()) {
                scores.put(sub.name(), latest.getSubjectScore(sub));
            }
            examSnap = new GameSnapshot.ExamResultSnapshot(
                latest.getExamWeek(), scores, latest.getExpectedTotal(), latest.getDifficultyLabel());
        }

        List<GameSnapshot.EffectSnapshot> effects = new java.util.ArrayList<>();
        if (s.getEffectContainer() != null) {
            for (EffectModifier m : s.getEffectContainer().getActiveEffects()) {
                effects.add(new GameSnapshot.EffectSnapshot(
                    m.getSourceId(), m.getEffectType().name(), m.getValue(), m.getDuration(),
                    m.isStackable(), m.getSourceCategory(), m.getLayer().name(), m.getReasonId()));
            }
        }

        return new GameSnapshot.StudentSnapshot(
            s.getName(), s.isPlayer(),
            s.getNpcProfile() != null ? s.getNpcProfile().name() : null,
            s.getTier() != null ? s.getTier().name() : null,
            s.getTotalScore(), s.getLastTotalScore(),
            s.getClassRank(), s.getLastClassRank(),
            s.getSchoolRank(), s.getLastSchoolRank(),
            s.getFatigue(), s.getEmotion(), s.getConfidence(), s.getSelfConsistency(),
            subjects, profileSnap, baselines, examSnap, effects);
    }

    // ==================== Restore ====================

    public static GameEngine restore(GameSnapshot snap) {
        validate(snap);

        List<Student> restored = new java.util.ArrayList<>();
        for (GameSnapshot.StudentSnapshot ss : snap.getStudents()) {
            restored.add(restoreStudent(ss));
        }
        Student player = restored.get(snap.getPlayerIndex());

        GameState state = new GameState();
        StateMutationGuard.beginMutation();
        try {
            state.setPlayer(player);
            for (Student s : restored) {
                state.addStudent(s);
            }
            state.setCurrentWeek(snap.getCurrentWeek());
            // 恢复历史周计划（按周升序，最后写入的为当前周计划；历史仍可按 getWeekPlan 访问）
            Map<Integer, PlayerWeekPlanState> plans = new LinkedHashMap<>();
            for (Map.Entry<Integer, GameSnapshot.WeekPlanSnapshot> e : snap.getWeekPlans().entrySet()) {
                PlayerWeekPlanState plan = new PlayerWeekPlanState(e.getKey());
                for (Map.Entry<String, String> sc : e.getValue().getStudyChoices().entrySet()) {
                    plan.getStudyChoices().put(sc.getKey(), sc.getValue());
                }
                for (Map.Entry<String, String> wa : e.getValue().getWeekendActions().entrySet()) {
                    int dash = wa.getKey().indexOf('-');
                    if (dash <= 0) continue;
                    int dayIndex = Integer.parseInt(wa.getKey().substring(0, dash));
                    String period = wa.getKey().substring(dash + 1);
                    plan.setWeekendAction(dayIndex, period, wa.getValue());
                }
                plans.put(e.getKey(), plan);
                if (e.getKey() <= snap.getCurrentWeek()) {
                    state.setCurrentWeekPlan(plan);
                }
            }
            // 当前周之前的历史 plan 也放入 weekPlanHistory（setCurrentWeekPlan 已写入，未覆盖的补写）
            for (Map.Entry<Integer, PlayerWeekPlanState> e : plans.entrySet()) {
                if (state.getWeekPlan(e.getKey()) == null) {
                    state.setCurrentWeekPlan(e.getValue());
                }
            }
            if (snap.isTermCompleted()) {
                state.markTermCompleted();
            }
        } finally {
            StateMutationGuard.endMutation();
        }

        GameEngine ge = new GameEngine(state);
        MobilityLayer.importState(state.getAllStudents(), snap.getMobility().getRecords());
        ge.getEventEngine().importState(snap.getEventState(), state.getAllStudents());
        ge.getRuleEngine().importRuleState(snap.getRuleState());

        // Research runtime：引擎 tree 已初始化后导入（直接还原进度，不触发 unlock/complete/事件）
        ge.getObservationTreeEngine().importResearchProgress(snap.getResearch().getObservation());
        ge.getMethodTreeEngine().importResearchProgress(snap.getResearch().getMethod());

        validateRestoredEngine(ge, snap);
        return ge;
    }

    /** 恢复后立即做内部不变量校验（不等继续推进才 NPE）。 */
    private static void validateRestoredEngine(GameEngine ge, GameSnapshot snap) {
        GameState s = ge.getGameState();
        if (s.getCurrentWeek() != snap.getCurrentWeek()) {
            throw new IllegalStateException("verify(currentWeek) 不一致");
        }
        if (s.isTermCompleted() != snap.isTermCompleted()) {
            throw new IllegalStateException("verify(termCompleted) 不一致");
        }
        Student player = s.getPlayer();
        if (player == null) throw new IllegalStateException("verify(player) 为 null");
        if (player.getLatestExamResult() != null
            && Math.abs(player.getTotalScore() - player.getLatestExamResult().getTotalScore()) > 1e-6) {
            throw new IllegalStateException("verify(totalScore/ExamResult) 不一致");
        }
        // Mobility student mapping：每个 record 的 index 必须在 population 内
        for (GameSnapshot.MobilityRecordSnapshot rec : snap.getMobility().getRecords()) {
            if (rec.getStudentIndex() < 0 || rec.getStudentIndex() >= s.getAllStudents().size()) {
                throw new IllegalStateException("verify(Mobility studentIndex) 越界: " + rec.getStudentIndex());
            }
        }
        // Effect duration >= 0；Research node 全部存在于当前定义（unknown 已在 import 抛异常）
        for (GameSnapshot.StudentSnapshot ss : snap.getStudents()) {
            for (GameSnapshot.EffectSnapshot ef : ss.getEffects()) {
                if (ef.getDuration() < 0) throw new IllegalStateException("verify(Effect duration<0)");
            }
        }
    }

    private static Student restoreStudent(GameSnapshot.StudentSnapshot ss) {
        Student s;
        if (ss.isPlayer() || ss.getNpcProfile() == null) {
            s = new Student(ss.getName(), ss.isPlayer());
        } else {
            s = new Student(ss.getName(), false, NpcProfile.valueOf(ss.getNpcProfile()));
        }

        if (ss.getTier() != null) s.setTier(StudentTier.valueOf(ss.getTier()));
        s.setTotalScore(ss.getTotalScore());
        s.setLastTotalScore(ss.getLastTotalScore());
        s.setClassRank(ss.getClassRank());
        s.setLastClassRank(ss.getLastClassRank());
        s.setSchoolRank(ss.getSchoolRank());
        s.setLastSchoolRank(ss.getLastSchoolRank());
        s.setFatigue(ss.getFatigue());
        s.setEmotion(ss.getEmotion());
        s.setConfidence(ss.getConfidence());
        s.setSelfConsistency(ss.getSelfConsistency());

        // SubjectState
        for (Subject sub : Subject.values()) {
            GameSnapshot.SubjectStateSnapshot subSnap = ss.getSubjects().get(sub.name());
            if (subSnap == null) continue;
            SubjectState st = s.getSubjectState(sub);
            st.setMastery(subSnap.getMastery());
            st.setProficiency(subSnap.getProficiency());
            st.setForgetting(subSnap.getForgetting());
            st.setConfidence(subSnap.getConfidence());
            st.setTrend(subSnap.getTrend());
            st.setLastScore(subSnap.getLastScore());
            st.setCurrentScore(subSnap.getCurrentScore());
        }

        // ExamProfile
        if (ss.getExamProfile() != null) {
            GameSnapshot.ExamProfileSnapshot ep = ss.getExamProfile();
            EnumMap<Subject, Double> ability = new EnumMap<>(Subject.class);
            EnumMap<Subject, Double> bias = new EnumMap<>(Subject.class);
            for (Subject sub : Subject.values()) {
                ability.put(sub, ep.getAbilityVector().getOrDefault(sub.name(), 50.0));
                bias.put(sub, ep.getBiasProfile().getOrDefault(sub.name(), 0.0));
            }
            s.setExamProfile(new ExamProfile(ability, ep.getConsistency(), bias));
        }

        // AcademicBaseline（关键不变量）
        EnumMap<Subject, AcademicBaseline> baselines = new EnumMap<>(Subject.class);
        for (Subject sub : Subject.values()) {
            GameSnapshot.AcademicBaselineSnapshot bl = ss.getBaselines().get(sub.name());
            if (bl != null) {
                baselines.put(sub, new AcademicBaseline(
                    bl.getMastery(), bl.getProficiency(), bl.getConfidence(),
                    bl.getForgetting(), bl.getTrend()));
            }
        }
        s.restoreAcademicBaselines(baselines);

        // latest ExamResult
        if (ss.getLatestExam() != null) {
            GameSnapshot.ExamResultSnapshot ex = ss.getLatestExam();
            Map<Subject, Double> scores = new EnumMap<>(Subject.class);
            for (Subject sub : Subject.values()) {
                scores.put(sub, ex.getSubjectScores().getOrDefault(sub.name(), 0.0));
            }
            s.setLatestExamResult(new ExamResult(ex.getExamWeek(), scores, ex.getExpectedTotal(), ex.getDifficultyLabel()));
        }

        // Effects
        EffectContainer container = new EffectContainer();
        for (GameSnapshot.EffectSnapshot ef : ss.getEffects()) {
            container = container.addEffect(new EffectModifier(
                ef.getSourceId(),
                EffectType.valueOf(ef.getEffectType()),
                ef.getValue(),
                ef.getDuration(),
                ef.isStackable(),
                ef.getSourceCategory(),
                EffectLayer.valueOf(ef.getLayer()),
                ef.getReasonId()));
        }
        s.setEffectContainer(container);

        return s;
    }

    // ==================== Validation ====================

    private static void validate(GameSnapshot snap) {
        if (snap == null) throw new IllegalArgumentException("GameSnapshot 为 null");
        int v = snap.getSchemaVersion();
        // 版本入口：为将来 migration 预留 switch
        switch (v) {
            case SnapshotConfig.SAVE_SCHEMA_VERSION:
                break; // 当前支持版本
            case 1:
                throw new UnsupportedSnapshotVersionException(
                    "Snapshot v1 不再支持（当前仅支持 v" + SnapshotConfig.SAVE_SCHEMA_VERSION + "）");
            default:
                if (v < SnapshotConfig.FIRST_SUPPORTED_SCHEMA_VERSION) {
                    throw new UnsupportedSnapshotVersionException("Snapshot 版本过旧不支持: v" + v);
                }
                throw new IllegalArgumentException("不支持的 schemaVersion=" + v
                    + "（当前支持最高 v" + SnapshotConfig.SAVE_SCHEMA_VERSION + "）");
        }
        int totalWeeks = WeekCalendar.getTotalWeeks();
        if (snap.getCurrentWeek() < 1 || snap.getCurrentWeek() > totalWeeks) {
            throw new IllegalArgumentException("currentWeek 非法: " + snap.getCurrentWeek());
        }
        if (snap.isTermCompleted() && snap.getCurrentWeek() != totalWeeks) {
            throw new IllegalArgumentException("termCompleted 与 currentWeek 不一致: " + snap.getCurrentWeek());
        }
        if (snap.getStudents() == null || snap.getStudents().isEmpty()) {
            throw new IllegalArgumentException("student population 为空");
        }
        if (snap.getPlayerIndex() < 0 || snap.getPlayerIndex() >= snap.getStudents().size()) {
            throw new IllegalArgumentException("playerIndex 非法: " + snap.getPlayerIndex());
        }
        for (GameSnapshot.StudentSnapshot ss : snap.getStudents()) {
            for (GameSnapshot.EffectSnapshot ef : ss.getEffects()) {
                if (ef.getDuration() < 0) {
                    throw new IllegalArgumentException("Effect duration 非法 (<0): " + ef.getEffectType());
                }
            }
        }
    }
}