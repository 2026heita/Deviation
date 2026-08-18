package deviation.config;

import deviation.engine.GameEvent;
import deviation.engine.GameEventType;
import deviation.engine.EventBus;
import deviation.engine.UnlockCondition;
import deviation.engine.UnlockRuleSet;
import deviation.engine.UnlockRuleType;

import java.util.*;

/**
 * 观察节点数据库（单一权威数据源）
 *
 * 所有节点数据在此处唯一定义，禁止任何其他数据库维护副本。
 *
 * 读取规则：
 *   - UI 层 → getDefinition(nodeId).toLegacyConfig()
 *   - ResearchManager → getDefinition(nodeId).toResearchNodeData()
 *   - ObservationBonusRegistry → getDefinition(nodeId) 直接读取 Bonus 字段
 *   - ObservationTreeEngine → getDefinition(nodeId).toResearchNodeData()
 */
public class ObservationNodeDatabase {

    /** 静态定义层 */
    private static final Map<String, ObservationNodeDefinition> DEFINITIONS = new LinkedHashMap<>();

    /** 运行时实例层 — UI 实际读取来源 */
    private static Map<String, ObservationNodeDefinition> runtimeDefinitions = new LinkedHashMap<>();

    /** 配置版本号 */
    private static volatile int configVersion = 0;

    /** EventBus 引用 */
    private static EventBus eventBusRef = null;

    public static void setEventBus(EventBus bus) {
        eventBusRef = bus;
    }

    static {
        initializeDefinitions();
        runtimeDefinitions = deepClone(DEFINITIONS);
    }

    // ==================== 节点定义 ====================

