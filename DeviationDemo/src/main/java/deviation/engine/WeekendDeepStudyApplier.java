package deviation.engine;

import deviation.config.WeeklyLearningConfig;
import deviation.model.Student;
import deviation.model.Subject;
import deviation.model.SubjectState;

/**
 * WeekendDeepStudyApplier：周末 DEEP_STUDY 的学科即时成长落点。
 *
 * 语义选择（二选一，不双重计算）：
 *   DEEP_STUDY 采用"即时学科成长"：
 *   - 玩家选择"数学 DEEP_STUDY" → 仅对数学施加一次性 mastery/proficiency 增益
 *   - 不再额外生成同科目的 next-week 学习效率 Effect（避免"立即 + 下周"双重收益）
 *
 * 对应 WeekendActionResolver 中已移除 DEEP_STUDY 的全局 LEARNING_EFFICIENCY 模板。
 */
public final class WeekendDeepStudyApplier {

    private WeekendDeepStudyApplier() {}

    /**
     * 对指定学科施加一次性的周末深度刷题成长。
     *
     * @param student 学生（通常是玩家）
     * @param subject 被深度刷题的科目，若为 null 则无操作
     */
    public static void applySubjectGrowth(Student student, Subject subject) {
        if (student == null || subject == null) return;
        SubjectState state = student.getSubjectState(subject);
        double coefficient = WeeklyLearningConfig.WEEKEND_DEEP_STUDY_COEFFICIENT;
        state.addMastery(coefficient);
        state.addProficiency(coefficient);
        state.addConfidence(coefficient * 0.5);
        state.addForgetting(-coefficient * 0.3);
    }
}