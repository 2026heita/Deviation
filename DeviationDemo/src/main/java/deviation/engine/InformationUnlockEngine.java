package deviation.engine;

import deviation.data.WeekCalendar;
import deviation.model.ExamType;
import deviation.model.GameState;
import deviation.model.Student;

import java.util.ArrayList;
import java.util.List;

/**
 * 信息解锁引擎（预算制 + 渐进解锁）
 *
 * 核心原则：
 *   - 所有 NPC 开局 Phase 0
 *   - 每周最多解锁预算内的 NPC（不是全量计算）
 *   - 仅考试周触发新解锁
 *   - 未解锁 NPC 不参与任何 UI render
 *
 * 解锁规则：
 *   Week 1-3：不解锁（Phase 0）
 *   Week 4+：每次考试周解锁 1~2 个 NPC（按 realScore 排序取 topK）
 *   解锁后 phase = 1，后续随分数增长自然提升到 phase 2/3/4
 */
public final class InformationUnlockEngine {

    private static final int UNLOCK_BUDGET = 1;

    public static void initializeGameState(GameState gameState) {
        for (Object obj : gameState.getAllStudents()) {
            Student s = (Student) obj;
            if (!s.isPlayer()) {
                s.setInfoUnlockPhase(0);
                s.setNameRevealed(false);
                s.setPersonalityRevealed(false);
                s.setPredictionRevealed(false);
            }
        }
    }

    public static void processWeek(GameState gameState, int week) {
        List<Student> npcs = getNpcs(gameState);
        ExamType examType = WeekCalendar.getExamType(week);

        if (examType != ExamType.NONE && week >= 4) {
            tryUnlockWithBudget(npcs, week);
        }

        for (Student npc : npcs) {
            if (npc.getInfoUnlockPhase() <= 0) continue;

            int oldPhase = npc.getInfoUnlockPhase();
            int targetPhase = calculatePhaseFromScore(npc);

            if (targetPhase > oldPhase) {
                int newPhase = Math.min(oldPhase + 1, targetPhase);
                applyPhase(npc, newPhase);
                System.out.println("[InformationUnlockEngine] " + npc.getName()
                    + " phase=" + oldPhase + "→" + newPhase
                    + " (score=" + String.format("%.0f", npc.getTotalScore()) + ")");
            }
        }
    }

    private static int calculatePhaseFromScore(Student npc) {
        double realScore = npc.getTotalScore();
        if (realScore >= 480) return 4;
        if (realScore >= 440) return 3;
        if (realScore >= 380) return 2;
        return 1;
    }

    private static void applyPhase(Student npc, int phase) {
        npc.setInfoUnlockPhase(phase);
        npc.setNameRevealed(phase >= 1);
        npc.setPersonalityRevealed(phase >= 2);
        npc.setPredictionRevealed(phase >= 3);
    }

    private static void tryUnlockWithBudget(List<Student> npcs, int week) {
        List<Student> lockedNpcs = new ArrayList<>();
        for (Student npc : npcs) {
            if (npc.getInfoUnlockPhase() == 0) {
                lockedNpcs.add(npc);
            }
        }

        if (lockedNpcs.isEmpty()) return;

        lockedNpcs.sort((a, b) -> Double.compare(b.getTotalScore(), a.getTotalScore()));

        int toUnlock = Math.min(UNLOCK_BUDGET, lockedNpcs.size());
        for (int i = 0; i < toUnlock; i++) {
            Student npc = lockedNpcs.get(i);
            applyPhase(npc, 1);
            System.out.println("[InformationUnlockEngine] 解锁 NPC：" + npc.getName()
                + " (score=" + String.format("%.0f", npc.getTotalScore()) + ", phase=1)");
        }
    }

    private static List<Student> getNpcs(GameState gameState) {
        List<Student> npcs = new ArrayList<>();
        for (Object obj : gameState.getAllStudents()) {
            Student s = (Student) obj;
            if (!s.isPlayer()) {
                npcs.add(s);
            }
        }
        return npcs;
    }

    public static boolean canPredictNpc(Student npc) {
        if (npc.isPlayer()) return true;
        return npc.getInfoUnlockPhase() >= 2;
    }

    public static String getPredictabilityMessage(Student npc) {
        if (npc.isPlayer()) return "";
        if (canPredictNpc(npc)) return "";
        return "信息不足";
    }
}
