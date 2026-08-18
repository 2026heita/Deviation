package deviation.config;

/**
 * SchoolRankConfig：估算校排（estimatedSchoolRank）的配置参数。
 *
 * 本项目正式模拟 population 只有"玩家 + 班级 NPC"（单班），没有真正的全校级 Student 集合，
 * 因此不伪造精确 schoolRank，而是基于当前班级排序的百分位做明确标注的估算：
 *   estimatedSchoolRank = normalizedPosition(0~1) × ESTIMATED_SCHOOL_POPULATION
 * 其中 normalizedPosition = (classPosition - 0.5) / classSize。
 * 不含 900 分制、不含姓名 jitter、不含随机。
 */
public final class SchoolRankConfig {

    /** 估算的学校总人数（用于把班级百分位映射到校级量级） */
    public static final int ESTIMATED_SCHOOL_POPULATION = 600;

    private SchoolRankConfig() {}
}