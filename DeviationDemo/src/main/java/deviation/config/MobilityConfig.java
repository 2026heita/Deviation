package deviation.config;

import deviation.model.ExamType;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * MobilityLayer 配置参数（社会流动性临时层级跃迁）
 *
 * 概率设计目标：0.5% ~ 1.5%（基础概率低于最大概率，避免"基础=最大"失去加成意义）
 *
 * 跃迁证据：基于期末考试前的 topology 结果（actualTotal - expectedTotal）相对满分的偏离比
 * 最低触发条件：连续 MIN_DEVIATION_STREAK 场同方向显著偏离
 */
public final class MobilityConfig {

    /** 基础跃迁概率（连续偏离达到最低次数后） */
    public static final double BASE_MOBILITY_PROBABILITY = 0.005;

    /** 最大跃迁概率（clamp 上限，不允许再出现基础=最大） */
    public static final double MAX_MOBILITY_PROBABILITY = 0.015;

    /** 最低连续偏离次数（streak < 该值 → 概率为 0，无跃迁机会） */
    public static final int MIN_DEVIATION_STREAK = 2;

    /** 单场考试被视为"显著偏离"的偏离比阈值（相对满分） */
    public static final double DEVIATION_THRESHOLD_RATIO = 0.08;

    /** 单场考试被视为"极端表现"的偏离比阈值（相对满分） */
    public static final double EXTREME_DEVIATION_RATIO = 0.15;

    /** 超过最低 streak 后，每多一场连续偏离额外增加的概率 */
    public static final double STREAK_BONUS = 0.001;

    /** 本场考试为极端表现时额外增加的概率（有限、受 MAX 限制） */
    public static final double EXTREME_BONUS = 0.002;

    /** 跃迁后的有效层级持续时间（自跃迁场次起，满 N 场自动回归） */
    public static final int ACTIVE_MOBILITY_EXAMS = 4;

    /** 冷却周期：进入跃迁或回归后，至少 N 场考试不允许再次跃迁 */
    public static final int COOLDOWN_EXAMS = 3;

    /** 考试类型概率倍率（不可修改），NONE/BASELINE 不触发跃迁 */
    public static final Map<ExamType, Double> EXAM_TYPE_MULTIPLIER;

    static {
        EnumMap<ExamType, Double> multiplierMap = new EnumMap<>(ExamType.class);
        multiplierMap.put(ExamType.NONE, 0.0);
        multiplierMap.put(ExamType.BASELINE, 0.0);
        multiplierMap.put(ExamType.QUIZ, 0.7);
        multiplierMap.put(ExamType.MONTHLY, 1.0);
        multiplierMap.put(ExamType.MIDTERM, 1.3);
        EXAM_TYPE_MULTIPLIER = Collections.unmodifiableMap(multiplierMap);
    }

    private MobilityConfig() {}
}