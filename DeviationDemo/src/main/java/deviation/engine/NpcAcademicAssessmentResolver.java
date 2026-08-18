package deviation.engine;

import deviation.config.AcademicProgressConfig;
import deviation.config.NpcPlanningConfig;
import deviation.model.Student;
import deviation.model.Subject;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * NPC 学业状态评估（只读分析，绝不修改任何状态）。
 *
 * 决策依据复用正式学业维度 mastery / proficiency / confidence / forgetting / trend，
 * 权重概念复用 AcademicProgressConfig 的既定权重，但此处是独立只读 helper（单一来源）。
 * 不允许使用考试 RNG / ExamGenerator 预测，也不读 Mobility effectiveTier 作为"学习好坏"。
 */
public final class NpcAcademicAssessmentResolver {

    private NpcAcademicAssessmentResolver() {
        // 工具类
    }

    /**
     * 单科综合学业指数（越高 = 越强）。
     * forgetting 越高代表遗忘越严重，故取负向贡献。
     */
    public static double academicIndex(Student student, Subject subject) {
        if (student == null || subject == null) return 0.0;
        try {
            double mastery = student.getSubjectState(subject).getMastery();
            double proficiency = student.getSubjectState(subject).getProficiency();
            double confidence = student.getSubjectState(subject).getConfidence();
            double forgetting = student.getSubjectState(subject).getForgetting();
            double trend = student.getSubjectState(subject).getTrend();
            return mastery * AcademicProgressConfig.ACADEMIC_MASTERY_WEIGHT
                + proficiency * AcademicProgressConfig.ACADEMIC_PROFICIENCY_WEIGHT
                + confidence * AcademicProgressConfig.ACADEMIC_CONFIDENCE_WEIGHT
                - forgetting * AcademicProgressConfig.ACADEMIC_FORGETTING_WEIGHT
                + trend * AcademicProgressConfig.ACADEMIC_TREND_WEIGHT;
        } catch (Exception e) {
            // 防御：状态读取异常时回退中性值，避免规划崩溃
            return 0.0;
        }
    }

    /** 当前学业指数最强的核心科（只读；并列取枚举顺序更早者，保证确定性）。 */
    public static Subject strongestSubject(Student student) {
        List<Subject> ranked = rankedCoreByIndex(student);
        return ranked.isEmpty() ? null : ranked.get(0);
    }

    /** 当前学业指数最弱的核心科（弱科变化后重新读取当前位置，不缓存）。 */
    public static Subject weakestSubject(Student student) {
        List<Subject> ranked = rankedCoreByIndex(student);
        return ranked.isEmpty() ? null : ranked.get(ranked.size() - 1);
    }

    /** 遗忘最严重的核心科。 */
    public static Subject mostForgettingSubject(Student student) {
        Subject best = null;
        double max = -1.0;
        for (Subject s : Subject.coreSubjects()) {
            double f = student.getSubjectState(s).getForgetting();
            if (f > max) { max = f; best = s; }
        }
        return best;
    }

    /** 全部核心科平均学业指数。 */
    public static double averageAcademicIndex(Student student) {
        Subject[] core = Subject.coreSubjects();
        if (core.length == 0) return 0.0;
        double sum = 0.0;
        for (Subject s : core) sum += academicIndex(student, s);
        return sum / core.length;
    }

    /** 疲劳指示 [0,1]（越高越需恢复）。 */
    public static double fatigueIndicator(Student student) {
        if (student == null) return 0.0;
        double f = student.getFatigue();
        return Math.max(0.0, Math.min(1.0, f / 100.0));
    }

    /** 核心科按学业指数降序（并列按枚举顺序稳定），返回前几名 core subject。 */
    public static List<Subject> rankedCoreByIndex(Student student) {
        Subject[] core = Subject.coreSubjects();
        List<Subject> list = new ArrayList<>();
        for (Subject s : core) list.add(s);
        list.sort(Comparator
            .comparingDouble((Subject s) -> academicIndex(student, s)).reversed()
            .thenComparingInt(Enum::ordinal));
        return list;
    }

    /** 稳定型用的"高收益"评分：学业指数 + 趋势贡献。 */
    public static double yieldScore(Student student, Subject subject) {
        return academicIndex(student, subject)
            + student.getSubjectState(subject).getTrend() * NpcPlanningConfig.TREND_WEIGHT;
    }
}