    private static void initializeDefinitions() {
        // ========== 第一阶 ==========

        // OBS_RAINY_BLANK: 雨后空白处
        DEFINITIONS.put("OBS_RAINY_BLANK", ObservationNodeDefinition.builder("OBS_RAINY_BLANK")
                // Narrative
                .title("雨后空白处")
                .description("在排名之外，你第一次意识到别人也在移动。")
                .shortHint("基础观察入口节点，提供初始感知能力。")
                .unlockHint("基础观察系统 / 环境变化记录 / 行为偏移感知")
                .functionType("认知基准建立节点（Baseline Perception Node）")
                .coreRole("建立「环境非静态性」的基础认知模型")
                .tierName("第一阶")
                .behaviorTendencies(Arrays.asList(
                    "静态参照系统开始失效",
                    "注意力从「结果锚点」转向「过程流动」",
                    "背景信息被重新识别为有效信号",
                    "环境变化被纳入基础感知范围"
                ))
                // Gameplay
                .researchTime(1)
                .complexity(0.1f)
                .unlockRules(null)
                .unlockedFeatures(Arrays.asList("base_observation_system", "env_change_record", "behavior_deviation_detect"))
                .modifiers(new HashMap<String, Double>() {{
                    put("observationSensitivity", 0.10);
                    put("envChangeIdentifySpeed", 0.05);
                }})
                // Bonus
                .observationSensitivityBonus(0.10)
                .hiddenEventChanceBonus(0)
                .confidenceBonus(1.0)
                .relatedEventTag("movement")
                .relatedEventTag("position_change")
                .relatedEventTag("trajectory_shift")
                .unlockSemanticConflict(false)
                // UI
                .category("observation")
                .requiredProgress(1)
                .prerequisitesText("无")
                .effectDescription("解锁基础观察系统（允许进入观察类界面）\n解锁环境变化记录功能（允许记录环境变化信息）\n解锁行为偏移感知模块（允许检测非固定行为变化）\n观察敏感度 +10%\n环境变化识别速度 +5%")
                .unlockedFeaturesText("解锁基础观察系统（允许进入观察类界面）\n解锁环境变化记录功能（允许记录环境变化信息）\n解锁行为偏移感知模块（允许检测非固定行为变化）")
                .modifiersText("观察敏感度 +10%\n环境变化识别速度 +5%")
                .researchTimeText("1周")
                .costText("无")
                .lockoutText("无法使用基础观察系统相关功能\n无法记录环境变化\n无法启用行为偏移感知模块")
                .build()
        );

        // OBS_CROWD_GAP_LIGHT: 人群缝隙光
        DEFINITIONS.put("OBS_CROWD_GAP_LIGHT", ObservationNodeDefinition.builder("OBS_CROWD_GAP_LIGHT")
                // Narrative
                .title("人群缝隙光")
                .description("你开始发现，人与人之间的排列，并不总是均匀的。")
                .shortHint("结构异常检测能力增强。")
                .unlockHint("观察模式激活：结构异常识别")
                .functionType("结构裂缝感知节点（Structural Anomaly Node）")
                .coreRole("识别结构裂缝与排列异常")
                .tierName("第一阶")
                .behaviorTendencies(Arrays.asList(
                    "更容易注意到结构中的异常变化",
                    "对人群排列中的空隙产生直觉",
                    "开始感知「结构裂缝」的存在"
                ))
                // Gameplay
                .researchTime(1)
                .complexity(0.2f)
                .unlockRules(null)
                .unlockedFeatures(Arrays.asList("growth_journal_basic", "structure_anomaly_detect", "hidden_info_capture"))
                .modifiers(new HashMap<String, Double>() {{
                    put("structureAnomalyDetect", 1.0);
                    put("observationSensitivity", 0.15);
                    put("hiddenEventChance", 0.05);
                }})
                // Bonus
                .observationSensitivityBonus(0.15)
                .hiddenEventChanceBonus(0.05)
                .confidenceBonus(0)
                .relatedEventTag("crowd")
                .relatedEventTag("abnormal")
                .relatedEventTag("structure_gap")
                .unlockSemanticConflict(false)
                // UI
                .category("structure")
                .requiredProgress(2)
                .prerequisitesText("无")
                .effectDescription("解锁成长日记基础功能（允许记录长期成长轨迹）\n解锁结构异常检测模块（允许识别群体中的异常排列）\n解锁隐藏信息捕获功能（允许发现未被直接呈现的信息）")
                .unlockedFeaturesText("解锁成长日记基础功能\n解锁结构异常检测模块\n解锁隐藏信息捕获功能")
                .modifiersText("结构异常检测 +1.0\n观察敏感度 +15%\n隐藏事件触发概率 +5%")
                .researchTimeText("1周")
                .costText("无")
                .lockoutText("无法使用成长日记相关功能\n无法识别结构异常信息\n无法捕获隐藏信息")
                .build()
        );

        // ========== 第二阶 ==========

        // OBS_IGNORED_MOMENT: 被忽略片刻（前置：人群缝隙光）
        DEFINITIONS.put("OBS_IGNORED_MOMENT", ObservationNodeDefinition.builder("OBS_IGNORED_MOMENT")
                .title("被忽略片刻")
                .description("有些异常，不出现在成绩单上。")
                .shortHint("隐藏信息捕获能力提升。")
                .unlockHint("观察模式激活：隐藏信息感知")
                .functionType("边缘信号捕获节点（Peripheral Signal Node）")
                .coreRole("增强对边缘信号与被忽略信息的捕获能力")
                .tierName("第二阶")
                .behaviorTendencies(Arrays.asList(
                    "更容易捕获被系统忽略的信息",
                    "对那些「不在视线中心」的事物产生关注",
                    "开始感知边缘信息的价值"
                ))
                .researchTime(4)
                .complexity(0.55f)
                .unlockRules(UnlockRuleSet.single(
                        new UnlockCondition(UnlockRuleType.NODE_COMPLETED, "OBS_CROWD_GAP_LIGHT")))
                .unlockedFeatures(Arrays.asList("anomaly_week_alert", "learning_gap_detect"))
                .modifiers(new HashMap<String, Double>() {{
                    put("hiddenInfoCapture", 1.5);
                }})
                .observationSensitivityBonus(0)
                .hiddenEventChanceBonus(0.15)
                .confidenceBonus(0)
                .relatedEventTag("hidden")
                .relatedEventTag("ignored")
                .relatedEventTag("missed_moment")
                .unlockSemanticConflict(false)
                .category("dynamic")
                .requiredProgress(3)
                .prerequisitesText("前置：人群缝隙光")
                .effectDescription("更容易捕获被系统忽略的信息。\n解锁异常周警报功能。\n解锁学习差距检测功能。\n隐藏信息捕获 +1.5")
                .unlockedFeaturesText("解锁异常周警报功能\n解锁学习差距检测功能")
                .modifiersText("隐藏信息捕获 +1.5")
                .researchTimeText("4周")
                .costText("无")
                .lockoutText("无法捕获边缘异常信息\n无法触发异常周警报\n无法检测学习差距")
                .build()
        );

        // OBS_EYE_CONTACT: 眼神交错后（前置：雨后空白处）
        DEFINITIONS.put("OBS_EYE_CONTACT", ObservationNodeDefinition.builder("OBS_EYE_CONTACT")
                .title("眼神交错后")
                .description("你终于看清，有人正在你视线边缘加速。")
                .shortHint("NPC 状态感知能力提升。")
                .unlockHint("观察模式激活：NPC 状态识别")
                .functionType("社会情绪解读节点（Social Emotion Node）")
                .coreRole("建立对他人内心状态与情绪波动的注意路径")
                .tierName("第二阶")
                .behaviorTendencies(Arrays.asList(
                    "更容易察觉他人的状态变化",
                    "对情绪波动和视线交汇产生反应",
                    "开始建立对「他人内心」的注意路径"
                ))
                .researchTime(4)
                .complexity(0.55f)
                .unlockRules(UnlockRuleSet.single(
                        new UnlockCondition(UnlockRuleType.NODE_COMPLETED, "OBS_RAINY_BLANK")))
                .unlockedFeatures(Arrays.asList("rising_indicator", "risk_competitor_mark"))
                .modifiers(new HashMap<String, Double>() {{
                    put("npcStatePerception", 1.5);
                }})
                .observationSensitivityBonus(0.20)
                .hiddenEventChanceBonus(0)
                .confidenceBonus(0)
                .relatedEventTag("npc_state")
                .relatedEventTag("mood_change")
                .relatedEventTag("eye_contact")
                .unlockSemanticConflict(false)
                .category("observation")
                .requiredProgress(4)
                .prerequisitesText("前置：雨后空白处")
                .effectDescription("提高对 NPC 状态变化的感知。\n解锁上升指标系统。\n解锁竞争者标记功能。\nNPC 状态感知 +1.5")
                .unlockedFeaturesText("解锁上升指标系统\n解锁竞争者标记功能")
                .modifiersText("NPC 状态感知 +1.5")
                .researchTimeText("4周")
                .costText("无")
                .lockoutText("无法识别他人状态变化\n无法激活上升指标\n无法标记竞争者")
                .build()
        );

        // ========== 第三阶 ==========

        // OBS_MEMORY_DEVIATION: 记忆偏离点（前置：眼神交错后 + 被忽略片刻）
        DEFINITIONS.put("OBS_MEMORY_DEVIATION", ObservationNodeDefinition.builder("OBS_MEMORY_DEVIATION")
                .title("记忆偏离点")
                .description("结果第一次开始解释自己。")
                .shortHint("语义冲突检测激活。")
                .unlockHint("观察模式激活：语义冲突识别")
                .functionType("解释冲突记录节点（Interpretation Conflict Node）")
                .coreRole("发现记忆与现实之间的偏差，允许解释冲突记录")
                .tierName("第三阶")
                .behaviorTendencies(Arrays.asList(
                    "开始发现记忆与现实之间的偏差",
                    "对矛盾的信息产生警觉",
                    "允许系统记录「解释冲突」"
                ))
                .researchTime(10)
                .complexity(0.8f)
                .unlockRules(UnlockRuleSet.and(
                        new UnlockCondition(UnlockRuleType.NODE_COMPLETED, "OBS_EYE_CONTACT"),
                        new UnlockCondition(UnlockRuleType.NODE_COMPLETED, "OBS_IGNORED_MOMENT")))
                .unlockedFeatures(Arrays.asList("exam_behavior_traceback"))
                .modifiers(new HashMap<String, Double>() {{
                    put("semanticConflictDetect", 2.0);
                    put("explanationStability", -0.3);
                }})
                .observationSensitivityBonus(0)
                .hiddenEventChanceBonus(0)
                .confidenceBonus(0)
                .relatedEventTag("conflict")
                .relatedEventTag("contradiction")
                .relatedEventTag("memory_error")
                .unlockSemanticConflict(true)
                .category("structure")
                .requiredProgress(5)
                .prerequisitesText("前置：眼神交错后、被忽略片刻")
                .effectDescription("允许系统记录「解释冲突」。\n解锁考试行为回溯功能。\n语义冲突检测 +2.0\n解释稳定性 -0.3")
                .unlockedFeaturesText("解锁考试行为回溯功能")
                .modifiersText("语义冲突检测 +2.0\n解释稳定性 -0.3")
                .researchTimeText("10周")
                .costText("解释稳定性 -0.3")
                .lockoutText("无法记录解释冲突\n无法追溯考试行为变化")
                .build()
        );

        // OBS_ANSWER_UNNAMED: 答案未命名（前置：眼神交错后 + 被忽略片刻）
        DEFINITIONS.put("OBS_ANSWER_UNNAMED", ObservationNodeDefinition.builder("OBS_ANSWER_UNNAMED")
                .title("答案未命名")
                .description("真正拉开差距的，往往不是努力。")
                .shortHint("异常链触发概率大幅提升。")
                .unlockHint("观察模式激活：异常链检测")
                .functionType("深层异常触碰节点（Deep Anomaly Node）")
                .coreRole("触碰无法被命名的深层异常，接近观察结构最深处")
                .tierName("第三阶")
                .behaviorTendencies(Arrays.asList(
                    "更容易触碰那些无法被命名的变化",
                    "对深层异常链产生感知",
                    "开始接近观察结构的最深处"
                ))
                .researchTime(14)
                .complexity(0.9f)
                .unlockRules(UnlockRuleSet.and(
                        new UnlockCondition(UnlockRuleType.NODE_COMPLETED, "OBS_EYE_CONTACT"),
                        new UnlockCondition(UnlockRuleType.NODE_COMPLETED, "OBS_IGNORED_MOMENT")))
                .unlockedFeatures(Arrays.asList("npc_growth_prediction"))
                .modifiers(new HashMap<String, Double>() {{
                    put("anomalyChainTrigger", 2.0);
                    put("hiddenEventRate", 1.5);
                }})
                .observationSensitivityBonus(0)
                .hiddenEventChanceBonus(0.25)
                .confidenceBonus(0)
                .relatedEventTag("abnormal_chain")
                .relatedEventTag("unnamed")
                .relatedEventTag("deep_event")
                .unlockSemanticConflict(false)
                .category("dynamic")
                .requiredProgress(6)
                .prerequisitesText("前置：眼神交错后、被忽略片刻")
                .effectDescription("提高隐藏事件与异常链触发概率。\n解锁NPC成长预测功能。\n异常链触发概率 +2.0\n隐藏事件发生率 +1.5")
                .unlockedFeaturesText("解锁NPC成长预测功能")
                .modifiersText("异常链触发概率 +2.0\n隐藏事件发生率 +1.5")
                .researchTimeText("14周")
                .costText("无")
                .lockoutText("无法触发深层异常链\n无法激活NPC成长预测\n无法感知隐藏事件")
                .build()
        );

        // 打印加载日志
        System.out.println("\n[ObservationNodeDatabase] 单一数据源初始化完成:");
        for (String nodeId : DEFINITIONS.keySet()) {
            ObservationNodeDefinition def = DEFINITIONS.get(nodeId);
            System.out.println("  [NodeDef] " + def.getNodeId() + " -> " + def.getTitle()
                    + " (time=" + def.getResearchTime()
                    + ", complexity=" + def.getComplexity()
                    + ", features=" + def.getUnlockedFeatures().size()
                    + ", modifiers=" + def.getModifiers().size() + ")");
        }
        System.out.println("[ObservationNodeDatabase] 共定义 " + DEFINITIONS.size() + " 个节点\n");
    }

