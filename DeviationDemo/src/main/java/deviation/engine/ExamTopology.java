package deviation.engine;

import deviation.model.*;

import java.util.HashMap;
import java.util.Map;

/**
 * ExamTopology：考试拓扑结构层（只定义考试结构，不定义学生）
 *
 * 三个结构维度：
 *   1. Question Distribution — 题型分布（选择/填空/大题/压轴题）
 *   2. Time Pressure Curve — 时间压力曲线（前/中/后期）
 *   3. Cognitive Friction — 认知摩擦系数（题型对能力维度的阻抗）
 *
 * 接入位置：ExamConstraintSystem.apply() 之后
 * 禁止修改：StudentTier / ExamGenerator / ExamConstraintSystem / UI / Ranking / latent
 */
public final class ExamTopology {

    private ExamTopology() {}

    public static ExamResult apply(ExamResult constrainedResult, ExamType examType, Student student) {
        StudentTier tier = EffectiveTierResolver.resolve(student);
        ExamProfile profile = student.getExamProfile();
        if (profile == null) return constrainedResult;

        double difficulty = examType.getDifficultyMultiplier();
        Map<Subject, Double> topologyScores = new HashMap<>();
        double newTotal = 0;

        for (Subject sb : Subject.coreSubjects()) {
            double score = constrainedResult.getSubjectScore(sb);
            double maxScore = sb.getMaxScore();
            
            // 使用 effectiveAbility 替代静态 ability
            double effectiveAbility = AcademicAbilityResolver.resolve(student, sb, examType);

            // 1) Question Distribution: 按题型拆解分数再重组
            score = applyQuestionDistribution(score, maxScore, effectiveAbility, tier, sb, difficulty);

            // 2) Time Pressure: 后期崩盘效应
            score = applyTimePressure(score, maxScore, effectiveAbility, tier, sb, difficulty);

            // 3) Cognitive Friction: 偏科在特定题型的非线性惩罚
            score = applyCognitiveFriction(score, maxScore, effectiveAbility, profile, tier, sb, difficulty, student, examType);

            score = Math.max(0, Math.min(maxScore, score));
            topologyScores.put(sb, score);
            newTotal += score;
        }

        return new ExamResult(
            constrainedResult.getExamWeek(),
            topologyScores,
            constrainedResult.getExpectedTotal(),
            constrainedResult.getDifficultyLabel()
        );
    }

    /**
     * 题型分布：选择题(30%) / 填空题(20%) / 大题(35%) / 压轴题(15%)
     *
     * 低能力 → 大题/压轴题区段非线性掉分
     * 高能力 → 压轴题拉开额外差距
     */
    private static double applyQuestionDistribution(double score, double maxScore,
                                                    double ability, StudentTier tier,
                                                    Subject sb, double difficulty) {
        double choiceRatio = 0.30;
        double fillRatio = 0.20;
        double essayRatio = 0.35;
        double climaxRatio = 0.15;

        double idealChoice = score * choiceRatio;
        double idealFill = score * fillRatio;
        double idealEssay = score * essayRatio;
        double idealClimax = score * climaxRatio;

        // 选择题：基础，能力>25几乎不丢
        double choiceActual = idealChoice * abilityClamp(ability, 25, 0.05);

        // 填空题：中等，能力>40几乎不丢
        double fillActual = idealFill * abilityClamp(ability, 40, 0.1);

        // 大题：高门槛，能力>55稳定
        double essayActual = idealEssay * abilityClamp(ability, 55, 0.25);

        // 压轴题：极高门槛，能力>70才开始拉开，TOP/SPECIAL 有加成
        double climaxThreshold = (tier == StudentTier.TOP || tier == StudentTier.SPECIAL) ? 60 : 70;
        double climaxActual = idealClimax * abilityClamp(ability, climaxThreshold, 0.4);

        return choiceActual + fillActual + essayActual + climaxActual;
    }

