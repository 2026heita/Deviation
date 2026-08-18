package deviation.engine;

import java.util.*;

/**
 * 节点关系引擎（认知结构网络层）
 * 
 * 职责：
 * 1. 管理节点之间的依赖、对照、路径三种关系
 * 2. 为 Focus 系统提供路径偏移和推荐下一个观察节点
 * 3. 判断当前可见节点集合（基于依赖关系）
 * 
 * 三类关系：
 * 1. 依赖关系 (Dependency) - 某节点必须在前置节点完成后才有意义
 * 2. 语义对照 (Contrast Pair) - 两个节点表达同一认知方向的不同侧面
 * 3. 认知路径 (Progress Path) - 观察行为的自然流动路线
 */
public class NodeRelationEngine {

    // ==================== 关系定义 ====================

    /** 语义对照关系：两个节点表达同一认知方向的不同阶段 */
    private static final List<ContrastPair> CONTRAST_PAIRS = Arrays.asList(
        // 感知异常的两个方向：轨迹变化 ↔ 结构异常
        new ContrastPair("OBS_RAINY_BLANK", "OBS_CROWD_GAP_LIGHT",
                         "感知异常",
                         "从注意轨迹到注意结构"),

        // 社会观察的两个方向：人际解读 ↔ 隐藏信息
        new ContrastPair("OBS_EYE_CONTACT", "OBS_IGNORED_MOMENT",
                         "社会观察",
                         "从理解他人到察觉遗漏"),

        // 解释重构的两个方向：冲突记录 ↔ 异常链
        new ContrastPair("OBS_MEMORY_DEVIATION", "OBS_ANSWER_UNNAMED",
                         "解释重构",
                         "从发现矛盾到触碰未知")
    );

    /** 认知路径：玩家观察行为的自然流动路线 */
    private static final List<CognitivePath> COGNITIVE_PATHS = Arrays.asList(
        // 感知异常路径
        new CognitivePath(
            "感知异常",
            Arrays.asList("OBS_RAINY_BLANK", "OBS_CROWD_GAP_LIGHT"),
            "注意班级结构的第一阶段"
        ),
        // 社会观察路径
        new CognitivePath(
            "社会观察",
            Arrays.asList("OBS_EYE_CONTACT", "OBS_IGNORED_MOMENT"),
            "开始理解他人行为的第二阶段"
        ),
        // 解释重构路径
        new CognitivePath(
            "解释重构",
            Arrays.asList("OBS_MEMORY_DEVIATION", "OBS_ANSWER_UNNAMED"),
            "重新理解观察结果的第三阶段"
        )
    );

    // ==================== 关系查询接口 ====================

    /**
     * 获取节点的语义对照伙伴
     */
    public static String getContrastPartner(String nodeId) {
        for (ContrastPair pair : CONTRAST_PAIRS) {
            if (pair.nodeA.equals(nodeId)) return pair.nodeB;
            if (pair.nodeB.equals(nodeId)) return pair.nodeA;
        }
        return null;
    }

    /**
     * 获取节点所属的对照对
     */
    public static ContrastPair getContrastPair(String nodeId) {
        for (ContrastPair pair : CONTRAST_PAIRS) {
            if (pair.nodeA.equals(nodeId) || pair.nodeB.equals(nodeId)) {
                return pair;
            }
        }
        return null;
    }

    /**
     * 获取节点所属的认知路径
     */
    public static CognitivePath getNodePath(String nodeId) {
        for (CognitivePath path : COGNITIVE_PATHS) {
            if (path.nodeIds.contains(nodeId)) {
                return path;
            }
        }
        return null;
    }

    /**
     * 获取节点在认知路径中的下一个节点（推荐观察）
     */
    public static String getNextInPath(String currentNodeId) {
        CognitivePath path = getNodePath(currentNodeId);
        if (path == null) return null;

        int currentIndex = path.nodeIds.indexOf(currentNodeId);
        if (currentIndex >= 0 && currentIndex < path.nodeIds.size() - 1) {
            return path.nodeIds.get(currentIndex + 1);
        }
        return null;
    }