    // ==================== 公共读取接口 ====================

    /** 获取节点完整定义（唯一权威读取入口） */
    public static ObservationNodeDefinition getDefinition(String nodeId) {
        return runtimeDefinitions.get(nodeId);
    }

    /** 判断是否存在定义 */
    public static boolean hasDefinition(String nodeId) {
        return runtimeDefinitions.containsKey(nodeId);
    }

    /** 获取所有节点定义 */
    public static Map<String, ObservationNodeDefinition> getAllDefinitions() {
        return new LinkedHashMap<>(runtimeDefinitions);
    }

    /** 获取节点总数 */
    public static int getDefinitionCount() {
        return runtimeDefinitions.size();
    }

    /** 获取所有节点 ID */
    public static Set<String> getAllNodeIds() {
        return Collections.unmodifiableSet(runtimeDefinitions.keySet());
    }

    /** 兼容旧接口：返回 ObservationNodeConfig 格式（UI 层过渡用） */
    public static ObservationNodeConfig getConfig(String nodeId) {
        ObservationNodeDefinition def = runtimeDefinitions.get(nodeId);
        return def != null ? def.toLegacyConfig() : null;
    }

    public static boolean hasConfig(String nodeId) {
        return hasDefinition(nodeId);
    }

    public static Map<String, ObservationNodeConfig> getAllConfigs() {
        Map<String, ObservationNodeConfig> result = new LinkedHashMap<>();
        for (ObservationNodeDefinition def : runtimeDefinitions.values()) {
            result.put(def.getNodeId(), def.toLegacyConfig());
        }
        return result;
    }

    public static int getConfigCount() {
        return getDefinitionCount();
    }

    // ==================== 热刷新 ====================

    public static synchronized void reload() {
        System.out.println("[ObservationNodeDatabase] reload 开始 — 版本: " + configVersion + " → " + (configVersion + 1));
        runtimeDefinitions = deepClone(DEFINITIONS);
        configVersion++;
        System.out.println("[ObservationNodeDatabase] reload 完成 — 版本: " + configVersion);

        EventBus eventBus = getEventBusSafe();
        if (eventBus != null) {
            eventBus.emit(GameEvent.of(GameEventType.DATABASE_RELOADED)
                    .source("ObservationNodeDatabase")
                    .payload("version", configVersion)
                    .payload("nodeCount", runtimeDefinitions.size())
                    .build());
        }
    }

    public static int getConfigVersion() {
        return configVersion;
    }

    // ==================== 内部工具 ====================

    /** ObservationNodeDefinition 是不可变对象，深拷贝只需返回新引用 */
    private static Map<String, ObservationNodeDefinition> deepClone(Map<String, ObservationNodeDefinition> source) {
        return new LinkedHashMap<>(source);
    }

    private static EventBus getEventBusSafe() {
        return eventBusRef;
    }
}
