package deviation.engine;

/**
 * 功能门控层（Feature Gate Layer）
 *
 * 核心原则：
 * - 未研发 = 功能不存在（系统逻辑不执行、数据不生成）
 * - 研发完成 = 系统真正开放能力
 * - 节点是"玩法扩展"，不是"生存许可证"（不阻断主流程）
 *
 * 门控范围：
 * - UI 入口是否可见
 * - 运行时数据是否生成
 * - 功能是否可被调用
 */
public class FeatureGate {

    private final FeatureRuntimeState featureRuntime;

    public FeatureGate(FeatureRuntimeState featureRuntime) {
        this.featureRuntime = featureRuntime;
    }

    /** 基础观察系统是否可用 */
    public boolean isObservationSystemEnabled() {
        return featureRuntime.hasFeature("base_observation_system");
    }

    /** 环境变化记录是否可用 */
    public boolean isEnvChangeRecordEnabled() {
        return featureRuntime.hasFeature("env_change_record");
    }

    /** 行为偏移感知是否可用 */
    public boolean isBehaviorDeviationDetectEnabled() {
        return featureRuntime.hasFeature("behavior_deviation_detect");
    }

    /** 通用门控检查 */
    public boolean isFeatureEnabled(String featureId) {
        return featureRuntime.hasFeature(featureId);
    }

    /** 门控执行：如果功能未解锁，执行 fallback 操作并返回 false */
    public boolean requireFeature(String featureId, Runnable fallback) {
        if (featureRuntime.hasFeature(featureId)) {
            return true;
        }
        if (fallback != null) {
            fallback.run();
        }
        return false;
    }
}
