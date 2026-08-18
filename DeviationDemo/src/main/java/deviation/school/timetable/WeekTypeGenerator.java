package deviation.school.timetable;

import java.util.*;

/**
 * 周类型生成器 - 根据历史记录和权重衰减机制选择每周的 WeekType
 * 
 * 设计原则:
 * - 最近出现过的类型权重会降低(避免重复)
 * - 3~5周后权重慢慢恢复(不会永久禁用)
 * - 指数衰减 + 基础权重 = 动态平衡
 */
public class WeekTypeGenerator {

    // 初始基础权重 - 值越大出现概率越高
    private final Map<WeekType, Double> baseWeights;

    // 记录每种类型最后一次出现的周序号 (-1表示从未出现)
    private final Map<WeekType, Integer> lastSeenWeeks;

    // 衰减系数 - 控制恢复速度
    private static final double DECAY_RATE = 0.3;

    // 随机源（TIMETABLE 通道注入）
    private final java.util.Random random;

    public WeekTypeGenerator() {
        this(new java.util.Random());
    }

    /** 注入 Random 版（由 TimetableSystem 传导 TIMETABLE 通道）。 */
    public WeekTypeGenerator(java.util.Random random) {
        this.baseWeights = new EnumMap<>(WeekType.class);
        this.lastSeenWeeks = new EnumMap<>(WeekType.class);
        this.random = random != null ? random : new java.util.Random();

        // 设置初始权重 (BALANCED 和 NORMAL 出现概率较高)
        baseWeights.put(WeekType.BALANCED_WEEK, 1.0);
        baseWeights.put(WeekType.SCIENCE_WEEK, 1.5);
        baseWeights.put(WeekType.ARTS_WEEK, 1.5);
        baseWeights.put(WeekType.SELF_STUDY_WEEK, 0.6);
        baseWeights.put(WeekType.DISTURBANCE_WEEK, 1.0);
        baseWeights.put(WeekType.QUIZ_WEEK, 0.5);
        baseWeights.put(WeekType.RANDOM_WEEK, 0.4);

        // 初始化所有类型从未出现
        for (WeekType wt : WeekType.values()) {
            lastSeenWeeks.put(wt, -1);
        }
    }

    /**
     * 指数衰减函数
     * @param weeksSinceSeen 距上次出现的周数 (-1表示从未出现)
     * @return 衰减系数 [0.0 ~ 1.0]
     * 
     * 规则:
     * - 从未出现: 返回1.0 (无衰减)
     * - 刚刚出现(0周): 返回0.1 (大幅降低)
     * - 1~2周: 缓慢恢复
     * - 3~5周: 继续恢复
     * - 5周+: 完全恢复(1.0)
     */
    public double decayWeight(int weeksSinceSeen) {
        if (weeksSinceSeen < 0) {
            return 1.0;  // 从未出现,无衰减
        }
        if (weeksSinceSeen == 0) {
            return 0.1;  // 刚出现过,大幅降低
        }
        if (weeksSinceSeen >= 5) {
            return 1.0;  // 完全恢复
        }
        // 指数恢复: 1 - 0.9 * e^(-rate * weeks)
        return 1.0 - 0.9 * Math.exp(-DECAY_RATE * weeksSinceSeen);
    }

    /**
     * 根据当前周序号和历史信息,加权随机选择下一个WeekType
     * @param currentWeek 当前周序号
     * @return 选中的WeekType
     */
    public WeekType next(int currentWeek) {
        // 计算每种类型的当前有效权重
        Map<WeekType, Double> effectiveWeights = new EnumMap<>(WeekType.class);
        double totalWeight = 0.0;

        for (WeekType wt : WeekType.values()) {
            double base = baseWeights.getOrDefault(wt, 0.5);
            int lastSeen = lastSeenWeeks.getOrDefault(wt, -1);
            int weeksSince = (lastSeen < 0) ? -1 : (currentWeek - lastSeen);
            double decay = decayWeight(weeksSince);
            double effective = base * decay;
            effectiveWeights.put(wt, effective);
            totalWeight += effective;
        }

        // 加权随机选择
        double rand = random.nextDouble() * totalWeight;
        double cumulative = 0.0;

        WeekType selected = WeekType.BALANCED_WEEK;  // 默认值
        for (WeekType wt : WeekType.values()) {
            cumulative += effectiveWeights.get(wt);
            if (rand <= cumulative) {
                selected = wt;
                break;
            }
        }

        // 更新历史记录
        lastSeenWeeks.put(selected, currentWeek);

        return selected;
    }

    /**
     * 获取基础权重映射(供外部查询)
     */
    public Map<WeekType, Double> getBaseWeights() {
        return Collections.unmodifiableMap(baseWeights);
    }

    /**
     * 设置基础权重(可动态调整)
     */
    public void setBaseWeight(WeekType type, double weight) {
        baseWeights.put(type, Math.max(0.0, weight));
    }

    /**
     * 获取上次出现的周序号
     */
    public int getLastSeen(WeekType type) {
        return lastSeenWeeks.getOrDefault(type, -1);
    }
}