    /**
     * 获取节点在认知路径中的上一个节点
     */
    public static String getPreviousInPath(String currentNodeId) {
        CognitivePath path = getNodePath(currentNodeId);
        if (path == null) return null;

        int currentIndex = path.nodeIds.indexOf(currentNodeId);
        if (currentIndex > 0) {
            return path.nodeIds.get(currentIndex - 1);
        }
        return null;
    }

    /**
     * 判断两个节点是否在同一认知路径上
     */
    public static boolean areInSamePath(String nodeA, String nodeB) {
        CognitivePath path = getNodePath(nodeA);
        return path != null && path.nodeIds.contains(nodeB);
    }

    /**
     * 获取当前玩家的认知路径进度
     */
    public static Map<String, Object> getProgressInPath(String pathName) {
        for (CognitivePath path : COGNITIVE_PATHS) {
            if (path.name.equals(pathName)) {
                Map<String, Object> result = new HashMap<>();
                result.put("pathName", path.name);
                result.put("description", path.description);

                int completedCount = 0;
                for (String nodeId : path.nodeIds) {
                    if (ObservationBonusRegistry.isUnlocked(nodeId)) {
                        completedCount++;
                    }
                }
                result.put("completed", completedCount);
                result.put("total", path.nodeIds.size());

                String nextNode = null;
                for (String nodeId : path.nodeIds) {
                    if (!ObservationBonusRegistry.isUnlocked(nodeId)) {
                        nextNode = nodeId;
                        break;
                    }
                }
                result.put("nextNode", nextNode);
                result.put("isComplete", completedCount == path.nodeIds.size());

                return result;
            }
        }
        return Collections.emptyMap();
    }

    /**
     * 获取所有认知路径的进度
     */
    public static List<Map<String, Object>> getAllPathsProgress() {
        List<Map<String, Object>> allProgress = new ArrayList<>();
        for (CognitivePath path : COGNITIVE_PATHS) {
            allProgress.add(getProgressInPath(path.name));
        }
        return allProgress;
    }

    /**
     * 计算焦点偏移（给 Focus 系统使用）
     * 如果当前焦点在某个路径上，提高该路径上其他节点的权重
     */
    public static double getPathAlignmentBonus(String currentNodeId, String targetNodeId) {
        if (areInSamePath(currentNodeId, targetNodeId)) {
            return 0.15;
        }
        return 0.0;
    }

    /**
     * 获取当前最活跃的认知路径
     * （已完成节点最多的路径）
     */
    public static CognitivePath getMostActivePath() {
        CognitivePath mostActive = null;
        int maxCompleted = -1;

        for (CognitivePath path : COGNITIVE_PATHS) {
            int completedCount = 0;
            for (String nodeId : path.nodeIds) {
                if (ObservationBonusRegistry.isUnlocked(nodeId)) {
                    completedCount++;
                }
            }
            if (completedCount > maxCompleted) {
                maxCompleted = completedCount;
                mostActive = path;
            }
        }
        return mostActive;
    }

    /**
     * 判断当前节点是否正在推进一个认知链
     * 返回提示信息，如 "你正在接近「社会观察」认知链"
     */
    public static String getCognitiveChainHint(String currentNodeId) {
        CognitivePath path = getNodePath(currentNodeId);
        if (path == null) return null;

        int pathIndex = path.nodeIds.indexOf(currentNodeId);
        int pathSize = path.nodeIds.size();

        if (pathIndex == 0 && pathSize > 1) {
            return "你开始进入「" + path.name + "」认知链";
        } else if (pathIndex == pathSize - 1) {
            return "你已接近「" + path.name + "」认知链的末端";
        } else if (pathIndex > 0) {
            return "你正在推进「" + path.name + "」认知链";
        }
        return null;
    }

    // ==================== 认知叙事反馈层 ====================

