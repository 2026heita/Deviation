package deviation.ui;

import deviation.model.PerceptionLayer;
import deviation.model.Student;
import deviation.model.Subject;

/**
 * 唯一总分计算入口。
 * 
 * 所有 UI 组件必须通过此服务获取总分，禁止：
 * - student.totalScore
 * - perception.midpoint 直接作为总分
 * - UI 内部临时 sum
 */
public final class ScoreAggregationService {

    public static class AggregationResult {
        private final double totalMin;
        private final double totalMax;
        private final double totalMid;

        public AggregationResult(double totalMin, double totalMax, double totalMid) {
            this.totalMin = totalMin;
            this.totalMax = totalMax;
            this.totalMid = totalMid;
        }

        public double getTotalMin() { return totalMin; }
        public double getTotalMax() { return totalMax; }
        public double getTotalMid() { return totalMid; }

        public String formatRange() {
            if (totalMin == totalMax) {
                return String.valueOf((int) Math.round(totalMid));
            }
            return String.format("[%.0f~%.0f]", totalMin, totalMax);
        }
    }

    /**
     * 按科目感知结果聚合总分（唯一入口）
     */
    public static AggregationResult aggregate(java.util.List<PerceptionLayer.PerceptionResult> results) {
        double sumMin = 0, sumMax = 0, sumMid = 0;
        for (PerceptionLayer.PerceptionResult r : results) {
            sumMin += r.getMin();
            sumMax += r.getMax();
            sumMid += r.getMidpoint();
        }
        AggregationResult result = new AggregationResult(sumMin, sumMax, sumMid);
        assertGuard(sumMin, sumMax, result);
        return result;
    }

    private static void assertGuard(double sumMin, double sumMax, AggregationResult result) {
        if (Double.compare(result.getTotalMin(), sumMin) != 0 || Double.compare(result.getTotalMax(), sumMax) != 0) {
            System.err.println("[AGGREGATION_GUARD] MISMATCH! sumMin=" + sumMin + " vs result.min=" + result.getTotalMin()
                + ", sumMax=" + sumMax + " vs result.max=" + result.getTotalMax());
        }
    }
}
