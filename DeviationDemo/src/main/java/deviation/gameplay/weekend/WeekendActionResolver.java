package deviation.gameplay.weekend;

import deviation.gameplay.effect.*;
import deviation.model.Student;
import deviation.model.Subject;
import deviation.school.timetable.WeekendDay;
import deviation.school.timetable.WeekendTimeSlot;

import java.util.*;

/**
 * 周末行动解析器：统一处理 action → effects → reasons → events。
 *
 * 规则：
 * - 不直接改属性，只生成 EffectModifier + StateReason
 * - 所有效果都是"微小变化"，长期累积
 * - NPC 使用同一套系统
 */
public class WeekendActionResolver {

    private static final Map<WeekendActionType, WeekendActionDefinition> DEFINITIONS = new EnumMap<>(WeekendActionType.class);

    static {
        registerAllDefinitions();
    }

    private static void registerAllDefinitions() {
        // === DEEP_STUDY：深度刷题 ===
        // 学习收益走"即时学科成长"（WeekendDeepStudyApplier），
        // 因此移除全局 LEARNING_EFFICIENCY 模板，避免"立即学科成长 + 全局效率"双重收益。
        DEFINITIONS.put(WeekendActionType.DEEP_STUDY,
            WeekendActionDefinition.builder(WeekendActionType.DEEP_STUDY, "深度刷题", "专注提升解题能力")
                .effect(EffectType.LOGIC_THINKING, +0.01, 3, EffectLayer.TEMPORARY)        // 逻辑微升
                .effect(EffectType.FATIGUE, +0.008, 1, EffectLayer.TEMPORARY)              // 疲劳累积
                .effect(EffectType.STRATEGY_INERTIA, +0.005, 5, EffectLayer.MENTAL)        // 长期倾向：只会刷题
                .aiTag("self_discipline")
                .aiTag("academic_focus")
                .build());

        // === ERROR_REVIEW：错题回顾 ===
        DEFINITIONS.put(WeekendActionType.ERROR_REVIEW,
            WeekendActionDefinition.builder(WeekendActionType.ERROR_REVIEW, "错题回顾", "巩固薄弱环节")
                .effect(EffectType.MEMORY_STABILITY, +0.012, 3, EffectLayer.TEMPORARY)     // 记忆巩固
                .effect(EffectType.LOGIC_THINKING, +0.008, 2, EffectLayer.TEMPORARY)       // 逻辑微升
                .effect(EffectType.MENTAL_PRESSURE, +0.005, 1, EffectLayer.MENTAL)         // 微压力
                .aiTag("perfectionist")
                .aiTag("academic_focus")
                .build());

        // === FREE_RELAX：自由放松 ===
        DEFINITIONS.put(WeekendActionType.FREE_RELAX,
            WeekendActionDefinition.builder(WeekendActionType.FREE_RELAX, "自由放松", "缓解精神压力")
                .effect(EffectType.MENTAL_PRESSURE, -0.02, 1, EffectLayer.MENTAL)          // 压力下降
                .effect(EffectType.EMOTION_STABILITY, +0.01, 2, EffectLayer.MENTAL)        // 情绪稳定
                .effect(EffectType.SOCIAL_ENERGY, +0.008, 1, EffectLayer.TEMPORARY)        // 社交能量恢复
                .aiTag("stress_relief")
                .aiTag("emotional")
                .build());

        // === SLEEP_RECOVERY：补觉 ===
        DEFINITIONS.put(WeekendActionType.SLEEP_RECOVERY,
            WeekendActionDefinition.builder(WeekendActionType.SLEEP_RECOVERY, "补觉", "恢复精力")
                .effect(EffectType.FATIGUE, -0.03, 1, EffectLayer.TEMPORARY)               // 疲劳大幅下降
                .effect(EffectType.RECOVERY_RATE, +0.008, 3, EffectLayer.TEMPORARY)        // 恢复速率微升
                .effect(EffectType.MEMORY_STABILITY, +0.005, 2, EffectLayer.TEMPORARY)     // 睡眠巩固记忆
                .aiTag("exhausted")
                .aiTag("self_care")
                .build());

        // === SOCIAL_ACTIVITY：社交 ===
        DEFINITIONS.put(WeekendActionType.SOCIAL_ACTIVITY,
            WeekendActionDefinition.builder(WeekendActionType.SOCIAL_ACTIVITY, "社交", "维持人际关系")
                .effect(EffectType.SOCIAL_ENERGY, +0.015, 2, EffectLayer.TEMPORARY)        // 社交能量
                .effect(EffectType.CONFIDENCE, +0.008, 3, EffectLayer.MENTAL)              // 自信微升
                .effect(EffectType.FATIGUE, +0.005, 1, EffectLayer.TEMPORARY)              // 社交也累
                .aiTag("extrovert")
                .aiTag("social")
                .build());

        // === OBSERVATION：观察（核心路线） ===
        DEFINITIONS.put(WeekendActionType.OBSERVATION,
            WeekendActionDefinition.builder(WeekendActionType.OBSERVATION, "观察", "注意那些平时忽略的细节")
                .effect(EffectType.OBSERVATION_SENSITIVITY, +0.01, 5, EffectLayer.HIDDEN)  // 隐藏提升
                .effect(EffectType.COGNITIVE_BIAS, +0.003, 8, EffectLayer.HIDDEN)          // 认知微偏移
                .effect(EffectType.FOCUS, -0.005, 1, EffectLayer.TEMPORARY)                // 消耗专注
                .aiTag("curious")
                .aiTag("observer")
                .build());

        // === INFO_GATHERING：信息收集 ===
        DEFINITIONS.put(WeekendActionType.INFO_GATHERING,
            WeekendActionDefinition.builder(WeekendActionType.INFO_GATHERING, "信息收集", "获取更多背景信息")
                .effect(EffectType.MEMORY_STABILITY, +0.008, 3, EffectLayer.TEMPORARY)     // 记忆
                .effect(EffectType.OBSERVATION_SENSITIVITY, +0.005, 4, EffectLayer.HIDDEN) // 观察微升
                .effect(EffectType.SOCIAL_ENERGY, -0.005, 1, EffectLayer.TEMPORARY)        // 消耗社交能量
                .aiTag("curious")
                .aiTag("investigator")
                .build());

        // === THINKING：独自思考 ===
        DEFINITIONS.put(WeekendActionType.THINKING,
            WeekendActionDefinition.builder(WeekendActionType.THINKING, "独自思考", "整理内心的混乱")
                .effect(EffectType.SELF_CONSISTENCY, +0.01, 5, EffectLayer.MENTAL)         // 自我一致性
                .effect(EffectType.STRATEGY_INERTIA, +0.003, 6, EffectLayer.MENTAL)        // 决策惯性
                .effect(EffectType.EMOTION_STABILITY, +0.005, 3, EffectLayer.MENTAL)       // 情绪稳定
                .aiTag("introspective")
                .aiTag("philosopher")
                .build());

        // === RANDOM_WALK：随机漫步（非功利路线） ===
        DEFINITIONS.put(WeekendActionType.RANDOM_WALK,
            WeekendActionDefinition.builder(WeekendActionType.RANDOM_WALK, "随意走走", "不带目的地探索")
                .effect(EffectType.EXPLORATION_TENDENCY, +0.01, 5, EffectLayer.MENTAL)     // 探索倾向
                .effect(EffectType.OBSERVATION_SENSITIVITY, +0.003, 3, EffectLayer.HIDDEN) // 观察微升
                .effect(EffectType.FATIGUE, -0.005, 1, EffectLayer.TEMPORARY)              // 散步放松
                .aiTag("free_spirit")
                .aiTag("wanderer")
                .build());
    }

