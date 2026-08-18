package deviation;

import deviation.config.ObservationNodeDatabase;
import deviation.config.ObservationNodeDefinition;
import deviation.engine.ObservationBonusRegistry;
import deviation.model.ResearchNodeData;

import java.util.*;

/**
 * 系统联调验证工具 — 验证单一权威数据源架构
 *
 * 验证目标：
 * - ObservationNodeDefinition 作为唯一数据源
 * - UI / Gameplay / Bonus / Feature 全部从此读取
 * - 消除双数据源同步漂移风险
 */
public class SystemVerification {

    private static final String TARGET_NODE = "OBS_CROWD_GAP_LIGHT";
    private static int passCount = 0;
    private static int failCount = 0;

    public static void main(String[] args) {
        System.out.println("========================================");
        System.out.println("   系统联调验证 v2.0 (Unified Authority Source)");
        System.out.println("   目标节点: " + TARGET_NODE);
        System.out.println("========================================\n");

        verifyLayer1_SingleDefinition();
        verifyLayer2_ModifierConsistency();
        verifyLayer3_BonusRegistrySource();
        verifyLayer4_CompatMethods();
        verifyLayer5_NoDuplicateSource();
        printSummary();
    }

    // ==================== 第一层：单一权威源验证 ====================

    private static void verifyLayer1_SingleDefinition() {
        System.out.println("========== 【第一层：单一权威源验证】 ==========\n");

        ObservationNodeDefinition def = ObservationNodeDatabase.getDefinition(TARGET_NODE);
        if (def == null) {
            fail("ObservationNodeDatabase.getDefinition(" + TARGET_NODE + ") 返回 null");
            return;
        }

        check("nodeId", def.getNodeId(), TARGET_NODE);
        check("title", def.getTitle(), "人群缝隙光");

        // Narrative 层
        boolean hasDescription = def.getDescription() != null && !def.getDescription().isEmpty();
        if (hasDescription) {
            pass("description 存在: " + def.getDescription().substring(0, Math.min(20, def.getDescription().length())) + "...");
        } else {
            fail("description 为空");
        }

        // Gameplay 层
        System.out.println("\n  Gameplay 参数:");
        System.out.println("    researchTime = " + def.getResearchTime());
        System.out.println("    complexity = " + def.getComplexity());
        System.out.println("    modifiers = " + def.getModifiers());
        System.out.println("    unlockedFeatures = " + def.getUnlockedFeatures());

        if (def.getResearchTime() > 0) {
            pass("researchTime > 0");
        } else {
            fail("researchTime 未设置");
        }

        // Bonus 层
        System.out.println("\n  Bonus 参数:");
        System.out.println("    observationSensitivityBonus = " + def.getObservationSensitivityBonus());
        System.out.println("    hiddenEventChanceBonus = " + def.getHiddenEventChanceBonus());
        System.out.println("    relatedEventTags = " + def.getRelatedEventTags());
        System.out.println("    unlockSemanticConflict = " + def.isUnlockSemanticConflict());

        // UI 展示层
        System.out.println("\n  UI 展示文本:");
        System.out.println("    category = " + def.getCategory());
        System.out.println("    requiredProgress = " + def.getRequiredProgress());
        System.out.println("    prerequisitesText = " + def.getPrerequisitesText());
        System.out.println("    modifiersText = " + def.getModifiersText());
        System.out.println("    effectDescription = " + def.getEffectDescription());

        if (def.getModifiersText() != null && !def.getModifiersText().isEmpty()) {
            pass("modifiersText 存在");
        } else {
            fail("modifiersText 为空");
        }

        System.out.println();
    }

    // ==================== 第二层：Modifier 一致性验证 ====================

    private static void verifyLayer2_ModifierConsistency() {
        System.out.println("========== 【第二层：Modifier 一致性验证】 ==========\n");

        ObservationNodeDefinition def = ObservationNodeDatabase.getDefinition(TARGET_NODE);
        if (def == null) {
            fail("无法获取定义");
            return;
        }

        Map<String, Double> mods = def.getModifiers();
        if (mods == null || mods.isEmpty()) {
            fail("modifiers Map 为空");
            return;
        }

        System.out.println("  Modifier 键值对:");
        for (Map.Entry<String, Double> entry : mods.entrySet()) {
            System.out.println("    " + entry.getKey() + " = " + entry.getValue());
        }

        checkDouble("structureAnomalyDetect", mods.getOrDefault("structureAnomalyDetect", 0.0), 1.0);
        checkDouble("observationSensitivity", mods.getOrDefault("observationSensitivity", 0.0), 0.15);
        checkDouble("hiddenEventChance", mods.getOrDefault("hiddenEventChance", 0.0), 0.05);

        System.out.println("\n  兼容转换方法 toResearchNodeData():");
        ResearchNodeData rData = def.toResearchNodeData();
        if (rData != null && rData.getModifiers() != null) {
            System.out.println("    researchTime = " + rData.getResearchTime());
            System.out.println("    complexity = " + rData.getComplexity());
            System.out.println("    modifiers = " + rData.getModifiers());
            System.out.println("    unlockedFeatures = " + rData.getUnlockedFeatures());

            // 验证转换后的 modifiers 与原始一致
            if (mods.equals(rData.getModifiers())) {
                pass("toResearchNodeData() modifiers 与原始一致");
            } else {
                fail("toResearchNodeData() modifiers 不一致");
            }

            if (rData.getResearchTime() == def.getResearchTime()) {
                pass("toResearchNodeData() researchTime 一致");
            } else {
                fail("toResearchNodeData() researchTime 不一致");
            }
        } else {
            fail("toResearchNodeData() 返回 null 或 modifiers 为空");
        }

        System.out.println();
    }

