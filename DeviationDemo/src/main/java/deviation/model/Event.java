package deviation.model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Event {

    public enum EventType {
        NORMAL("普通事件", 10.0),
        IMPORTANT("重要事件", 3.0),
        STRUCTURAL("结构性事件", 1.0);

        private final String name;
        private final double probability;

        EventType(String name, double probability) {
            this.name = name;
            this.probability = probability;
        }

        public String getName() { return name; }
        public double getProbability() { return probability; }
    }

    public enum Category {
        ACADEMIC_PRESSURE("学业压力"),
        POLICY_CHANGE("制度变化"),
        ENVIRONMENTAL("环境扰动"),
        INTERPERSONAL("人际竞争"),
        TEACHER_RELATION("教师关系"),
        FAMILY_RELATION("家庭关系"),
        RIVAL_RELATION("对手关系");

        private final String name;

        Category(String name) { this.name = name; }

        public String getName() { return name; }
    }

    private String id;
    private String title;
    private String description;
    private Map<Identity, String> identityDescriptions;
    private EventType type;
    private Category category;
    private List<EventOption> options;
    private Map<Identity, List<EventOption>> identityOptions;
    private boolean onceOnly;   // 是否一次性事件：触发一次后不再作为候选

    public Event(String id, String title, String description, EventType type, Category category) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.type = type;
        this.category = category;
        this.options = new ArrayList<>();
        this.identityDescriptions = new HashMap<>();
        this.identityOptions = new HashMap<>();
    }

    public void addOption(EventOption option) {
        options.add(option);
    }

    public void addIdentityDescription(Identity identity, String description) {
        identityDescriptions.put(identity, description);
    }

    public void addIdentityOption(Identity identity, EventOption option) {
        identityOptions.computeIfAbsent(identity, k -> new ArrayList<>()).add(option);
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    
    public String getDescriptionForIdentity(Identity identity) {
        return identityDescriptions.getOrDefault(identity, description);
    }
    
    public EventType getType() { return type; }
    public Category getCategory() { return category; }
    
    public boolean isOnceOnly() { return onceOnly; }
    public void setOnceOnly(boolean onceOnly) { this.onceOnly = onceOnly; }
    
    public List<EventOption> getOptionsForIdentity(Identity identity) {
        if (identityOptions.containsKey(identity)) {
            return identityOptions.get(identity);
        }
        return options;
    }
    
    public List<EventOption> getOptions() { return options; }

    public static class EventOption {
        private String text;
        private double fatigueChange;
        private double emotionChange;
        private double confidenceChange;
        private double selfConsistencyChange;
        private int futureWeeksImpact;
        private double futureEfficiencyBonus;
        private Subject targetSubject;
        private double masteryBonus;

        public EventOption(String text) {
            this.text = text;
            this.fatigueChange = 0;
            this.emotionChange = 0;
            this.confidenceChange = 0;
            this.selfConsistencyChange = 0;
            this.futureWeeksImpact = 0;
            this.futureEfficiencyBonus = 0;
            this.targetSubject = null;
            this.masteryBonus = 0;
        }

        public EventOption fatigue(double change) { this.fatigueChange = change; return this; }
        public EventOption emotion(double change) { this.emotionChange = change; return this; }
        public EventOption confidence(double change) { this.confidenceChange = change; return this; }
        public EventOption selfConsistency(double change) { this.selfConsistencyChange = change; return this; }
        public EventOption futureWeeks(int weeks) { this.futureWeeksImpact = weeks; return this; }
        public EventOption efficiencyBonus(double bonus) { this.futureEfficiencyBonus = bonus; return this; }
        public EventOption subject(Subject subject) { this.targetSubject = subject; return this; }
        public EventOption mastery(double bonus) { this.masteryBonus = bonus; return this; }

        public String getText() { return text; }
        public double getFatigueChange() { return fatigueChange; }
        public double getEmotionChange() { return emotionChange; }
        public double getConfidenceChange() { return confidenceChange; }
        public double getSelfConsistencyChange() { return selfConsistencyChange; }
        public int getFutureWeeksImpact() { return futureWeeksImpact; }
        public double getFutureEfficiencyBonus() { return futureEfficiencyBonus; }
        public Subject getTargetSubject() { return targetSubject; }
        public double getMasteryBonus() { return masteryBonus; }

        public String getEffectsDescription(Identity identity) {
            StringBuilder sb = new StringBuilder();
            
            double finalFatigue = fatigueChange;
            double finalEmotion = emotionChange;
            double finalEfficiencyBonus = futureEfficiencyBonus;
            
            // 人格默认倾向加成
            if (identity == Identity.EXTREME_EXECUTOR) {
                finalEfficiencyBonus += 0.05;
                finalFatigue += 5;
                sb.append("【极限执行者】效率+5%，疲劳+5\n");
            } else if (identity == Identity.STEADY_MANAGER) {
                finalEmotion += 3;
                sb.append("【稳态管理者】情绪+3\n");
            } else if (identity == Identity.RECOVERY_PLANNER) {
                finalFatigue -= 5;
                finalEmotion += 2;
                sb.append("【恢复规划者】疲劳-5，情绪+2\n");
            } else if (identity == Identity.INFO_HUNTER) {
                finalEfficiencyBonus += 0.03;
                sb.append("【信息猎手】效率+3%\n");
            }
            
            if (finalFatigue != 0)
                sb.append(String.format("疲劳 %+.0f\n", finalFatigue));
            if (finalEmotion != 0)
                sb.append(String.format("情绪 %+.0f\n", finalEmotion));
            if (confidenceChange != 0)
                sb.append(String.format("自信 %+.0f\n", confidenceChange));
            if (selfConsistencyChange != 0)
                sb.append(String.format("一致性 %+.0f\n", selfConsistencyChange));
            if (targetSubject != null && masteryBonus != 0)
                sb.append(String.format("%s掌握度 %+.0f\n", targetSubject.getName(), masteryBonus));
            if (futureWeeksImpact > 0 && finalEfficiencyBonus != 0)
                sb.append(String.format("未来%d周效率 %+d%%", futureWeeksImpact, (int)(finalEfficiencyBonus * 100)));
            return sb.toString().trim();
        }
        
        // 应用人格加成后的实际效果
        public double getFinalFatigueChange(Identity identity) {
            double val = fatigueChange;
            if (identity == Identity.EXTREME_EXECUTOR) val += 5;
            else if (identity == Identity.RECOVERY_PLANNER) val -= 5;
            return val;
        }
        
        public double getFinalEmotionChange(Identity identity) {
            double val = emotionChange;
            if (identity == Identity.STEADY_MANAGER) val += 3;
            else if (identity == Identity.RECOVERY_PLANNER) val += 2;
            return val;
        }
        
        public double getFinalEfficiencyBonus(Identity identity) {
            double val = futureEfficiencyBonus;
            if (identity == Identity.EXTREME_EXECUTOR) val += 0.05;
            else if (identity == Identity.INFO_HUNTER) val += 0.03;
            return val;
        }
    }
}
