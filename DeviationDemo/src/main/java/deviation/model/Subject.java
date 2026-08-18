package deviation.model;

/**
 * 科目枚举
 * Core: 语文, 数学, 英语, 物理, 化学, 生物, 历史, 地理, 政治
 * Elective: 美术, 音乐, 体育, 信息, 心理
 */
public enum Subject {
    // ===== 核心科目 =====
    CHINESE("语文", true, false, true, false),
    MATH("数学", true, true, false, false),
    ENGLISH("英语", true, false, true, false),
    PHYSICS("物理", true, true, false, false),
    CHEMISTRY("化学", true, true, false, false),
    BIOLOGY("生物", true, true, false, false),
    HISTORY("历史", true, false, true, false),
    GEOGRAPHY("地理", true, false, true, false),
    POLITICS("政治", true, false, true, false),

    // ===== 选修科目（水课） =====
    ART("美术", false, false, false, true),
    MUSIC("音乐", false, false, false, true),
    PE("体育", false, false, false, true),
    IT("信息", false, false, false, true),
    PSYCHOLOGY("心理", false, false, false, true);

    private final String chineseName;
    private final boolean isCore;
    private final boolean isScience;  // 数理化生
    private final boolean isArts;     // 语文英语历史地理政治
    private final boolean isWaterSubject;  // 音体美信心（状态调节科目）

    Subject(String chineseName, boolean isCore, boolean isScience, boolean isArts, boolean isWaterSubject) {
        this.chineseName = chineseName;
        this.isCore = isCore;
        this.isScience = isScience;
        this.isArts = isArts;
        this.isWaterSubject = isWaterSubject;
    }

    public String getChineseName() { return chineseName; }
    /** @deprecated Use getChineseName() */
    @Deprecated
    public String getName() { return chineseName; }
    public boolean isCore() { return isCore; }
    public boolean isScience() { return isScience; }
    public boolean isArts() { return isArts; }
    public boolean isWaterSubject() { return isWaterSubject; }

    @Override
    public String toString() {
        return chineseName;
    }

    /**
     * 获取所有核心科目
     */
    public static Subject[] coreSubjects() {
        return new Subject[]{CHINESE, MATH, ENGLISH, PHYSICS, CHEMISTRY, BIOLOGY, HISTORY, GEOGRAPHY, POLITICS};
    }

    /**
     * 获取所有理科科目
     */
    public static Subject[] scienceSubjects() {
        return new Subject[]{MATH, PHYSICS, CHEMISTRY, BIOLOGY};
    }

    /**
     * 获取所有文科科目
     */
    public static Subject[] artsSubjects() {
        return new Subject[]{CHINESE, ENGLISH, HISTORY, GEOGRAPHY, POLITICS};
    }

    /**
     * 获取所有选修/水课科目（音体美信心）
     */
    public static Subject[] waterSubjects() {
        return new Subject[]{ART, MUSIC, PE, IT, PSYCHOLOGY};
    }

    /**
     * 获取所有选修科目（同 waterSubjects）
     */
    public static Subject[] electiveSubjects() {
        return waterSubjects();
    }

    /**
     * 各科满分（语数英 150，其余 100）
     */
    public double getMaxScore() {
        return (this == CHINESE || this == MATH || this == ENGLISH) ? 150.0 : 100.0;
    }

    /**
     * 根据中文名称获取科目枚举
     * @param chineseName 中文名称（如"数学"、"语文"等）
     * @return 对应的科目枚举，如果找不到返回 null
     */
    public static Subject fromChineseName(String chineseName) {
        if (chineseName == null || chineseName.isEmpty()) {
            return null;
        }
        for (Subject subject : values()) {
            if (subject.chineseName.equals(chineseName)) {
                return subject;
            }
        }
        return null;
    }
}
