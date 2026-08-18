package deviation.test;

import deviation.config.ObservationNodeConfig;
import deviation.config.ObservationNodeDatabase;

public class NodeConfigTest {

    public static void main(String[] args) {
        System.out.println("=============================================");
        System.out.println("节点配置系统验证");
        System.out.println("=============================================\n");

        // 验证配置初始化（自动通过 static 块）
        
        System.out.println("--- 验收 1: 配置加载验证");
        System.out.println("  节点总数: " + ObservationNodeDatabase.getConfigCount());

        // 验收 2: 验证所有6个节点配置
        System.out.println("\n--- 验收 2: 所有节点配置检查");
        
        String[] expectedNodes = {
                "OBS_RAINY_BLANK",
                "OBS_CROWD_GAP_LIGHT",
                "OBS_IGNORED_MOMENT",
                "OBS_EYE_CONTACT",
                "OBS_MEMORY_DEVIATION",
                "OBS_ANSWER_UNNAMED"
        };

        boolean allLoaded = true;
        
        for (String nodeId : expectedNodes) {
            boolean hasConfig = ObservationNodeDatabase.hasConfig(nodeId);
            System.out.println("  " + nodeId + ": " + (hasConfig ? "[OK] Loaded" : "[ERROR] Missing"));
            if (!hasConfig) {
                allLoaded = false;
            } else {
                // 验证配置内容
                ObservationNodeConfig config = ObservationNodeDatabase.getConfig(nodeId);
                System.out.println("    Title: " + config.getTitle());
                System.out.println("    Category: " + config.getCategory());
                System.out.println("    Effect: " + config.getEffectDescription());
            }
        }

        // 验收 3: 特殊功能验证
        System.out.println("\n--- Acceptance 3: Special feature check");
        ObservationNodeConfig memoryDeviation = ObservationNodeDatabase.getConfig("OBS_MEMORY_DEVIATION");
        System.out.println("  OBS_MEMORY_DEVIATION unlockSemanticConflict: " + 
                          (memoryDeviation.isUnlockSemanticConflict() ? "[OK] Enabled" : "[ERROR] Disabled"));

        // 验收 4: 事件标签验证
        System.out.println("\n--- Acceptance 4: Event tags check");
        ObservationNodeConfig rainyBlank = ObservationNodeDatabase.getConfig("OBS_RAINY_BLANK");
        System.out.println("  OBS_RAINY_BLANK related events: " + rainyBlank.getRelatedEventTags());
        System.out.println("  Tag count: " + rainyBlank.getRelatedEventTags().size());

        // 最终验收
        System.out.println("\n=============================================");
        if (allLoaded) {
            System.out.println("[OK] Node configuration system verified!");
        } else {
            System.out.println("[ERROR] Some nodes are missing!");
        }
        System.out.println("=============================================\n");
    }
}
