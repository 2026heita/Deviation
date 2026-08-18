package deviation.model;

/**
 * PerceptionLayer：统一感知变换层（唯一允许做 displayScore 偏移的地方）
 *
 * 职责：
 *   - 输入 realScore + 学生信息，输出 display range（min, max, midpoint）
 *   - 禁止 View 层参与数值计算
 *   - 禁止双重中心化
 *
 * 核心原则：
 *   - "所有信息始终存在，只是清晰度不同"
 *   - 是 "soft transform layer（模糊层）"，不是 "mask system（遮蔽系统）"
 *   - 永远不返回 null / 0 / unknown
 *
 * 规则：
 *   | phase | 显示范围        |
 *   | ----- | ------------ |
 *   | 0     | [mean ± 100] |
 *   | 1     | [mean ± 80]  |
 *   | 2     | [mean ± 50]  |
 *   | 3     | [mean ± 20]  |
 *   | 4+    | exact        |
 *   - 玩家：固定偏移 ±30
 *
 * 禁止：
 *   - Math.max(300, ...) 等 baseline clamp
 *   - normalize / baseline 变换
 *   - realScore 作为"已中心化数据"再次减去基准
 *   - random(-30, 30) 等随机初始化
 *   - phase <= 0 返回 unknown
 */
public final class PerceptionLayer {

    public static PerceptionResult calculate(Student student) {
        return calculate(student, student.isPlayer(), false);
    }

    public static PerceptionResult calculate(Student student, boolean isExamPublishWeek) {
        return calculate(student, student.isPlayer(), isExamPublishWeek);
    }

    private static PerceptionResult calculate(Student student, boolean isPlayer, boolean isExamPublishWeek) {
        double realScore = student.getTotalScore();

        if (isPlayer) {
            return calculateForPlayer(realScore, isExamPublishWeek);
        }

        int phase = student.getInfoUnlockPhase();
        return calculateForNpc(realScore, phase);
    }

    private static PerceptionResult calculateForPlayer(double realScore, boolean isExamPublishWeek) {
        if (isExamPublishWeek) {
            return new PerceptionResult(realScore, realScore, realScore);
        }
        double min = realScore - 30.0;
        double max = realScore + 30.0;
        double midpoint = (min + max) / 2.0;
        return new PerceptionResult(min, max, midpoint);
    }

    private static PerceptionResult calculateForNpc(double realScore, int phase) {
        double min, max;
        switch (phase) {
            case 0:
                min = realScore - 100.0;
                max = realScore + 100.0;
                break;
            case 1:
                min = realScore - 80.0;
                max = realScore + 80.0;
                break;
            case 2:
                min = realScore - 50.0;
                max = realScore + 50.0;
                break;
            case 3:
                min = realScore - 20.0;
                max = realScore + 20.0;
                break;
            default:
                min = realScore;
                max = realScore;
                break;
        }
        double midpoint = (min + max) / 2.0;
        return new PerceptionResult(min, max, midpoint);
    }

    /**
     * Perception 计算结果
     */
    public static final class PerceptionResult {
        private final double min;
        private final double max;
        private final double midpoint;

        public PerceptionResult(double min, double max, double midpoint) {
            this.min = min;
            this.max = max;
            this.midpoint = midpoint;
        }

        public double getMin() { return min; }
        public double getMax() { return max; }
        public double getMidpoint() { return midpoint; }
    }
}
