package deviation.engine;

import deviation.model.*;
import java.util.List;
import java.util.Random;
import java.util.ArrayList;

public class NarrativeMemoryEngine {
    private static final Random RANDOM = new Random();

    public static void checkAndRecordMemories(Student player, int week) {
        if (player == null || !player.isPlayer()) return;

        checkAcademicCrash(player, week);
        checkFirstTop1(player, week);
        checkIdentityEvents(player, week);
        checkWorldResponseEvents(player, week);
    }

    private static void checkAcademicCrash(Student player, int week) {
        double scoreChange = player.getTotalScore() - player.getLastTotalScore();
        if (scoreChange < -20 && !hasMemoryOfType(player, MemoryFragment.MemoryType.ACADEMIC_CRASH)) {
            String desc = String.format("总分大幅下降，那次打击让你记忆深刻");
            player.addMemoryFragment(new MemoryFragment(
                week, MemoryFragment.MemoryType.ACADEMIC_CRASH,
                player.getIdentity(), desc
            ));
            player.addLog("叙事记忆：考试崩盘，留下了阴影");
        }
    }

    private static void checkFirstTop1(Student player, int week) {
        if (player.getClassRank() == 1 && !hasMemoryOfType(player, MemoryFragment.MemoryType.FIRST_TOP_1)) {
            String desc = "第一次站在班级最顶端，那个感觉你永远不会忘";
            player.addMemoryFragment(new MemoryFragment(
                week, MemoryFragment.MemoryType.FIRST_TOP_1,
                player.getIdentity(), desc
            ));
            player.addLog("叙事记忆：第一次拿到班级第一！");
        }
    }

    private static void checkIdentityEvents(Student player, int week) {
        if (player.isIdentityCrisis() && player.getCrisisWeeks() == 1 &&
            !hasMemoryOfType(player, MemoryFragment.MemoryType.IDENTITY_CRISIS)) {
            String desc = "你开始怀疑自己，不知道之前的选择是否正确";
            player.addMemoryFragment(new MemoryFragment(
                week, MemoryFragment.MemoryType.IDENTITY_CRISIS,
                player.getIdentity(), desc
            ));
            player.addLog("叙事记忆：人格危机出现了");
        }

        if (!player.isIdentityCrisis() && player.getIdentityStrength() > 60 &&
            !hasMemoryOfType(player, MemoryFragment.MemoryType.IDENTITY_STABILIZED)) {
            String desc = "你终于找到了自己的节奏，内心变得坚定";
            player.addMemoryFragment(new MemoryFragment(
                week, MemoryFragment.MemoryType.IDENTITY_STABILIZED,
                player.getIdentity(), desc
            ));
            player.addLog("叙事记忆：人格稳定下来了");
        }

        if (player.getPreviousIdentity() != Identity.NONE &&
            !hasMemoryOfType(player, MemoryFragment.MemoryType.IDENTITY_CHANGED)) {
            String desc = String.format("从 %s 转变为 %s，你感觉自己长大了",
                player.getPreviousIdentity().getName(), player.getIdentity().getName());
            player.addMemoryFragment(new MemoryFragment(
                week, MemoryFragment.MemoryType.IDENTITY_CHANGED,
                player.getIdentity(), desc
            ));
            player.addLog("叙事记忆：人格重塑完成！");
        }
    }