    /** 路径叙事描述 */
    private static final Map<String, String> PATH_NARRATIVE = new HashMap<>();
    static {
        PATH_NARRATIVE.put("感知异常", "你开始注意到那些平时被忽略的轨迹与细节。");
        PATH_NARRATIVE.put("社会观察", "你开始从他人的行为中读取未说出的信息。");
        PATH_NARRATIVE.put("解释重构", "你开始怀疑，事情可能不像你原本想的那样。");
    }

    /** 进度叙事描述 */
    private static final String[] PROGRESS_NARRATIVE = {
        "你刚刚触碰到这一结构的边缘。",
        "你已经捕捉到这一认知结构的第一层轮廓，但完整理解仍未形成。",
        "你正在接近这一结构的深处，某种联系正在变得清晰。",
        "你已经站在认知链的末端，完整理解即将成形。",
        "这一结构对你而言已经完整展开。"
    };

    /**
     * 生成完整的认知叙事反馈
     * 返回多行字符串，每次右键点击时输出
     */
    public static String generateNarrativeFeedback(String focusedNodeId) {
        StringBuilder sb = new StringBuilder();

        CognitivePath path = getNodePath(focusedNodeId);
        if (path == null) {
            return "你正在观察一个尚未被系统归类的节点。";
        }

        // ① 认知状态提示（入口）
        int pathIndex = path.nodeIds.indexOf(focusedNodeId);
        int pathSize = path.nodeIds.size();

        if (pathIndex == 0) {
            sb.append("系统检测到你正在进入「").append(path.name).append("」的观察结构。\n");
        } else if (pathIndex == pathSize - 1) {
            sb.append("你正在接近「").append(path.name).append("」结构的深层。\n");
        } else {
            sb.append("你正在逐渐进入「").append(path.name).append("」的理解结构。\n");
        }

        // ② 当前路径叙事描述
        String pathNarrative = PATH_NARRATIVE.get(path.name);
        if (pathNarrative != null) {
            sb.append(pathNarrative).append("\n");
        }

        // ③ 语义对照提示（潜在结构）
        ContrastPair pair = getContrastPair(focusedNodeId);
        if (pair != null) {
            String partnerId = pair.getOtherNode(focusedNodeId);
            boolean partnerUnlocked = ObservationBonusRegistry.isUnlocked(partnerId);
            if (partnerUnlocked) {
                sb.append("你已经建立了与「").append(partnerId).append("」的对照理解。\n");
            } else {
                sb.append("你已经开始接近与「").append(partnerId).append("」的潜在对照关系，");
                sb.append("但它尚未在当前认知中显现。\n");
            }
        }

        // ④ 进度感知描述（非数字）
        int completedCount = 0;
        for (String nodeId : path.nodeIds) {
            if (ObservationBonusRegistry.isUnlocked(nodeId)) {
                completedCount++;
            }
        }

        if (completedCount == 0) {
            sb.append(PROGRESS_NARRATIVE[0]);
        } else if (completedCount < path.nodeIds.size()) {
            int narrativeIndex = Math.min(completedCount, PROGRESS_NARRATIVE.length - 2);
            sb.append(PROGRESS_NARRATIVE[narrativeIndex]);
        } else {
            sb.append(PROGRESS_NARRATIVE[PROGRESS_NARRATIVE.length - 1]);
        }

        return sb.toString();
    }

    // ==================== 内部数据结构 ====================

    /** 语义对照对 */
    public static class ContrastPair {
        public final String nodeA;
        public final String nodeB;
        public final String theme;
        public final String description;

        public ContrastPair(String nodeA, String nodeB, String theme, String description) {
            this.nodeA = nodeA;
            this.nodeB = nodeB;
            this.theme = theme;
            this.description = description;
        }

        public String getOtherNode(String nodeId) {
            if (nodeA.equals(nodeId)) return nodeB;
            if (nodeB.equals(nodeId)) return nodeA;
            return null;
        }
    }

    /** 认知路径 */
    public static class CognitivePath {
        public final String name;
        public final List<String> nodeIds;
        public final String description;

        public CognitivePath(String name, List<String> nodeIds, String description) {
            this.name = name;
            this.nodeIds = nodeIds;
            this.description = description;
        }
    }
}
