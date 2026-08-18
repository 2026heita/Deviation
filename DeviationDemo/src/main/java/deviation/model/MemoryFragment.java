package deviation.model;

/**
 * 记忆碎片类 - 记录玩家的重要人生经历
 */
public class MemoryFragment {
    public enum MemoryType {
        ACADEMIC_CRASH("考试崩盘", -2),
        ACADEMIC_BREAKTHROUGH("重大突破", 2),
        FIRST_TOP_1("班级第一", 3),
        IDENTITY_CRISIS("人格危机", -1),
        IDENTITY_STABILIZED("人格稳定", 1),
        IDENTITY_CHANGED("人格重塑", 2),
        TEACHER_NOTICED("老师关注", 1),
        CLASS_REJECTION("班级排斥", -1),
        FAMILY_CONFLICT("家庭冲突", -2),
        LIFESTYLE_SHIFT("生活转变", 0);
        
        private final String displayText;
        private final int emotionalWeight; // -3 到 +3
        
        MemoryType(String text, int weight) {
            this.displayText = text;
            this.emotionalWeight = weight;
        }
        
        public String getDisplayText() { return displayText; }
        public int getEmotionalWeight() { return emotionalWeight; }
    }
    
    private final int week;
    private final MemoryType type;
    private final Identity relatedIdentity;
    private final String description;
    
    public MemoryFragment(int week, MemoryType type, Identity relatedIdentity, String description) {
        this.week = week;
        this.type = type;
        this.relatedIdentity = relatedIdentity;
        this.description = description;
    }
    
    // Getters
    public int getWeek() { return week; }
    public MemoryType getType() { return type; }
    public Identity getRelatedIdentity() { return relatedIdentity; }
    public String getDescription() { return description; }
    
    public String toString() {
        return String.format("[第 %d 周] %s - %s", week, type.getDisplayText(), description);
    }
}