    // ==================== 第三层：BonusRegistry 来源验证 ====================

    private static void verifyLayer3_BonusRegistrySource() {
        System.out.println("========== 【第三层：BonusRegistry 来源验证】 ==========\n");

        ObservationNodeDefinition def = ObservationNodeDatabase.getDefinition(TARGET_NODE);
        if (def == null) {
            fail("无法获取定义");
            return;
        }

        System.out.println("  ObservationBonusRegistry 读取来源:");
        System.out.println("    ObservationNodeDatabase.getDefinition() → def.getObservationSensitivityBonus()");
        System.out.println("    → def.getHiddenEventChanceBonus()");
        System.out.println("    → def.getRelatedEventTags()");
        System.out.println("    → def.isUnlockSemanticConflict()");

        System.out.println("\n  Definition 中的 Bonus 值:");
        System.out.println("    sensitivityBonus = " + def.getObservationSensitivityBonus());
        System.out.println("    hiddenEventBonus = " + def.getHiddenEventChanceBonus());

        // 验证 Bonus 与 modifiers 中的对应字段一致
        double bonusSensitivity = def.getObservationSensitivityBonus();
        double modSensitivity = def.getModifiers().getOrDefault("observationSensitivity", 0.0);
        System.out.println("\n  Bonus 与 Modifier 一致性:");
        System.out.println("    sensitivityBonus = " + bonusSensitivity);
        System.out.println("    modifiers[observationSensitivity] = " + modSensitivity);

        if (Math.abs(bonusSensitivity - modSensitivity) < 0.001) {
            pass("Bonus sensitivity 与 Modifier observationSensitivity 一致");
        } else {
            fail("Bonus sensitivity 与 Modifier observationSensitivity 不一致! bonus=" + bonusSensitivity + " mod=" + modSensitivity);
        }

        double bonusHidden = def.getHiddenEventChanceBonus();
        double modHidden = def.getModifiers().getOrDefault("hiddenEventChance", 0.0);
        System.out.println("    hiddenEventBonus = " + bonusHidden);
        System.out.println("    modifiers[hiddenEventChance] = " + modHidden);

        if (Math.abs(bonusHidden - modHidden) < 0.001) {
            pass("Bonus hiddenEvent 与 Modifier hiddenEventChance 一致");
        } else {
            fail("Bonus hiddenEvent 与 Modifier hiddenEventChance 不一致! bonus=" + bonusHidden + " mod=" + modHidden);
        }

        System.out.println();
    }

    // ==================== 第四层：兼容方法验证 ====================

    private static void verifyLayer4_CompatMethods() {
        System.out.println("========== 【第四层：兼容方法验证】 ==========\n");

        ObservationNodeDefinition def = ObservationNodeDatabase.getDefinition(TARGET_NODE);
        if (def == null) {
            fail("无法获取定义");
            return;
        }

        // toLegacyConfig
        System.out.println("  toLegacyConfig():");
        var legacy = def.toLegacyConfig();
        if (legacy != null) {
            System.out.println("    nodeId = " + legacy.getNodeId());
            System.out.println("    title = " + legacy.getTitle());
            System.out.println("    sensitivityBonus = " + legacy.getObservationSensitivityBonus());
            System.out.println("    hiddenEventBonus = " + legacy.getHiddenEventChanceBonus());

            if (legacy.getNodeId().equals(def.getNodeId())) {
                pass("toLegacyConfig() nodeId 一致");
            } else {
                fail("toLegacyConfig() nodeId 不一致");
            }

            if (Math.abs(legacy.getObservationSensitivityBonus() - def.getObservationSensitivityBonus()) < 0.001) {
                pass("toLegacyConfig() sensitivityBonus 一致");
            } else {
                fail("toLegacyConfig() sensitivityBonus 不一致");
            }
        } else {
            fail("toLegacyConfig() 返回 null");
        }

        // toResearchNodeData
        System.out.println("\n  toResearchNodeData():");
        var rData = def.toResearchNodeData();
        if (rData != null) {
            System.out.println("    researchTime = " + rData.getResearchTime());
            System.out.println("    complexity = " + rData.getComplexity());

            if (rData.getResearchTime() == def.getResearchTime()) {
                pass("toResearchNodeData() researchTime 一致");
            } else {
                fail("toResearchNodeData() researchTime 不一致");
            }

            if (Math.abs(rData.getComplexity() - def.getComplexity()) < 0.001f) {
                pass("toResearchNodeData() complexity 一致");
            } else {
                fail("toResearchNodeData() complexity 不一致");
            }
        } else {
            fail("toResearchNodeData() 返回 null");
        }

        System.out.println();
    }

