package deviation.model.snapshot;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * GameSnapshot：正式可恢复的游戏存档 DTO（schema 版本化，effectively immutable）。
 *
 * 仅保存 gameplay-authoritative 领域状态；不序列化 Engine / Random / UI / WeakHashMap。
 * 说明见各类 Snapshot：恢复时重新构造 Engine。
 */
public final class GameSnapshot {

    private final int schemaVersion;
    private final int currentWeek;
    private final boolean termCompleted;
    private final int playerIndex;
    private final List<StudentSnapshot> students;
    private final Map<Integer, WeekPlanSnapshot> weekPlans;
    private final List<Integer> timetableWeeks;          // 存在课表的周（重建用）
    private final MobilityStateSnapshot mobility;
    private final EventStateSnapshot eventState;
    private final RuleStateSnapshot ruleState;
    private final ResearchSnapshot research;

    public GameSnapshot(int schemaVersion, int currentWeek, boolean termCompleted,
                        int playerIndex, List<StudentSnapshot> students,
                        Map<Integer, WeekPlanSnapshot> weekPlans, List<Integer> timetableWeeks,
                        MobilityStateSnapshot mobility, EventStateSnapshot eventState,
                        RuleStateSnapshot ruleState, ResearchSnapshot research) {
        this.schemaVersion = schemaVersion;
        this.currentWeek = currentWeek;
        this.termCompleted = termCompleted;
        this.playerIndex = playerIndex;
        this.students = Collections.unmodifiableList(new ArrayList<>(students));
        this.weekPlans = Collections.unmodifiableMap(new LinkedHashMap<>(weekPlans));
        this.timetableWeeks = Collections.unmodifiableList(new ArrayList<>(timetableWeeks));
        this.mobility = mobility;
        this.eventState = eventState;
        this.ruleState = ruleState;
        this.research = research;
    }

    public int getSchemaVersion() { return schemaVersion; }
    public int getCurrentWeek() { return currentWeek; }
    public boolean isTermCompleted() { return termCompleted; }
    public int getPlayerIndex() { return playerIndex; }
    public List<StudentSnapshot> getStudents() { return students; }
    public Map<Integer, WeekPlanSnapshot> getWeekPlans() { return weekPlans; }
    public List<Integer> getTimetableWeeks() { return timetableWeeks; }
    public MobilityStateSnapshot getMobility() { return mobility; }
    public EventStateSnapshot getEventState() { return eventState; }
    public RuleStateSnapshot getRuleState() { return ruleState; }
    public ResearchSnapshot getResearch() { return research; }

    /** Research 运行时：按 nodeId → 进度 保存（authoritative），restore 直接还原不触发事件 */
    public static final class ResearchSnapshot {
        private final Map<String, Integer> observation;   // nodeId → progressWeeks
        private final Map<String, Integer> method;        // nodeId → progressWeeks

        public ResearchSnapshot(Map<String, Integer> observation, Map<String, Integer> method) {
            this.observation = observation != null
                ? Collections.unmodifiableMap(new LinkedHashMap<>(observation)) : Collections.emptyMap();
            this.method = method != null
                ? Collections.unmodifiableMap(new LinkedHashMap<>(method)) : Collections.emptyMap();
        }
        public Map<String, Integer> getObservation() { return observation; }
        public Map<String, Integer> getMethod() { return method; }
    }

    // ==================== Student ====================

    public static final class StudentSnapshot {
        private final String name;
        private final boolean isPlayer;
        private final String npcProfile;    // nullable
        private final String tier;          // base tier name
        private final double totalScore;
        private final double lastTotalScore;
        private final int classRank;
        private final int lastClassRank;
        private final int schoolRank;
        private final int lastSchoolRank;
        private final double fatigue;
        private final double emotion;
        private final double confidence;
        private final double selfConsistency;
        private final Map<String, SubjectStateSnapshot> subjects;   // Subject.name → snapshot
        private final ExamProfileSnapshot examProfile;
        private final Map<String, AcademicBaselineSnapshot> baselines; // Subject.name → snapshot
        private final ExamResultSnapshot latestExam;
        private final List<EffectSnapshot> effects;

