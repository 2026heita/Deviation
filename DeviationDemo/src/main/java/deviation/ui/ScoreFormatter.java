package deviation.ui;

public final class ScoreFormatter {

    /**
     * 四舍五入到 0.5 精度
     * 531.2 → 531.0
     * 531.5 → 531.5
     * 531.8 → 532.0
     */
    public static double roundToHalf(double value) {
        return Math.round(value * 2) / 2.0;
    }

    public static String format(double value) {
        double rounded = roundToHalf(value);
        if (rounded == Math.floor(rounded)) {
            return String.valueOf((int) rounded);
        }
        return String.valueOf(rounded);
    }

    public static String formatRank(int rank) {
        if (rank <= 0) return "？？";
        return "第" + rank + "名";
    }

    public static String formatRankChange(int change) {
        if (change > 0) return "↑" + change;
        if (change < 0) return "↓" + Math.abs(change);
        return "—";
    }
}