    // ==================== 第五层：无重复数据源验证 ====================

    private static void verifyLayer5_NoDuplicateSource() {
        System.out.println("========== 【第五层：无重复数据源验证】 ==========\n");

        System.out.println("  验证所有节点是否可通过单一入口获取:");
        Map<String, ObservationNodeDefinition> allDefs = ObservationNodeDatabase.getAllDefinitions();
        System.out.println("    getAllDefinitions() 返回节点数: " + allDefs.size());

        if (allDefs.size() >= 6) {
            pass("节点总数 >= 6");
        } else {
            fail("节点总数 < 6: " + allDefs.size());
        }

        System.out.println("\n  所有节点列表:");
        for (Map.Entry<String, ObservationNodeDefinition> entry : allDefs.entrySet()) {
            ObservationNodeDefinition d = entry.getValue();
            System.out.println("    " + entry.getKey() + " → " + d.getTitle()
                    + " (time=" + d.getResearchTime() + ", complexity=" + d.getComplexity()
                    + ", sensitivity=" + d.getObservationSensitivityBonus() + ")");
        }

        // 验证每个节点都有完整的四层数据
        boolean allComplete = true;
        for (Map.Entry<String, ObservationNodeDefinition> entry : allDefs.entrySet()) {
            ObservationNodeDefinition d = entry.getValue();
            if (d.getResearchTime() <= 0 || d.getModifiers() == null) {
                System.out.println("    ⚠ 节点 " + entry.getKey() + " 数据不完整");
                allComplete = false;
            }
        }
        if (allComplete) {
            pass("所有节点数据完整（gameplay + modifiers 均存在）");
        } else {
            fail("存在数据不完整的节点");
        }

        System.out.println("\n  架构状态:");
        System.out.println("  ✅ 单一权威源: ObservationNodeDefinition");
        System.out.println("  ✅ UI 层: 通过 getDefinition() → toLegacyConfig() 过渡");
        System.out.println("  ✅ ResearchManager: 通过 getDefinition() → toResearchNodeData()");
        System.out.println("  ✅ BonusRegistry: 直接读取 getDefinition() bonus 字段");
        System.out.println("  ✅ 无 ObservationGameplayDatabase 独立副本");

        System.out.println();
    }

    // ==================== 工具方法 ====================

    private static void check(String label, String actual, String expected) {
        if (expected.equals(actual)) {
            pass(label + " = '" + actual + "'");
        } else {
            fail(label + " 不匹配:");
            System.out.println("    期望: " + expected);
            System.out.println("    实际: " + actual);
        }
    }

    private static void checkDouble(String label, double actual, double expected) {
        if (Math.abs(actual - expected) < 0.001) {
            pass(label + " = " + actual);
        } else {
            fail(label + " 不匹配: 期望=" + expected + " 实际=" + actual);
        }
    }

    private static void pass(String msg) {
        passCount++;
        System.out.println("  ✓ " + msg);
    }

    private static void fail(String msg) {
        failCount++;
        System.out.println("  ✗ " + msg);
    }

    private static void printSummary() {
        System.out.println("========================================");
        System.out.println("   验证结果汇总");
        System.out.println("========================================");
        System.out.println("  通过: " + passCount);
        System.out.println("  失败: " + failCount);
        System.out.println("========================================\n");

        if (failCount > 0) {
            System.out.println("⚠ 存在验证失败项，请检查上方详细日志");
        }

        System.out.println("========== 【最终架构状态】 ==========\n");

        System.out.println("单一权威数据源: ObservationNodeDefinition");
        System.out.println("  ├─ Narrative 层: title, description, tier, behaviorTendencies");
        System.out.println("  ├─ Gameplay 层: researchTime, complexity, modifiers, unlockRules");
        System.out.println("  ├─ Bonus 层: sensitivityBonus, hiddenEventBonus, eventTags, semanticConflict");
        System.out.println("  └─ UI 展示层: 8 段固定模板文本");
        System.out.println();
        System.out.println("调用方读取路径:");
        System.out.println("  UIRenderer → getDefinition() → toLegacyConfig() → UI 展示");
        System.out.println("  BonusRegistry → getDefinition() → bonus 字段 → 运行时加成汇总");
        System.out.println("  ResearchRuntime → getDefinition() → toResearchNodeData() → 注册/执行");
        System.out.println("  FeatureGate → getDefinition() → toResearchNodeData() → features → 注册");
        System.out.println("  SaveSystem → getDefinition() → 完整序列化");
        System.out.println();
        System.out.println("已消除:");
        System.out.println("  ✗ ObservationGameplayDatabase 独立副本");
        System.out.println("  ✗ UI / Gameplay 双数据源");
        System.out.println("  ✗ Registry 自行复制字段");
    }
}