        public StudentSnapshot(String name, boolean isPlayer, String npcProfile, String tier,
                               double totalScore, double lastTotalScore, int classRank, int lastClassRank,
                               int schoolRank, int lastSchoolRank, double fatigue, double emotion,
                               double confidence, double selfConsistency,
                               Map<String, SubjectStateSnapshot> subjects, ExamProfileSnapshot examProfile,
                               Map<String, AcademicBaselineSnapshot> baselines, ExamResultSnapshot latestExam,
                               List<EffectSnapshot> effects) {
            this.name = name;
            this.isPlayer = isPlayer;
            this.npcProfile = npcProfile;
            this.tier = tier;
            this.totalScore = totalScore;
            this.lastTotalScore = lastTotalScore;
            this.classRank = classRank;
            this.lastClassRank = lastClassRank;
            this.schoolRank = schoolRank;
            this.lastSchoolRank = lastSchoolRank;
            this.fatigue = fatigue;
            this.emotion = emotion;
            this.confidence = confidence;
            this.selfConsistency = selfConsistency;
            this.subjects = Collections.unmodifiableMap(new LinkedHashMap<>(subjects));
            this.examProfile = examProfile;
            this.baselines = Collections.unmodifiableMap(new LinkedHashMap<>(baselines));
            this.latestExam = latestExam;
            this.effects = Collections.unmodifiableList(new ArrayList<>(effects));
        }

        public String getName() { return name; }
        public boolean isPlayer() { return isPlayer; }
        public String getNpcProfile() { return npcProfile; }
        public String getTier() { return tier; }
        public double getTotalScore() { return totalScore; }
        public double getLastTotalScore() { return lastTotalScore; }
        public int getClassRank() { return classRank; }
        public int getLastClassRank() { return lastClassRank; }
        public int getSchoolRank() { return schoolRank; }
        public int getLastSchoolRank() { return lastSchoolRank; }
        public double getFatigue() { return fatigue; }
        public double getEmotion() { return emotion; }
        public double getConfidence() { return confidence; }
        public double getSelfConsistency() { return selfConsistency; }
        public Map<String, SubjectStateSnapshot> getSubjects() { return subjects; }
        public ExamProfileSnapshot getExamProfile() { return examProfile; }
        public Map<String, AcademicBaselineSnapshot> getBaselines() { return baselines; }
        public ExamResultSnapshot getLatestExam() { return latestExam; }
        public List<EffectSnapshot> getEffects() { return effects; }
    }

    public static final class SubjectStateSnapshot {
        private final double mastery, proficiency, forgetting, confidence, trend, lastScore, currentScore;
        public SubjectStateSnapshot(double mastery, double proficiency, double forgetting,
                                    double confidence, double trend, double lastScore, double currentScore) {
            this.mastery = mastery; this.proficiency = proficiency; this.forgetting = forgetting;
            this.confidence = confidence; this.trend = trend;
            this.lastScore = lastScore; this.currentScore = currentScore;
        }
        public double getMastery() { return mastery; }
        public double getProficiency() { return proficiency; }
        public double getForgetting() { return forgetting; }
        public double getConfidence() { return confidence; }
        public double getTrend() { return trend; }
        public double getLastScore() { return lastScore; }
        public double getCurrentScore() { return currentScore; }
    }

    public static final class ExamProfileSnapshot {
        private final Map<String, Double> abilityVector;
        private final double consistency;
        private final Map<String, Double> biasProfile;

        public ExamProfileSnapshot(Map<String, Double> abilityVector, double consistency,
                                   Map<String, Double> biasProfile) {
            this.abilityVector = Collections.unmodifiableMap(new LinkedHashMap<>(abilityVector));
            this.consistency = consistency;
            this.biasProfile = Collections.unmodifiableMap(new LinkedHashMap<>(biasProfile));
        }
        public Map<String, Double> getAbilityVector() { return abilityVector; }
        public double getConsistency() { return consistency; }
        public Map<String, Double> getBiasProfile() { return biasProfile; }
    }

