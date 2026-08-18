package deviation.engine;

import deviation.model.NpcProfile;
import deviation.model.Student;
import deviation.model.StudentTier;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * PopulationEvolutionLayer：宏观"群体层级分布"演化模拟 utility（实验性，不接 production）。
 *
 * 职责（仅宏观分布，非个体状态）：
 *  - 观察每次考试的 effectiveTier 分布，缓慢漂移各层级比例（tierWeights）
 *  - tierWeights 只描述"整个竞争环境中各层级人数比例的宏观变化"，绝不写回任何 StudentTier。
 *
 * 明确边界：
 *  - 本类是 instance 状态（每个实验/未来代际各自独立，互不污染）
 *  - 不调用 student.setTier(...)；不修改 effectiveTier、totalScore、SubjectState
 *  - 当前固定 20 周班级在启动时已生成全部 NPC，且没有系统读取 tierWeights，
 *    因此它不具备生产消费者，已退出正式 weekly flow（ExamEngine 不再调用 evolve）。
 *  - 未来接入场景：多班级、新生生成、学校人口模拟再做实例化消费。
 *
 * 概率不变量：所有 weight >= 0、<= 1、总和 ≈ 1（统一经 normalizeWeights 归一化，不散落 clamp）。
 */
public final class PopulationEvolutionLayer {

    /** 观察窗口大小（最近 N 次考试） */
    private static final int OBSERVATION_WINDOW = 8;

    /** 漂移速度（每次更新的权重变化率） */
    private static final double DRIFT_SPEED = 0.02;

    /** 各层级比例下界（防止消失） */
    private static final double MIN_TIER_RATIO = 0.03;

    /** 各层级比例上界（防止垄断） */
    private static final double MAX_TIER_RATIO = 0.40;

    /** 独立演化上下文（instance，避免 Game A/B 污染） */
    private final EvolutionContext context;

    public PopulationEvolutionLayer() {
        this.context = new EvolutionContext();
    }

    /**
     * 群体演化：观察当前考试结果，更新长期分布趋势。
     * 仅处理宏观分布；绝不修改任何 Student 的 tier / 分数 / 学业。
     */
    public void evolve(List<Student> students, int examWeek) {
        if (students == null || students.isEmpty()) return;

        // 1. 记录当前 effectiveTier 分布
        Map<StudentTier, Integer> tierCounts = new EnumMap<>(StudentTier.class);
        for (StudentTier t : StudentTier.values()) tierCounts.put(t, 0);

        for (Student s : students) {
            StudentTier effectiveTier = EffectiveTierResolver.resolve(s);
            tierCounts.put(effectiveTier, tierCounts.getOrDefault(effectiveTier, 0) + 1);
        }

        // 转换为比例
        int n = students.size();
        Map<StudentTier, Double> currentRatios = new EnumMap<>(StudentTier.class);
        for (StudentTier t : StudentTier.values()) {
            currentRatios.put(t, tierCounts.getOrDefault(t, 0) * 1.0 / n);
        }
        context.examHistory.add(currentRatios);

        // 2. 观察窗口未足够，暂不演化
        if (context.examHistory.size() < 3) return;

        // 3. 趋势：最近 window 次均值 vs 更早均值
        List<Map<StudentTier, Double>> history = context.examHistory;
        int recentCount = Math.min(OBSERVATION_WINDOW, history.size());
        int olderCount = history.size() - recentCount;

        Map<StudentTier, Double> recentAvg = averageLast(history, recentCount);
        Map<StudentTier, Double> olderAvg = olderCount > 0 ? averageLast(history, olderCount) : getBaselineRatios();

        // 4. 漂移方向
        Map<StudentTier, Double> drift = new EnumMap<>(StudentTier.class);
        for (StudentTier t : StudentTier.values()) {
            double recent = recentAvg.getOrDefault(t, 0.0);
            double older = olderAvg.getOrDefault(t, 0.0);
            drift.put(t, recent - older);
        }

        // 5. 向趋势方向缓慢漂移（边界保护）
        for (StudentTier t : StudentTier.values()) {
            double adjustment = drift.getOrDefault(t, 0.0) * DRIFT_SPEED;
            double newWeight = context.tierWeights.get(t) + adjustment;
            newWeight = Math.max(MIN_TIER_RATIO, Math.min(MAX_TIER_RATIO, newWeight));
            context.tierWeights.put(t, newWeight);
        }

        // 6. 统一归一化（保证总和 = 1.0）
        normalizeWeights(context.tierWeights);

        context.lastEvolutionWeek = examWeek;
    }

