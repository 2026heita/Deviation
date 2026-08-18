package deviation.engine;

import deviation.config.SchoolRankConfig;
import deviation.model.*;

import java.util.ArrayList;
import java.util.List;

/**
 * 班级竞争排名服务
 *
 * 正式排名唯一主要来源：Student.getTotalScore()（由正式 ExamResult 维护）。
 * 非考试周若 official totalScore 未变，排序结果自然保持不变（不因 weeklyDelta/trend 漂移）。
 *
 * 排名规则（稳定、与姓名无关）：
 *   1. totalScore DESC
 *   2. 官方 core-subject（来自 latestExamResult）总分 DESC 作为 tie-break
 *   3. 原始 population index ASC
 *
 * schoolRank：
 *   因没有全校级真实 population，采用明确标注的估算模型（SchoolRankConfig）：
 *   estimatedSchoolRank = round(normalizedPosition × ESTIMATED_SCHOOL_POPULATION)
 *   不使用 900，不使用姓名 hash / jitter，不使用 Math.random。
 */
public final class CompetitionRankingService {

    private CompetitionRankingService() {}

    private static final class IndexedStudent {
        final Student student;
        final int index;

        IndexedStudent(Student student, int index) {
            this.student = student;
            this.index = index;
        }
    }

    public static void updateAll(List<Student> students) {
        List<IndexedStudent> snapshot = new ArrayList<>();
        for (int i = 0; i < students.size(); i++) {
            snapshot.add(new IndexedStudent(students.get(i), i));
        }
        snapshot.sort(CompetitionRankingService::compareRanks);

        int n = snapshot.size();
        int rank = 1;
        for (IndexedStudent is : snapshot) {
            Student student = is.student;

            student.setLastClassRank(student.getClassRank());
            student.setClassRank(rank);
            student.setCurrentRank(rank);

            int schoolRank = computeEstimatedSchoolRank(rank, n);
            student.setLastSchoolRank(student.getSchoolRank());
            student.setSchoolRank(schoolRank);

            if (!student.isPlayer()) {
                NpcProfile profile = student.getNpcProfile();
                CompetitionType type = CompetitionType.fromProfile(profile);
                student.setType(type);

                CompetitionTrend trend = CompetitionTrend.fromWeeklyDelta(student.getWeeklyDelta());
                student.setTrend(trend);
            }

            rank++;
        }
    }

    /** 稳定 tie-break：totalScore DESC → 官方 core 总分 DESC → 原始 index ASC */
    private static int compareRanks(IndexedStudent a, IndexedStudent b) {
        int c = Double.compare(b.student.getTotalScore(), a.student.getTotalScore());
        if (c != 0) return c;
        double coreA = officialCoreExamTotal(a.student);
        double coreB = officialCoreExamTotal(b.student);
        c = Double.compare(coreB, coreA);
        if (c != 0) return c;
        return Integer.compare(a.index, b.index);
    }

    /** 官方 core-subject 总分（来自正式 ExamResult），仅作为同分 tie-break */
    private static double officialCoreExamTotal(Student student) {
        ExamResult result = student.getLatestExamResult();
        if (result == null) return 0.0;
        double sum = 0.0;
        for (Subject subject : Subject.coreSubjects()) {
            sum += result.getSubjectScore(subject);
        }
        return sum;
    }

    /**
     * 估算校排：基于班级排序位置的百分位映射到校级量级（不含 900 / 姓名 / 随机）。
     */
    public static int computeEstimatedSchoolRank(int classPosition, int classSize) {
        if (classSize <= 0) return 1;
        double normalizedPosition = (classPosition - 0.5) / classSize; // ~0(best) ~ 1(worst)
        double estimate = normalizedPosition * SchoolRankConfig.ESTIMATED_SCHOOL_POPULATION;
        int rank = (int) Math.round(estimate);
        return Math.max(1, Math.min(SchoolRankConfig.ESTIMATED_SCHOOL_POPULATION, rank));
    }
}