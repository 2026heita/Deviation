package deviation.engine;

import deviation.model.Student;

import java.util.ArrayList;
import java.util.List;

/**
 * RankingEngine（兼容层）：统一班级排名。
 *
 * 与 CompetitionRankingService 口径一致，正式排名唯一来源 = Student.getTotalScore()。
 * 已移除旧版"900 分制经验公式 + 姓名/随机 jitter"逻辑。
 *
 * schoolRank 采用明确标注的估算（CompetitionRankingService.computeEstimatedSchoolRank）：
 *   estimatedSchoolRank = round(normalizedPosition × ESTIMATED_SCHOOL_POPULATION)
 * 稳定 tie-break：totalScore DESC → 原始顺序（与姓名/随机无关）。
 */
public final class RankingEngine {

    private RankingEngine() {}

    public static void updateRankings(List<Student> students) {
        if (students == null || students.isEmpty()) return;

        List<Student> snapshot = new ArrayList<>(students);
        snapshot.sort((a, b) -> {
            int c = Double.compare(b.getTotalScore(), a.getTotalScore());
            if (c != 0) return c;
            return Integer.compare(students.indexOf(a), students.indexOf(b));
        });

        int size = snapshot.size();
        int rank = 1;
        for (Student student : snapshot) {
            student.setLastClassRank(student.getClassRank());
            student.setClassRank(rank);

            int schoolRank = CompetitionRankingService.computeEstimatedSchoolRank(rank, size);
            student.setLastSchoolRank(student.getSchoolRank());
            student.setSchoolRank(schoolRank);

            rank++;
        }
    }
}