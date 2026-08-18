package deviation.gameplay.perception;

import deviation.gameplay.effect.EffectContainer;
import deviation.gameplay.effect.EffectType;
import deviation.gameplay.effect.StateReason;
import deviation.model.GameState;
import deviation.model.Student;

import java.util.*;

/**
 * 感知解析器：根据 effects/reasons/近期行为 生成"感知碎片"。
 *
 * 核心原则：
 * - 低频，不要全部出现
 * - 不弹数值，而是氛围描述
 * - 让玩家自己意识到自己的变化
 *
 * 输出：每次最多返回 1~2 条感知碎片
 */
public class PerceptionResolver {

    /** 最近 N 周已展示过的感知 ID（cooldown 管理） */
    private final Set<String> recentShown = new HashSet<>();
    /** 上次展示至今的周数（用于 cooldown 计时） */
    private final Map<String, Integer> cooldownTracker = new HashMap<>();

    /**
     * 解析当前状态的感知碎片。
     *
     * @param state 当前游戏状态
     * @return 感知碎片列表（通常 0~2 条）
     */
    public List<PerceptionFragment> resolve(GameState state) {
        Student player = state.getPlayer();
        if (player == null) return Collections.emptyList();

        EffectContainer container = player.getEffectContainer();
        int currentWeek = state.getCurrentWeek();

        // 推进 cooldown 计数器
        tickCooldowns();

        List<PerceptionFragment> candidates = new ArrayList<>();

        // === 第一层：基于 effect 强度 ===
        candidates.addAll(resolveFromEffects(container, currentWeek, player));

        // === 第二层：基于近期行为模式 ===
        candidates.addAll(resolveFromBehavior(state, currentWeek));

        // === 第三层：基于 NPC 状态 ===
        candidates.addAll(resolveFromNPCs(state, currentWeek));

        // === 第四层：隐藏感知（高阈值） ===
        candidates.addAll(resolveHidden(container, currentWeek));

        // === 过滤 + 排序 + 限制 ===
        return filterAndSelect(candidates, currentWeek);
    }

    // ==================== 第一层：基于 Effect 强度 ====================

    private List<PerceptionFragment> resolveFromEffects(EffectContainer c, int week, Student player) {
        List<PerceptionFragment> result = new ArrayList<>();

        // 疲劳累积
        if (c.getModifierSum(EffectType.FATIGUE) > 0.25) {
            result.add(PerceptionFragment.normal("fatigue_high_1",
                "最近即使安静下来，也总感觉有什么事情没做完。", 5));
            result.add(PerceptionFragment.rare("fatigue_high_2",
                "你的身体好像比大脑更先一步感到疲惫。", 3));
        }

        // 高精神压力
        if (c.getModifierSum(EffectType.MENTAL_PRESSURE) > 0.25) {
            result.add(PerceptionFragment.normal("pressure_high_1",
                "最近你发现自己越来越容易对小事产生焦虑。", 6));
            result.add(PerceptionFragment.rare("pressure_high_2",
                "有时候你会突然忘记刚才在想什么，然后又想不起来为什么想不起来。", 4));
        }

        // 高自信
        if (c.getModifierSum(EffectType.CONFIDENCE) > 0.2) {
            result.add(PerceptionFragment.normal("confidence_high_1",
                "你开始觉得，很多事情其实没那么难。", 4));
        }

        // 低自信
        if (c.getModifierSum(EffectType.CONFIDENCE) < -0.15) {
            result.add(PerceptionFragment.normal("confidence_low_1",
                "你开始习惯在回答问题前先在心里排练好几遍。", 5));
        }

        // 高记忆稳定性
        if (c.getModifierSum(EffectType.MEMORY_STABILITY) > 0.2) {
            result.add(PerceptionFragment.rare("memory_high_1",
                "有些很久以前的细节，你发现自己还记得比想象中清楚。", 3));
        }

        // 高情绪稳定
        if (c.getModifierSum(EffectType.EMOTION_STABILITY) > 0.2) {
            result.add(PerceptionFragment.normal("emotion_stable_1",
                "你发现自己对周围事情的反应越来越淡了。", 4));
        }

        // 低情绪稳定
        if (c.getModifierSum(EffectType.EMOTION_STABILITY) < -0.15) {
            result.add(PerceptionFragment.rare("emotion_unstable_1",
                "你注意到自己的情绪最近像钟摆一样，自己也不太确定原因。", 3));
        }

        return result;
    }

    // ==================== 第二层：基于近期行为模式 ====================

