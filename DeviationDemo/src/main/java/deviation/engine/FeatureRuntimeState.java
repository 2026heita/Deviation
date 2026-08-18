package deviation.engine;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * 功能运行时状态（Feature Runtime Layer）
 *
 * 职责：
 * - 管理所有已解锁功能（unlockedFeatures）
 * - 提供 hasFeature(featureId) 查询接口
 * - 让系统能够判断某功能是否真正已解锁
 */
public class FeatureRuntimeState {

    private final Set<String> unlockedFeatures;

    public FeatureRuntimeState() {
        this.unlockedFeatures = new HashSet<>();
    }

    /** 注册单个已解锁功能 */
    public void registerFeature(String featureId) {
        if (featureId != null && !featureId.isEmpty()) {
            unlockedFeatures.add(featureId);
            System.out.println("[FeatureRuntime] registered feature: " + featureId);
        }
    }

    /** 批量注册已解锁功能 */
    public void registerFeatures(java.util.List<String> features) {
        if (features == null || features.isEmpty()) return;
        for (String featureId : features) {
            registerFeature(featureId);
        }
    }

    /** 判断某功能是否已解锁 */
    public boolean hasFeature(String featureId) {
        return unlockedFeatures.contains(featureId);
    }

    /** 获取所有已解锁功能 */
    public Set<String> getUnlockedFeatures() {
        return Collections.unmodifiableSet(unlockedFeatures);
    }

    /** 清空所有已解锁功能（用于 FULL_REBUILD / import 前重置） */
    public void clearAll() {
        unlockedFeatures.clear();
    }

    /** 兼容旧方法 */
    void clear() {
        clearAll();
    }
}