    /**
     * 获取所有行动定义（用于 UI 展示）。
     */
    public static List<WeekendActionDefinition> getAllDefinitions() {
        return Collections.unmodifiableList(new ArrayList<>(DEFINITIONS.values()));
    }

    /**
     * 获取某个行动的定义。
     */
    public static WeekendActionDefinition getDefinition(WeekendActionType type) {
        return DEFINITIONS.get(type);
    }

    /**
     * 将 UI 的名称解析为 typed selection，保留学科身份（Subject.fromChineseName 统一映射）。
     *
     * - 若 label 是科目中文名（数学/英语/...）→ DEEP_STUDY 且 subject = 该科目
     * - 否则 → 按行动名映射到对应类型的 non-subject selection
     */
    public static WeekendActionSelection resolveSelection(String label) {
        if (label == null) return null;
        Subject subject = Subject.fromChineseName(label);
        WeekendActionType type = subject != null ? WeekendActionType.DEEP_STUDY : pickType(label);
        return new WeekendActionSelection(type, subject);
    }

    /**
     * 将非学科的 UI 名称映射为 WeekendActionType。
     */
    public static WeekendActionType pickType(String label) {
        switch (label) {
            case "深度刷题":
                return WeekendActionType.DEEP_STUDY;
            case "错题回顾":
                return WeekendActionType.ERROR_REVIEW;
            case "自由放松":
                return WeekendActionType.FREE_RELAX;
            case "补觉":
                return WeekendActionType.SLEEP_RECOVERY;
            case "社交":
                return WeekendActionType.SOCIAL_ACTIVITY;
            case "观察":
                return WeekendActionType.OBSERVATION;
            case "信息收集":
                return WeekendActionType.INFO_GATHERING;
            case "独自思考":
                return WeekendActionType.THINKING;
            case "随意走走":
                return WeekendActionType.RANDOM_WALK;
            default:
                return WeekendActionType.FREE_RELAX;
        }
    }