    public static final class AcademicBaselineSnapshot {
        private final double mastery, proficiency, confidence, forgetting, trend;
        public AcademicBaselineSnapshot(double mastery, double proficiency, double confidence,
                                        double forgetting, double trend) {
            this.mastery = mastery; this.proficiency = proficiency; this.confidence = confidence;
            this.forgetting = forgetting; this.trend = trend;
        }
        public double getMastery() { return mastery; }
        public double getProficiency() { return proficiency; }
        public double getConfidence() { return confidence; }
        public double getForgetting() { return forgetting; }
        public double getTrend() { return trend; }
    }

    public static final class ExamResultSnapshot {
        private final int examWeek;
        private final Map<String, Double> subjectScores;
        private final double expectedTotal;
        private final String difficultyLabel;

        public ExamResultSnapshot(int examWeek, Map<String, Double> subjectScores,
                                  double expectedTotal, String difficultyLabel) {
            this.examWeek = examWeek;
            this.subjectScores = Collections.unmodifiableMap(new LinkedHashMap<>(subjectScores));
            this.expectedTotal = expectedTotal;
            this.difficultyLabel = difficultyLabel;
        }
        public int getExamWeek() { return examWeek; }
        public Map<String, Double> getSubjectScores() { return subjectScores; }
        public double getExpectedTotal() { return expectedTotal; }
        public String getDifficultyLabel() { return difficultyLabel; }
    }

    public static final class EffectSnapshot {
        private final String sourceId;
        private final String effectType;
        private final double value;
        private final int duration;          // 当前剩余周数
        private final boolean stackable;
        private final String sourceCategory;
        private final String layer;
        private final String reasonId;

        public EffectSnapshot(String sourceId, String effectType, double value, int duration,
                              boolean stackable, String sourceCategory, String layer, String reasonId) {
            this.sourceId = sourceId;
            this.effectType = effectType;
            this.value = value;
            this.duration = duration;
            this.stackable = stackable;
            this.sourceCategory = sourceCategory;
            this.layer = layer;
            this.reasonId = reasonId;
        }
        public String getSourceId() { return sourceId; }
        public String getEffectType() { return effectType; }
        public double getValue() { return value; }
        public int getDuration() { return duration; }
        public boolean isStackable() { return stackable; }
        public String getSourceCategory() { return sourceCategory; }
        public String getLayer() { return layer; }
        public String getReasonId() { return reasonId; }
    }

    // ==================== WeekPlan ====================

    public static final class WeekPlanSnapshot {
        private final int weekIndex;
        private final Map<String, String> studyChoices;
        private final Map<String, String> weekendActions;

        public WeekPlanSnapshot(int weekIndex, Map<String, String> studyChoices, Map<String, String> weekendActions) {
            this.weekIndex = weekIndex;
            this.studyChoices = Collections.unmodifiableMap(new LinkedHashMap<>(studyChoices));
            this.weekendActions = Collections.unmodifiableMap(new LinkedHashMap<>(weekendActions));
        }
        public int getWeekIndex() { return weekIndex; }
        public Map<String, String> getStudyChoices() { return studyChoices; }
        public Map<String, String> getWeekendActions() { return weekendActions; }
    }

    // ==================== Mobility ====================

    public static final class MobilityStateSnapshot {
        private final List<MobilityRecordSnapshot> records;
        public MobilityStateSnapshot(List<MobilityRecordSnapshot> records) {
            this.records = Collections.unmodifiableList(new ArrayList<>(records));
        }
        public List<MobilityRecordSnapshot> getRecords() { return records; }
    }

    public static final class MobilityRecordSnapshot {
        private final int studentIndex;      // 对应 GameSnapshot.students 下标（稳定 key）
        private final String originalTier;
        private final String currentMobilityTier;   // nullable
        private final int mobilityStartExam;
        private final int lastTransitionExam;
        private final List<ExamDirectionSnapshot> history;