    private List<PerceptionFragment> resolveFromBehavior(GameState state, int week) {
        List<PerceptionFragment> result = new ArrayList<>();

        // 统计最近 4 周的周末行动模式
        int deepStudyCount = 0;
        int observationCount = 0;
        int socialCount = 0;
        int randomWalkCount = 0;
        int thinkingCount = 0;

        for (int w = week - 3; w <= week; w++) {
            var weekActions = state.getWeekendActions(w);
            if (weekActions == null) continue;
            for (var dayMap : weekActions.values()) {
                for (var action : dayMap.values()) {
                    switch (action) {
                        case DEEP_STUDY: deepStudyCount++; break;
                        case OBSERVATION: observationCount++; break;
                        case SOCIAL_ACTIVITY: socialCount++; break;
                        case RANDOM_WALK: randomWalkCount++; break;
                        case THINKING: thinkingCount++; break;
                        default: break;
                    }
                }
            }
        }

        // 连续刷题
        if (deepStudyCount >= 4) {
            result.add(PerceptionFragment.normal("behavior_deep_study",
                "你发现自己开始下意识提前计算题目的结构。", 6));
            if (deepStudyCount >= 7) {
                result.add(PerceptionFragment.rare("behavior_deep_study_2",
                    "你已经连续几周没有真正意义上的休息日了。", 4));
            }
        }

        // 连续观察
        if (observationCount >= 3) {
            result.add(PerceptionFragment.normal("behavior_observation",
                "你越来越容易注意到别人说话时微小的停顿。", 6));
            if (observationCount >= 5) {
                result.add(PerceptionFragment.hidden("behavior_observation_2",
                    "有时候你会怀疑，某些人的反应是不是比正常慢了半拍。", 3));
            }
        }

        // 连续社交（或完全不社交）
        if (socialCount == 0 && week >= 6) {
            result.add(PerceptionFragment.rare("behavior_no_social",
                "你突然意识到，自己好像已经很久没主动和别人说过话了。", 5));
        }
        if (socialCount >= 5) {
            result.add(PerceptionFragment.normal("behavior_social",
                "你发现自己越来越习惯在人群中找到自己的位置。", 4));
        }

        // 连续思考
        if (thinkingCount >= 3) {
            result.add(PerceptionFragment.rare("behavior_thinking",
                "你的大脑里似乎总有一个声音在默默整理着什么。", 4));
        }

        // 随机漫步
        if (randomWalkCount >= 4) {
            result.add(PerceptionFragment.normal("behavior_walk",
                "你开始觉得，漫无目的地走也是一种了解学校的方式。", 3));
        }

        return result;
    }

    // ==================== 第三层：基于 NPC 状态 ====================

    private List<PerceptionFragment> resolveFromNPCs(GameState state, int week) {
        List<PerceptionFragment> result = new ArrayList<>();

        for (Student npc : state.getAllStudents()) {
            if (npc.isPlayer()) continue;
            String name = npc.getName();
            EffectContainer container = npc.getEffectContainer();

            // NPC 高疲劳
            if (container.getModifierSum(EffectType.FATIGUE) > 0.3) {
                result.add(PerceptionFragment.normal("npc_fatigue_" + npc.getName(),
                    name + "最近看起来有些疲惫。", 3));
            }

            // NPC 高压力
            if (container.getModifierSum(EffectType.MENTAL_PRESSURE) > 0.3) {
                result.add(PerceptionFragment.rare("npc_pressure_" + npc.getName(),
                    "你发现" + name + "最近经常一个人待着。", 4));
            }

            // NPC 高观察
            if (container.getModifierSum(EffectType.OBSERVATION_SENSITIVITY) > 0.2) {
                result.add(PerceptionFragment.rare("npc_observation_" + npc.getName(),
                    name + "看人的眼神好像比以前更专注了。", 3));
            }
        }

        return result;
    }

    // ==================== 第四层：隐藏感知 ====================

    private List<PerceptionFragment> resolveHidden(EffectContainer c, int week) {
        List<PerceptionFragment> result = new ArrayList<>();

        // 高观察 + 高认知偏移 -> 异常感知
        double obs = c.getModifierSum(EffectType.OBSERVATION_SENSITIVITY);
        double bias = c.getModifierSum(EffectType.COGNITIVE_BIAS);

        if (obs > 0.15 && bias > 0.05) {
            result.add(PerceptionFragment.hidden("hidden_anomaly_1",
                "你有没有想过，为什么某些事情总是重复发生？", 2));
        }

        if (obs > 0.25 && bias > 0.1) {
            result.add(PerceptionFragment.hidden("hidden_anomaly_2",
                "那个人的表情...你确定之前没见过吗？", 1));
        }

        // 高策略惯性 -> 自我怀疑
        if (c.getModifierSum(EffectType.STRATEGY_INERTIA) > 0.15) {
            result.add(PerceptionFragment.hidden("hidden_inertia",
                "你开始分不清，某些决定是自己做的，还是只是习惯了。", 2));
        }

        return result;
    }

    // ==================== 过滤 + 排序 + 限制 ====================

    private List<PerceptionFragment> filterAndSelect(List<PerceptionFragment> candidates, int week) {
        // 去重 + 过滤 cooldown
        List<PerceptionFragment> eligible = new ArrayList<>();
        for (PerceptionFragment f : candidates) {
            if (recentShown.contains(f.getId())) continue;
            if (cooldownTracker.getOrDefault(f.getId(), 0) > 0) continue;
            eligible.add(f);
        }

        // 按优先级排序
        eligible.sort((a, b) -> Integer.compare(b.getPriority(), a.getPriority()));

        // 最多返回 2 条（低频）
        int limit = Math.min(2, eligible.size());
        // 加入一些随机性：不总是选最高优先级的
        if (eligible.size() > 2 && Math.random() < 0.3) {
            // 30% 概率跳过最高优先级，选次优
            List<PerceptionFragment> selected = new ArrayList<>();
            int idx = 1;
            selected.add(eligible.get(idx));
            if (eligible.size() > idx + 1) {
                selected.add(eligible.get(idx + 1));
            }
            markShown(selected, week);
            return selected;
        }

        List<PerceptionFragment> selected = eligible.subList(0, limit);
        markShown(new ArrayList<>(selected), week);
        return selected;
    }

    private void markShown(List<PerceptionFragment> fragments, int week) {
        for (PerceptionFragment f : fragments) {
            recentShown.add(f.getId());
            cooldownTracker.put(f.getId(), f.getCooldownWeeks());
        }
    }

    private void tickCooldowns() {
        Map<String, Integer> updated = new HashMap<>();
        for (Map.Entry<String, Integer> e : cooldownTracker.entrySet()) {
            int remaining = e.getValue() - 1;
            if (remaining > 0) {
                updated.put(e.getKey(), remaining);
            } else {
                // cooldown 结束，可以从 recentShown 移除
                recentShown.remove(e.getKey());
            }
        }
        cooldownTracker.clear();
        cooldownTracker.putAll(updated);
    }
}