    /** 获取当前 tier 分布权重（不可修改视图）。仅供未来宏观系统 / 未来代际生成实例化消费。 */
    public Map<StudentTier, Double> getTierWeights() {
        return Collections.unmodifiableMap(context.tierWeights);
    }

    /**
     * 根据当前演化权重，为 NpcProfile 分配概率修正。
     * 当前无生产消费者（NPC 启动时已生成），保留供未来代际生成使用。
     */
    public double getProfileWeight(NpcProfile profile) {
        if (profile == null) return 1.0;

        StudentTier targetTier = StudentTier.fromProfile(profile);
        Map<StudentTier, Double> weights = context.tierWeights;
        double baseline = getBaselineRatios().getOrDefault(targetTier, 0.1);
        double current = weights.getOrDefault(targetTier, baseline);

        return current / baseline;
    }

    /** 恢复默认分布（测试用；生产不应依赖全局 reset，而是使用新 instance）。 */
    public void reset() {
        context.tierWeights.clear();
        context.tierWeights.putAll(getBaselineRatios());
        context.examHistory.clear();
        context.lastEvolutionWeek = -1;
    }

    private static Map<StudentTier, Double> getBaselineRatios() {
        Map<StudentTier, Double> baseline = new EnumMap<>(StudentTier.class);
        baseline.put(StudentTier.TOP,      0.10);
        baseline.put(StudentTier.MID_HIGH, 0.20);
        baseline.put(StudentTier.MID,      0.45);
        baseline.put(StudentTier.LOW,      0.10);
        baseline.put(StudentTier.SPECIAL,  0.15);
        return baseline;
    }

    private static Map<StudentTier, Double> averageLast(List<Map<StudentTier, Double>> history, int count) {
        Map<StudentTier, Double> sum = new EnumMap<>(StudentTier.class);
        for (StudentTier t : StudentTier.values()) sum.put(t, 0.0);

        int start = Math.max(0, history.size() - count);
        int actualCount = history.size() - start;
        for (int i = start; i < history.size(); i++) {
            Map<StudentTier, Double> exam = history.get(i);
            for (StudentTier t : StudentTier.values()) {
                sum.put(t, sum.get(t) + exam.getOrDefault(t, 0.0));
            }
        }

        Map<StudentTier, Double> avg = new EnumMap<>(StudentTier.class);
        for (StudentTier t : StudentTier.values()) {
            avg.put(t, sum.get(t) / actualCount);
        }
        return avg;
    }

    /** 唯一的归一化入口：保证总和 ≈ 1，使其满足概率不变量。 */
    private static void normalizeWeights(Map<StudentTier, Double> weights) {
        double total = 0.0;
        for (double v : weights.values()) total += v;
        if (total <= 0) return;
        for (Map.Entry<StudentTier, Double> e : weights.entrySet()) {
            e.setValue(e.getValue() / total);
        }
    }

    /** 演化上下文（instance 持有） */
    static final class EvolutionContext {
        final Map<StudentTier, Double> tierWeights;
        final List<Map<StudentTier, Double>> examHistory;
        int lastEvolutionWeek;

        EvolutionContext() {
            this.tierWeights = new EnumMap<>(getBaselineRatios());
            this.examHistory = new ArrayList<>();
            this.lastEvolutionWeek = -1;
        }
    }
}