    /**
     * 解析一次周末行动：action → effects + reasons。
     *
     * @param entity  效果接收者（player/NPC）
     * @param week    当前周
     * @param day     周六/周日
     * @param slot    上午/下午/晚间
     * @param action  选择的行动
     * @return WeekendActionResult
     */
    public static WeekendActionResult resolve(EffectReceiver entity, int week,
                                              WeekendDay day, WeekendTimeSlot slot,
                                              WeekendActionType action) {
        WeekendActionDefinition def = DEFINITIONS.get(action);
        if (def == null) {
            throw new IllegalArgumentException("未定义的周末行动: " + action);
        }

        List<EffectModifier> effects = new ArrayList<>();
        List<StateReason> reasons = new ArrayList<>();
        List<String> specialEvents = new ArrayList<>();

        String sourceId = "weekend_" + week + "_" + day + "_" + slot;

        for (WeekendActionDefinition.EffectTemplate tmpl : def.getEffectTemplates()) {
            EffectModifier modifier = new EffectModifier(
                sourceId, tmpl.getType(), tmpl.getValue(),
                tmpl.getDuration(), false, "weekend", tmpl.getLayer(), sourceId);
            effects.add(modifier);
        }

        // Phase L: 生成原因记录
        double totalDelta = def.getEffectTemplates().stream()
            .mapToDouble(WeekendActionDefinition.EffectTemplate::getValue).sum();
        StateReason reason = StateReason.simple(
            sourceId,
            "[" + day.getDisplayName() + "/" + slot.getDisplayName() + "] " + def.getDisplayName(),
            week,
            def.getEffectTemplates().isEmpty() ? EffectType.FOCUS : def.getEffectTemplates().get(0).getType(),
            totalDelta);
        reasons.add(reason);

        // 检查特殊事件触发（未来扩展）
        checkSpecialEvents(entity, week, action, specialEvents);

        return new WeekendActionResult(week, day, slot, action, effects, reasons, specialEvents);
    }

    /**
     * 将结果应用到实体（添加所有 effects）。
     */
    public static void apply(EffectReceiver entity, WeekendActionResult result) {
        for (EffectModifier modifier : result.getGeneratedEffects()) {
            entity.addEffect(modifier);
        }
    }

    /**
     * NPC 加权决策：基于当前状态选择最合适的行动。
     *
     * @param entity NPC 实体
     * @return 选择的行动类型
     */
    public static WeekendActionType npcChoose(EffectReceiver entity) {
        return npcChoose(entity, new java.util.Random());
    }

    /** 注入 Random 版（WEEKEND 通道）。 */
    public static WeekendActionType npcChoose(EffectReceiver entity, java.util.Random random) {
        Map<WeekendActionType, Double> weights = new EnumMap<>(WeekendActionType.class);

        for (WeekendActionType type : WeekendActionType.values()) {
            double weight = 1.0; // 基础权重

            // 基于当前状态调整权重
            EffectContainer container = entity.getEffectContainer();

            if (container.getModifierSum(EffectType.FATIGUE) > 0.3) {
                if (type == WeekendActionType.SLEEP_RECOVERY || type == WeekendActionType.FREE_RELAX)
                    weight *= 2.5;
                if (type == WeekendActionType.DEEP_STUDY)
                    weight *= 0.4;
            }

            if (container.getModifierSum(EffectType.MENTAL_PRESSURE) > 0.3) {
                if (type == WeekendActionType.FREE_RELAX || type == WeekendActionType.RANDOM_WALK)
                    weight *= 2.0;
                if (type == WeekendActionType.ERROR_REVIEW)
                    weight *= 0.5;
            }

            if (container.getModifierSum(EffectType.OBSERVATION_SENSITIVITY) > 0.2) {
                if (type == WeekendActionType.OBSERVATION || type == WeekendActionType.INFO_GATHERING)
                    weight *= 1.8;
            }

            // NPC 人格标签加权
            WeekendActionDefinition def = DEFINITIONS.get(type);
            if (def != null) {
                for (String tag : def.getAiTags()) {
                    if (tag.equals("academic_focus")) weight *= 1.3;
                    if (tag.equals("stress_relief")) weight *= 1.1;
                }
            }

            weights.put(type, weight);
        }

        // 加权随机选择
        return weightedRandom(weights, random);
    }

    /**
     * 加权随机选择。
     */
    private static WeekendActionType weightedRandom(Map<WeekendActionType, Double> weights, java.util.Random random) {
        double total = weights.values().stream().mapToDouble(Double::doubleValue).sum();
        double r = random.nextDouble() * total;
        double cumulative = 0;
        for (Map.Entry<WeekendActionType, Double> e : weights.entrySet()) {
            cumulative += e.getValue();
            if (r <= cumulative) {
                return e.getKey();
            }
        }
        return WeekendActionType.FREE_RELAX; // 兜底
    }

    /**
     * 检查特殊事件触发（预留接口）。
     */
    private static void checkSpecialEvents(EffectReceiver entity, int week,
                                           WeekendActionType action, List<String> events) {
        EffectContainer container = entity.getEffectContainer();

        // 例：观察敏感度连续 5 周 > 0.1 → 触发"异常感知"事件
        if (action == WeekendActionType.OBSERVATION
            && container.getModifierSum(EffectType.OBSERVATION_SENSITIVITY) > 0.1) {
            // events.add("anomaly_perception"); // 未来接入事件系统
        }
    }
}
