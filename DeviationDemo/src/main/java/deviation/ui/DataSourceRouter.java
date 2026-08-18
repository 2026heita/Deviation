package deviation.ui;

import deviation.model.ExamResult;
import deviation.model.PerceptionLayer;
import deviation.model.Student;

/**
 * DataSourceRouter：统一数据源路由（强约束，禁止混用）
 * 
 * 规则：
 *   EXAM mode   → 只能读取 ExamResult
 *   NORMAL mode → 只能读取 PerceptionLayer
 *   RANK table  → 只能读取 latent totalScore
 * 
 * 任何 UI 模块不得跨源读取。
 */
public final class DataSourceRouter {

    /**
     * 获取用于排名的总分（仅使用 latent state）
     */
    public static double getRankingScore(Student student) {
        return student.getTotalScore();
    }

    /**
     * 获取考试分数（仅 EXAM mode 使用）
     */
    public static double getExamScore(Student student, deviation.model.Subject sb) {
        ExamResult examResult = student.getLatestExamResult();
        if (examResult != null) {
            return examResult.getSubjectScore(sb);
        }
        // fallback: 未生成 ExamResult 时使用 latent
        return student.getSubjectState(sb).getCurrentScore();
    }

    /**
     * 获取考试总分（仅 EXAM mode 使用）
     */
    public static double getExamTotalScore(Student student) {
        ExamResult examResult = student.getLatestExamResult();
        if (examResult != null) {
            return examResult.getTotalScore();
        }
        return student.getTotalScore();
    }
}