    /**
     * 时间压力曲线：前30%(轻松) → 中40%(正常) → 后30%(压缩)
     *
     * 低能力学生在后期区段大量失分（崩盘效应）
     */
    private static double applyTimePressure(double score, double maxScore,
                                            double ability, StudentTier tier,
                                            Subject sb, double difficulty) {
        double earlyRatio = 0.30;
        double midRatio = 0.40;
        double lateRatio = 0.30;

        double earlyScore = score * earlyRatio;
        double midScore = score * midRatio;
        double lateScore = score * lateRatio;

        // 前期：几乎不掉分
        double earlyActual = earlyScore * (1.0 - clamp01((30 - ability) / 30) * 0.05);

        // 中期：能力<50开始有压力
        double midActual = midScore * (1.0 - clamp01((50 - ability) / 50) * 0.15);

        // 后期：能力<65严重崩盘，SPECIAL 在强项科目可以扛住
        double latePressure = clamp01((65 - ability) / 65);
        double lateTimeLoss = latePressure * latePressure * 0.35;
        double lateResist = (tier == StudentTier.SPECIAL && isCoreSubjectForBias(sb)) ? 0.7 : 1.0;
        double lateActual = lateScore * (1.0 - lateTimeLoss * lateResist);

        // 方案A：multiplier 越低 = 考试越难 → 后期时间压力越大（更难考试后期崩盘加重）。
        if (difficulty < 1.0) {
            double diffPenalty = (1.0 - difficulty) * 0.3;
            lateActual *= (1.0 - diffPenalty);
        }

        return earlyActual + midActual + lateActual;
    }

    /**
     * 认知摩擦：不同题型对不同能力维度的阻抗
     *
     * 数学/物理 → logic friction（逻辑能力不足的直接掉分）
     * 英语阅读 → stamina friction（耐力不足阅读做不完）
     * 理综大题 → switching friction（切换成本高导致丢分）
     * 文科大题 → expression friction（表达能力不足无法得分）
     */
    private static double applyCognitiveFriction(double score, double maxScore,
                                                 double ability, ExamProfile profile,
                                                 StudentTier tier,
                                                 Subject sb, double difficulty,
                                                 Student student, ExamType examType) {
        double friction = 0;

        if (sb == Subject.MATH || sb == Subject.PHYSICS) {
            // 数理：logic friction
            double logicAbility = AcademicAbilityResolver.resolve(student, sb, examType);
            if (logicAbility < 50) {
                friction = clamp01((50 - logicAbility) / 50) * 0.3;
            }
        } else if (sb == Subject.ENGLISH || sb == Subject.CHINESE) {
            // 语文/英语：stamina + expression friction
            double staminaAbility = profile.getConsistency() * 100;
            if (staminaAbility < 50) {
                friction = clamp01((50 - staminaAbility) / 50) * 0.2;
            }
            // 表达能力：能力<45时大题写不出
            if (ability < 45) {
                friction += clamp01((45 - ability) / 45) * 0.15;
            }
        } else if (sb == Subject.CHEMISTRY || sb == Subject.BIOLOGY) {
            // 理综：switching cost
            double switchingCost = 0;
            for (Subject other : new Subject[]{Subject.MATH, Subject.PHYSICS}) {
                double otherAbility = AcademicAbilityResolver.resolve(student, other, examType);
                double selfAbility = AcademicAbilityResolver.resolve(student, sb, examType);
                if (otherAbility > selfAbility + 20) {
                    switchingCost += 0.1;
                }
            }
            friction = Math.min(0.25, switchingCost);
        } else {
            // 文科：expression + pattern recognition
            double patternAbility = AcademicAbilityResolver.resolve(student, sb, examType);
            if (patternAbility < 45) {
                friction = clamp01((45 - patternAbility) / 45) * 0.2;
            }
        }

        // SPECIAL 层级：在自己偏科科目上摩擦减半（强项），但弱项摩擦加倍
        if (tier == StudentTier.SPECIAL) {
            double bias = profile.getBias(sb);
            if (bias > 5) {
                friction *= 0.5;
            } else if (bias < -5) {
                friction *= 1.5;
            }
        }

        return score * (1.0 - friction);
    }

    private static double abilityClamp(double ability, double threshold, double penaltyDepth) {
        if (ability >= threshold) {
            return 1.0; // 高能力者保持原分数，不叠加额外增益
        }
        double gap = (threshold - ability) / threshold;
        return 1.0 - gap * gap * penaltyDepth * 3.0;
    }

    private static double clamp01(double v) {
        return Math.max(0, Math.min(1, v));
    }

    private static boolean isCoreSubjectForBias(Subject sb) {
        return sb == Subject.MATH || sb == Subject.PHYSICS
            || sb == Subject.ENGLISH || sb == Subject.HISTORY;
    }
}