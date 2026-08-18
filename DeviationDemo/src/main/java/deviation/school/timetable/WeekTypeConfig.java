package deviation.school.timetable;

/**
 * 周类型配额约束配置
 *
 * 每个 WeekType 定义一套结构参数，用于配额式科目调度：
 * - coreWeight: 核心科目权重基准
 * - scienceWeight: 理科加权（SCIENCE_WEEK 高，ARTS_WEEK 低但有保底）
 * - artsWeight: 文科加权
 * - waterWeight: 水课（音体美信心）权重（≤0.15）
 * - studyClassRatio: 自习课在 CLASS 时段的比例（0=无自习）
 * - waterMaxConsecutive: 水课最大连续出现次数
 * - waterMaxRatio: 水课在整周中的最大占比
 * - balanceTarget: 均衡周每个核心科目的目标配额
 */
public class WeekTypeConfig {

    /** 核心科目基础权重 */
    public final double coreWeight;
    /** 理科加权系数（乘在 science 科目上） */
    public final double scienceWeight;
    /** 文科加权系数（乘在 arts 科目上） */
    public final double artsWeight;
    /** 水课权重 */
    public final double waterWeight;
    /** 自习课比例（CLASS 时段中转为 STUDY 的概率） */
    public final double studyClassRatio;
    /** 水课最大连续出现次数 */
    public final int waterMaxConsecutive;
    /** 水课最大占比（0.0~1.0） */
    public final double waterMaxRatio;
    /** 是否启用均衡配额（true=配额系统，false=随机权重系统） */
    public final boolean balanceConstraint;

    // ========== 预定义配置 ==========

    /** 理科周：偏理但仍有文科保底30~40% */
    public static final WeekTypeConfig SCIENCE = new WeekTypeConfig(
            1.0,    // coreWeight
            3.5,    // scienceWeight（理科偏重）
            1.2,    // artsWeight（文科保底，不极端）
            0.2,    // waterWeight
            0.0,    // studyClassRatio（不自习）
            1,      // waterMaxConsecutive
            0.15,   // waterMaxRatio
            false   // 随机权重
    );

    /** 文科周：偏文但仍有理科保底30~40% */
    public static final WeekTypeConfig ARTS = new WeekTypeConfig(
            1.0,
            1.2,    // 理科保底
            3.5,    // 文科偏重
            0.2,
            0.0,
            1,
            0.15,
            false
    );

    /** 自习周：STUDY 占比提升 + CLASS 不消失 + 水课最低 */
    public static final WeekTypeConfig SELF_STUDY = new WeekTypeConfig(
            1.0,
            1.5,    // 理科微偏
            1.3,    // 文科微偏
            0.1,    // 水课最低
            0.35,   // 35% CLASS 时段转为自习
            1,
            0.10,   // 水课极低
            false
    );

    /** 均匀周：配额系统，每个核心科目目标次数接近均值 */
    public static final WeekTypeConfig BALANCED = new WeekTypeConfig(
            1.0,
            1.0,    // 无偏
            1.0,    // 无偏
            0.3,    // 水课适度
            0.0,
            2,
            0.15,
            true    // 启用配额约束
    );

    /** 测验周：主科测验为主 */
    public static final WeekTypeConfig QUIZ = new WeekTypeConfig(
            2.0,    // 核心科目权重提升
            1.5,
            1.5,
            0.1,    // 水课极低
            0.0,
            1,
            0.10,
            false
    );

    /** 随机周：随机但受约束 */
    public static final WeekTypeConfig RANDOM = new WeekTypeConfig(
            1.0,
            1.0,
            1.0,
            0.4,
            0.0,
            2,
            0.20,   // 水课上限放宽
            false
    );

    /** 干扰周：随机打乱但受基础约束 */
    public static final WeekTypeConfig DISTURBANCE = new WeekTypeConfig(
            1.0,
            1.0,
            1.0,
            0.4,
            0.0,
            2,
            0.20,
            false
    );

    // ========== 工具方法 ==========

    public static WeekTypeConfig forType(WeekType type) {
        switch (type) {
            case SCIENCE_WEEK:    return SCIENCE;
            case ARTS_WEEK:       return ARTS;
            case SELF_STUDY_WEEK: return SELF_STUDY;
            case BALANCED_WEEK:   return BALANCED;
            case QUIZ_WEEK:       return QUIZ;
            case RANDOM_WEEK:     return RANDOM;
            case DISTURBANCE_WEEK: return DISTURBANCE;
            default:              return BALANCED;
        }
    }

    // ========== 构造器 ==========

    public WeekTypeConfig(double coreWeight, double scienceWeight, double artsWeight,
                          double waterWeight, double studyClassRatio,
                          int waterMaxConsecutive, double waterMaxRatio,
                          boolean balanceConstraint) {
        this.coreWeight = coreWeight;
        this.scienceWeight = scienceWeight;
        this.artsWeight = artsWeight;
        this.waterWeight = waterWeight;
        this.studyClassRatio = studyClassRatio;
        this.waterMaxConsecutive = waterMaxConsecutive;
        this.waterMaxRatio = waterMaxRatio;
        this.balanceConstraint = balanceConstraint;
    }
}
