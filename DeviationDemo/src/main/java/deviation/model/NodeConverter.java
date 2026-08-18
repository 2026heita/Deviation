package deviation.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 节点转换器
 * 将各种旧节点结构转换为统一的 UnifiedNode
 */
public class NodeConverter {

    /**
     * 从 GrowthNode 转换为 UnifiedNode（用于观察树和方法树）
     */
    public static UnifiedNode fromGrowthNode(GrowthNode growthNode, String treeType) {
        UnifiedNode node = new UnifiedNode(
            growthNode.getId(),
            growthNode.getName(),
            growthNode.getLayer(),
            treeType
        );

        node.setDisplayName(growthNode.getDisplayName());
        node.setDescription(growthNode.getDescription());
        node.setEffectDescription(growthNode.getEffectDescription());
        node.setRequiredProgress(growthNode.getRequiredWeeks());
        node.setProgress(growthNode.getProgressWeeks());
        node.setCompleted(growthNode.isCompleted());
        node.setVisibilityLevel(2); // 完全可见

        // 添加前置条件
        for (String prereq : growthNode.getPrerequisites()) {
            node.addPrerequisite(prereq);
        }

        // 转换修饰符为 effects
        Map<String, Double> modifiers = growthNode.getModifiers();
        if (modifiers != null) {
            for (Map.Entry<String, Double> entry : modifiers.entrySet()) {
                // 将 double 转换为 int（放大100倍）
                node.addEffect(entry.getKey(), (int)(entry.getValue() * 100));
            }
        }

        // 存储特性作为 metadata
        List<String> features = growthNode.getUnlockedFeatures();
        if (features != null && !features.isEmpty()) {
            node.addMetadata("features", new ArrayList<>(features));
        }

        return node;
    }

    /**
     * 批量转换 GrowthNode 列表
     */
    public static List<UnifiedNode> fromGrowthNodeList(List<GrowthNode> growthNodes, String treeType) {
        List<UnifiedNode> result = new ArrayList<>();
        if (growthNodes == null) {
            return result;
        }
        for (GrowthNode growthNode : growthNodes) {
            result.add(fromGrowthNode(growthNode, treeType));
        }
        return result;
    }

    /**
     * 从 Map<String, GrowthNode> 转换为 List<UnifiedNode>
     */
    public static List<UnifiedNode> fromGrowthNodeMap(Map<String, GrowthNode> growthNodeMap, String treeType) {
        List<UnifiedNode> result = new ArrayList<>();
        if (growthNodeMap == null) {
            return result;
        }
        for (GrowthNode growthNode : growthNodeMap.values()) {
            result.add(fromGrowthNode(growthNode, treeType));
        }
        return result;
    }

    /**
     * 为自我系创建占位节点
     */
    public static UnifiedNode createIdentityNode(String id, String name, int layer) {
        UnifiedNode node = new UnifiedNode(id, name, layer, "identity");
        node.setDescription("自我系节点 - " + name);
        node.setEffectDescription("人格发展效果");
        node.setVisibilityLevel(0); // 默认未知
        node.addEffect("identity_strength", 0);
        return node;
    }

    /**
     * 为阴影系创建占位节点
     */
    public static UnifiedNode createShadowNode(String id, String name, int layer) {
        UnifiedNode node = new UnifiedNode(id, name, layer, "shadow");
        node.setDescription("阴影系节点 - " + name);
        node.setEffectDescription("内心探索效果");
        node.setVisibilityLevel(0); // 默认未知
        node.addEffect("shadow_power", 0);
        return node;
    }
}
