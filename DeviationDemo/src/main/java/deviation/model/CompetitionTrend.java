package deviation.model;

public enum CompetitionTrend {
    RISING("上升"),
    STABLE("稳定"),
    FALLING("下降"),
    SURGING("飙升"),
    PLUMMETING("暴跌");

    private final String label;

    CompetitionTrend(String label) {
        this.label = label;
    }

    public String getLabel() { return label; }

    public static CompetitionTrend fromWeeklyDelta(double delta) {
        if (delta > 15.0) return SURGING;
        if (delta > 8.0) return RISING;
        if (delta < -12.0) return PLUMMETING;
        if (delta < -5.0) return FALLING;
        return STABLE;
    }
}