        public MobilityRecordSnapshot(int studentIndex, String originalTier, String currentMobilityTier,
                                      int mobilityStartExam, int lastTransitionExam,
                                      List<ExamDirectionSnapshot> history) {
            this.studentIndex = studentIndex;
            this.originalTier = originalTier;
            this.currentMobilityTier = currentMobilityTier;
            this.mobilityStartExam = mobilityStartExam;
            this.lastTransitionExam = lastTransitionExam;
            this.history = Collections.unmodifiableList(new ArrayList<>(history));
        }
        public int getStudentIndex() { return studentIndex; }
        public String getOriginalTier() { return originalTier; }
        public String getCurrentMobilityTier() { return currentMobilityTier; }
        public int getMobilityStartExam() { return mobilityStartExam; }
        public int getLastTransitionExam() { return lastTransitionExam; }
        public List<ExamDirectionSnapshot> getHistory() { return history; }
    }

    public static final class ExamDirectionSnapshot {
        private final String direction;         // UP / DOWN / NONE
        private final double deviationRatio;
        public ExamDirectionSnapshot(String direction, double deviationRatio) {
            this.direction = direction;
            this.deviationRatio = deviationRatio;
        }
        public String getDirection() { return direction; }
        public double getDeviationRatio() { return deviationRatio; }
    }

    // ==================== Event ====================

    public static final class EventStateSnapshot {
        private final List<String> triggeredOnceEventIds;
        private final int futureBonusWeeksRemaining;
        private final double futureEfficiencyBonus;
        private final List<ScheduledEventActionSnapshot> scheduled;

        public EventStateSnapshot(List<String> triggeredOnceEventIds, int futureBonusWeeksRemaining,
                                  double futureEfficiencyBonus, List<ScheduledEventActionSnapshot> scheduled) {
            this.triggeredOnceEventIds = Collections.unmodifiableList(new ArrayList<>(triggeredOnceEventIds));
            this.futureBonusWeeksRemaining = futureBonusWeeksRemaining;
            this.futureEfficiencyBonus = futureEfficiencyBonus;
            this.scheduled = Collections.unmodifiableList(new ArrayList<>(scheduled));
        }
        public List<String> getTriggeredOnceEventIds() { return triggeredOnceEventIds; }
        public int getFutureBonusWeeksRemaining() { return futureBonusWeeksRemaining; }
        public double getFutureEfficiencyBonus() { return futureEfficiencyBonus; }
        public List<ScheduledEventActionSnapshot> getScheduled() { return scheduled; }
    }

    public static final class ScheduledEventActionSnapshot {
        private final String actionType;      // FutureActionType name
        private final double value;
        private final int targetStudentIndex; // 目标学生下标（-1 表示无目标，仅计数）
        private final int remainingWeeks;

        public ScheduledEventActionSnapshot(String actionType, double value,
                                            int targetStudentIndex, int remainingWeeks) {
            this.actionType = actionType;
            this.value = value;
            this.targetStudentIndex = targetStudentIndex;
            this.remainingWeeks = remainingWeeks;
        }
        public String getActionType() { return actionType; }
        public double getValue() { return value; }
        public int getTargetStudentIndex() { return targetStudentIndex; }
        public int getRemainingWeeks() { return remainingWeeks; }
    }

    // ==================== Rule ====================

    public static final class RuleStateSnapshot {
        private final double confidence;
        private final double fatigue;
        private final double emotion;
        private final double risk;

        public RuleStateSnapshot(double confidence, double fatigue, double emotion, double risk) {
            this.confidence = confidence;
            this.fatigue = fatigue;
            this.emotion = emotion;
            this.risk = risk;
        }
        public double getConfidence() { return confidence; }
        public double getFatigue() { return fatigue; }
        public double getEmotion() { return emotion; }
        public double getRisk() { return risk; }
    }
}