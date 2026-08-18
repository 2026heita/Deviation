package deviation.test;

import deviation.data.WeekCalendar;
import deviation.engine.GameEngine;
import deviation.model.ExamType;
import deviation.model.Student;
import deviation.model.Subject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 临时诊断（批后删除）：定位同 seed 两轮完整学期中，NPC 首次发生分歧的周/科目。
 */
public class DiagSeed {

    public static void main(String[] args) {
        long seed = 20260817L;
        GameEngine x = new GameEngine(null, seed);
        GameEngine y = new GameEngine(null, seed);
        int total = WeekCalendar.getTotalWeeks();

        // 记录每周每个 NPC 每科目的 latent(currentScore) 快照，比较两引擎是否分叉
        boolean diverged = false;
        int guard = 0;
        while (!x.getGameState().isTermCompleted() && !y.getGameState().isTermCompleted() && guard < total + 5) {
            int week = x.getGameState().getCurrentWeek();
            ExamType et = WeekCalendar.getExamType(week);
            // 在所有周推进前先比较当前潜态（上轮写入的结果）
            if (!sameLatent(x, y)) {
                System.out.println("[DIVERGE] week=" + week + " 潜态已不一致");
                reportFirstLatentDiff(x, y);
                diverged = true;
                break;
            }
            x.advance(0.0);
            y.advance(0.0);
            if (et != ExamType.NONE && !sameNpcTotal(x, y)) {
                System.out.println("[DIVERGE-AFTER-EXAM] week=" + week + " 考试后 NPC total 不一致");
                reportFirstNpcDiff(x, y);
                diverged = true;
                break;
            }
            guard++;
        }
        if (!diverged) System.out.println("两轮同 seed 全程未分叉");
    }

    private static List<Student> npcs(GameEngine ge) {
        List<Student> out = new ArrayList<>();
        for (Student s : ge.getGameState().getAllStudents()) if (!s.isPlayer()) out.add(s);
        return out;
    }

    private static String latentKey(Student s) {
        StringBuilder sb = new StringBuilder();
        for (Subject sub : Subject.coreSubjects()) {
            sb.append(String.format("%.6f|", s.getSubjectState(sub).getCurrentScore()));
        }
        sb.append(String.format("E%.4f|F%.4f", s.getEmotion(), s.getFatigue()));
        sb.append(String.format("|C%.4f|S%.4f", s.getConfidence(), s.getSelfConsistency()));
        sb.append(String.format("|R%.4f", s.getRelationshipWithPlayer()));
        sb.append(String.format("|T%d|D%.6f", s.getTrend().ordinal(), s.getWeeklyDelta()));
        return sb.toString();
    }

    private static boolean sameLatent(GameEngine x, GameEngine y) {
        List<Student> a = npcs(x), b = npcs(y);
        if (a.size() != b.size()) return false;
        for (int i = 0; i < a.size(); i++) {
            if (!latentKey(a.get(i)).equals(latentKey(b.get(i)))) return false;
        }
        return true;
    }

    private static void reportFirstLatentDiff(GameEngine x, GameEngine y) {
        List<Student> a = npcs(x), b = npcs(y);
        outer:
        for (int i = 0; i < a.size(); i++) {
            String ka = latentKey(a.get(i)), kb = latentKey(b.get(i));
            if (!ka.equals(kb)) {
                System.out.println("  npc[" + i + "] name=" + a.get(i).getName());
                System.out.println("    x=" + ka);
                System.out.println("    y=" + kb);
                // 精确到科目
                for (Subject sub : Subject.coreSubjects()) {
                    double av = a.get(i).getSubjectState(sub).getCurrentScore();
                    double bv = b.get(i).getSubjectState(sub).getCurrentScore();
                    if (Math.abs(av - bv) > 1e-9) {
                        System.out.println("    subject " + sub + ": x=" + av + " y=" + bv);
                    }
                }
                System.out.println("    x E=" + a.get(i).getEmotion() + " F=" + a.get(i).getFatigue()
                    + " C=" + a.get(i).getConfidence() + " S=" + a.get(i).getSelfConsistency()
                    + " R=" + a.get(i).getRelationshipWithPlayer() + " trend=" + a.get(i).getTrend()
                    + " delta=" + a.get(i).getWeeklyDelta());
                System.out.println("    y E=" + b.get(i).getEmotion() + " F=" + b.get(i).getFatigue()
                    + " C=" + b.get(i).getConfidence() + " S=" + b.get(i).getSelfConsistency()
                    + " R=" + b.get(i).getRelationshipWithPlayer() + " trend=" + b.get(i).getTrend()
                    + " delta=" + b.get(i).getWeeklyDelta());
                break outer;
            }
        }
    }

    private static void reportFirstNpcDiff(GameEngine x, GameEngine y) {
        List<Student> a = npcs(x), b = npcs(y);
        for (int i = 0; i < a.size(); i++) {
            if (Math.abs(a.get(i).getTotalScore() - b.get(i).getTotalScore()) > 1e-6) {
                System.out.println("  npc[" + i + "] " + a.get(i).getName()
                    + ": x=" + a.get(i).getTotalScore() + " y=" + b.get(i).getTotalScore());
                break;
            }
        }
    }

    private static boolean sameNpcTotal(GameEngine x, GameEngine y) {
        List<Student> a = npcs(x), b = npcs(y);
        if (a.size() != b.size()) return false;
        for (int i = 0; i < a.size(); i++) {
            if (Math.abs(a.get(i).getTotalScore() - b.get(i).getTotalScore()) > 1e-6) return false;
        }
        return true;
    }
}