    private static void checkWorldResponseEvents(Student player, int week) {
        if (player.getTeacherAttention() > 80 &&
            !hasMemoryOfType(player, MemoryFragment.MemoryType.TEACHER_NOTICED)) {
            String desc = "老师开始重点关注你，你感觉自己身上多了一份期待";
            player.addMemoryFragment(new MemoryFragment(
                week, MemoryFragment.MemoryType.TEACHER_NOTICED,
                player.getIdentity(), desc
            ));
            player.addLog("叙事记忆：老师开始关注你");
        }

        if (player.getClassroomReputation() < -50 &&
            !hasMemoryOfType(player, MemoryFragment.MemoryType.CLASS_REJECTION)) {
            String desc = "你感觉自己和这个班级格格不入，那种孤独很难受";
            player.addMemoryFragment(new MemoryFragment(
                week, MemoryFragment.MemoryType.CLASS_REJECTION,
                player.getIdentity(), desc
            ));
            player.addLog("叙事记忆：被班级排斥了");
        }

        if (player.getFamilyPressure() > 80 &&
            !hasMemoryOfType(player, MemoryFragment.MemoryType.FAMILY_CONFLICT)) {
            String desc = "家庭的压力让你喘不过气，你不知道能撑多久";
            player.addMemoryFragment(new MemoryFragment(
                week, MemoryFragment.MemoryType.FAMILY_CONFLICT,
                player.getIdentity(), desc
            ));
            player.addLog("叙事记忆：家庭冲突发生了");
        }
    }

    private static boolean hasMemoryOfType(Student player, MemoryFragment.MemoryType type) {
        for (MemoryFragment frag : player.getMemoryFragments()) {
            if (frag.getType() == type) return true;
        }
        return false;
    }

    public static String getPossibleMemoryEcho(Student player, ExamType examType, int week) {
        List<MemoryFragment> memories = player.getMemoryFragments();
        if (memories.isEmpty()) return null;

        List<String> possibleEchoes = new ArrayList<>();

        if (examType != ExamType.NONE && examType != ExamType.QUIZ && RANDOM.nextDouble() < 0.4) {
            for (MemoryFragment frag : memories) {
                if (frag.getType() == MemoryFragment.MemoryType.ACADEMIC_CRASH) {
                    possibleEchoes.add(String.format("记忆回响：你想起了第%d周那次失控，手开始微微颤抖", frag.getWeek()));
                }
                if (frag.getType() == MemoryFragment.MemoryType.FIRST_TOP_1) {
                    possibleEchoes.add(String.format("记忆回响：你想起了第%d周第一次拿到第一的喜悦，自信涌了上来", frag.getWeek()));
                }
            }
        }

        if (player.isIdentityCrisis() && RANDOM.nextDouble() < 0.35) {
            for (MemoryFragment frag : memories) {
                if (frag.getType() == MemoryFragment.MemoryType.IDENTITY_CRISIS) {
                    possibleEchoes.add(String.format("记忆回响：第%d周那个怀疑自己的你，现在还在那里吗？", frag.getWeek()));
                }
            }
        }

        if (player.getTeacherAttention() > 75 && RANDOM.nextDouble() < 0.25) {
            for (MemoryFragment frag : memories) {
                if (frag.getType() == MemoryFragment.MemoryType.TEACHER_NOTICED) {
                    possibleEchoes.add(String.format("记忆回响：你想起了第%d周老师期待的眼神，不能让他失望", frag.getWeek()));
                }
            }
        }

        if (player.getClassRank() < 5 && RANDOM.nextDouble() < 0.2) {
            for (MemoryFragment frag : memories) {
                if (frag.getType() == MemoryFragment.MemoryType.CLASS_REJECTION) {
                    possibleEchoes.add(String.format("记忆回响：第%d周那种孤独的感觉，你不想再经历了", frag.getWeek()));
                }
            }
        }

        if (!possibleEchoes.isEmpty()) {
            return possibleEchoes.get(RANDOM.nextInt(possibleEchoes.size()));
        }

        return null;
    }

    public static void applyMemoryEcho(Student player, String echoText) {
        if (echoText == null) return;

        player.addLog(echoText);

        if (echoText.contains("失控") || echoText.contains("怀疑")) {
            player.addConfidence(-4);
            player.addEmotion(-3);
        } else if (echoText.contains("喜悦") || echoText.contains("期待")) {
            player.addConfidence(5);
            player.addEmotion(3);
        } else if (echoText.contains("孤独")) {
            player.addEmotion(-2);
            player.addConfidence(-2);
        }
    }
}
