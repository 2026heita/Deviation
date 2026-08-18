package deviation.engine;

import deviation.config.AcademicProgressConfig;
import deviation.model.AcademicBaseline;
import deviation.model.ExamProfile;
import deviation.model.ExamType;
import deviation.model.Student;
import deviation.model.Subject;
import deviation.model.SubjectState;

import java.util.EnumMap;
import java.util.Map;

/**
 * 学业能力解析器
 * 计算学生在特定考试类型下的有效能力值
 * 
 * 核心公式：
 *   academicIndex = mastery * W_m + proficiency * W_p + confidence * W_c - forgetting * W_f + trend * W_t
 *   progressDelta = currentIndex - baselineIndex
 *   effectiveAbility = baseAbility + progressDelta * SCALE
 *   clamp(MIN, MAX)
 * 
 * BASELINE 考试特殊规则：
 *   如果 examType == BASELINE，直接返回 baseAbility（不计算 progressDelta）
 */
public final class AcademicAbilityResolver {
    
    /**
     * 解析学生在指定考试类型下的有效能力
     * 
     * @param student 学生对象
     * @param subject 科目
     * @param examType 考试类型
     * @return 有效能力值 (0-100)
     */
    public static double resolve(Student student, Subject subject, ExamType examType) {
        if (student == null || subject == null || examType == null) {
            return 50.0; // 默认值
        }
        
        ExamProfile profile = student.getExamProfile();
        if (profile == null) {
            // 没有 ExamProfile，使用 SubjectState 的 fallback
            SubjectState state = student.getSubjectState(subject);
            if (state != null) {
                return calculateFallbackAbility(state);
            }
            return 50.0;
        }
        
        double baseAbility = profile.getAbility(subject);
        
        // BASELINE 考试：直接返回 baseAbility，不计算动态成长
        if (examType == ExamType.BASELINE) {
            return clamp(baseAbility, AcademicProgressConfig.MIN_EFFECTIVE_ABILITY, 
                        AcademicProgressConfig.MAX_EFFECTIVE_ABILITY);
        }
        
        // 检查是否有 baseline 快照
        AcademicBaseline baseline = student.getAcademicBaseline(subject);
        if (baseline == null) {
            // baseline 缺失：progressDelta = 0，返回 baseAbility
            System.err.println("[AcademicAbilityResolver] WARNING: baseline missing for " 
                + student.getName() + " " + subject.getChineseName() 
                + ", using baseAbility=" + baseAbility);
            return clamp(baseAbility, AcademicProgressConfig.MIN_EFFECTIVE_ABILITY, 
                        AcademicProgressConfig.MAX_EFFECTIVE_ABILITY);
        }
        
        // 计算当前 academicIndex
        SubjectState currentState = student.getSubjectState(subject);
        if (currentState == null) {
            return clamp(baseAbility, AcademicProgressConfig.MIN_EFFECTIVE_ABILITY, 
                        AcademicProgressConfig.MAX_EFFECTIVE_ABILITY);
        }
        
        double currentIndex = calculateAcademicIndex(currentState);
        double baselineIndex = calculateAcademicIndexFromBaseline(baseline);
        
        // 计算 progressDelta
        double progressDelta = currentIndex - baselineIndex;
        
        // 计算 effectiveAbility
        double effectiveAbility = baseAbility + progressDelta * AcademicProgressConfig.PROGRESS_TO_ABILITY_SCALE;
        
        // clamp
        return clamp(effectiveAbility, AcademicProgressConfig.MIN_EFFECTIVE_ABILITY, 
                    AcademicProgressConfig.MAX_EFFECTIVE_ABILITY);
    }
    
    /**
     * 批量解析所有科目的有效能力
     * 
     * @param student 学生对象
     * @param examType 考试类型
     * @return 科目到有效能力的映射（只读，不可修改）
     */
    public static Map<Subject, Double> resolveAll(Student student, ExamType examType) {
        EnumMap<Subject, Double> result = new EnumMap<>(Subject.class);
        for (Subject subject : Subject.coreSubjects()) {
            result.put(subject, resolve(student, subject, examType));
        }
        return java.util.Collections.unmodifiableMap(result);
    }
    
    /**
     * 计算 AcademicIndex
     * academicIndex = mastery * W_m + proficiency * W_p + confidence * W_c - forgetting * W_f + trend * W_t
     */
    private static double calculateAcademicIndex(SubjectState state) {
        return state.getMastery() * AcademicProgressConfig.ACADEMIC_MASTERY_WEIGHT
             + state.getProficiency() * AcademicProgressConfig.ACADEMIC_PROFICIENCY_WEIGHT
             + state.getConfidence() * AcademicProgressConfig.ACADEMIC_CONFIDENCE_WEIGHT
             - state.getForgetting() * AcademicProgressConfig.ACADEMIC_FORGETTING_WEIGHT
             + state.getTrend() * AcademicProgressConfig.ACADEMIC_TREND_WEIGHT;
    }
    
    /**
     * 从 baseline 快照计算 AcademicIndex
     */
    private static double calculateAcademicIndexFromBaseline(AcademicBaseline baseline) {
        return baseline.getMastery() * AcademicProgressConfig.ACADEMIC_MASTERY_WEIGHT
             + baseline.getProficiency() * AcademicProgressConfig.ACADEMIC_PROFICIENCY_WEIGHT
             + baseline.getConfidence() * AcademicProgressConfig.ACADEMIC_CONFIDENCE_WEIGHT
             - baseline.getForgetting() * AcademicProgressConfig.ACADEMIC_FORGETTING_WEIGHT
             + baseline.getTrend() * AcademicProgressConfig.ACADEMIC_TREND_WEIGHT;
    }
    
    /**
     * 没有 ExamProfile 时的 fallback 计算
     * 使用 SubjectState 的 mastery 和 proficiency 作为基础
     */
    private static double calculateFallbackAbility(SubjectState state) {
        double ability = (state.getMastery() + state.getProficiency()) / 2.0;
        return clamp(ability, AcademicProgressConfig.MIN_EFFECTIVE_ABILITY, 
                    AcademicProgressConfig.MAX_EFFECTIVE_ABILITY);
    }
    
    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
