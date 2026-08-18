package deviation.data;

import deviation.engine.RandomChannel;
import deviation.engine.SimulationRandomContext;
import deviation.model.*;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Random;

public class DemoDataFactory {

    public static GameState createInitialGameState() {
        // 自动生成局级 seed，转走 seeded 入口（保留旧入口兼容 UI）。
        return createInitialGameState(new Random().nextLong());
    }

    public static GameState createInitialGameState(long seed) {
        SimulationRandomContext ctx = new SimulationRandomContext(seed);
        Random init = ctx.get(RandomChannel.INITIALIZATION);

        GameState state = new GameState();

        // Create player with baseline scores
        Student player = new Student("沈砚", true);
        System.out.println("[PLAYER_CREATE] name=" + player.getName() + " identityHash=" + System.identityHashCode(player));

        // 给玩家初始科目分数（类似 NPC 的 initByProfile）
        EnumMap<Subject, Double> ability = new EnumMap<>(Subject.class);
        EnumMap<Subject, Double> bias = new EnumMap<>(Subject.class);
        for (Subject s : Subject.coreSubjects()) {
            ability.put(s, 48 + (init.nextDouble() * 10));
            bias.put(s, 0.0);
        }
        player.setExamProfile(new ExamProfile(ability, 0.5, bias));
        player.setTier(StudentTier.forPlayer());

        for (Subject s : Subject.values()) {
            SubjectState ss = player.getSubjectState(s);
            // 玩家初始值：中等偏上水平
            ss.setMastery(45);
            ss.setProficiency(40);
            ss.setConfidence(50);
            ss.setForgetting(20);
            ss.setTrend(0);
            // 计算初始 currentScore
            double baseScore = ss.getMastery() * 0.55
                    + ss.getProficiency() * 0.30
                    + ss.getConfidence() * 0.10
                    + ss.getTrend() * 0.05
                    - ss.getForgetting() * 0.18;
            ss.setCurrentScore(baseScore);
        }

        // 捕获学业基线快照（用于 effectiveAbility 计算）
        player.captureAcademicBaseline();

        player.calculateTotalScore();
        System.out.println("[PLAYER_INIT] realScore=" + player.getTotalScore() + " identityHash=" + System.identityHashCode(player));
        state.setPlayer(player);
        state.setViewMode(ViewMode.NORMAL);
        state.addStudent(player);

        List npcs = createNpcs(init);
        for (Object obj : npcs) {
            Student npc = (Student) obj;
            state.addStudent(npc);
        }

        return state;
    }

    private static List createNpcs(Random init) {
        List npcs = new ArrayList();

        npcs.add(new Student("林越", false, NpcProfile.EXTREME_PERFORMER, init));
        npcs.add(new Student("陈静", false, NpcProfile.STEADY_MANAGER, init));
        npcs.add(new Student("王锐", false, NpcProfile.INFO_HUNTER, init));
        npcs.add(new Student("张亦衡", false, NpcProfile.PHYSICS_TALENT, init));
        npcs.add(new Student("林书仪", false, NpcProfile.HISTORY_LATE_BLOOMER, init));
        npcs.add(new Student("刘承泽", false, NpcProfile.HIGH_PRESSURE_SPRINTER, init));
        npcs.add(new Student("孙予安", false, NpcProfile.HIDDEN_WORKER, init));
        npcs.add(new Student("赵明朗", false, NpcProfile.SLACKER_SWING, init));
        npcs.add(new Student("钱若楠", false, NpcProfile.FAMILY_PRESSURE, init));
        npcs.add(new Student("王景行", false, NpcProfile.LATE_RISER, init));

        return npcs;
    }
}
