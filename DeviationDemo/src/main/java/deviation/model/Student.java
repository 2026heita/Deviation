package deviation.model;

import deviation.engine.BeliefEngine;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class Student implements deviation.gameplay.effect.EffectReceiver {
    private String name;
    private boolean isPlayer;
    private NpcProfile npcProfile;
    private Random initRandom;
    private Map<Subject, SubjectState> subjects;
    
    // 连续状态变量（从 int 改为 double）
    private double fatigue;
    private double emotion;
    private double confidence;
    private double selfConsistency;
    
    private double totalScore;
    private double lastTotalScore;
    private int classRank;
    private int lastClassRank;
    private int schoolRank;
    private int lastSchoolRank;
    private List<String> logs;
    private WeeklyPlan currentPlan;
    private WeeklyPlan lastWeekPlan;
    
    // 跨周轨迹变量
    private double fatigueMemory;
    private double strategyInertia;
    private double stabilityMemory;
    
    // 历史策略记忆
    private double sprintHistoryWeight;
    private double stableHistoryWeight;
    private double mixedHistoryWeight;
    
    // 新增：连续状态流系统
    private double fatigueMomentum;       // 疲劳惯性
    private double emotionMomentum;       // 情绪惯性
    private double potentialEnergy;       // 状态势能场
    
    // 新增：预测系统基线
    private double performanceBaseline;   // 个体表现基线
    private double lastExamScore;         // 上次考试分数
    
    // 新增：时间连续权重衰减
    private double[] recentStrategyWeights; // 最近N周的策略权重
    private static final int RECENT_WEEKS = 8;
    
    // 新增：人格固化系统
    private Identity identity;
    private double aggressiveTendency;
    private double stableTendency;
    private double recoveryTendency;
    private double explorationTendency;
    private int consecutiveIdentityWeeks;
    
    // 新增：人格生命周期系统 v2
    private double identityStrength;      // 人格强度 (0~100)
    private boolean identityCrisis;       // 是否处于人格危机
    private int crisisWeeks;              // 人格危机持续周数
    private Identity previousIdentity;    // 上一个人格
    private int identityTransitionWeeks;  // 人格转变过渡周数
    
    // 人格联动：NPC对玩家的反应
    private String npcReactionLog;
    
    // 新增：世界响应层（World Response Layer）
    private double classroomReputation;   // 班级印象值 (-100 ~ 100)
    private double teacherAttention;      // 教师关注度 (0 ~ 100)
    private double familyPressure;        // 家庭压力值 (0 ~ 100)
    
    // 新增：叙事记忆层（Narrative Memory Layer）
    private List<MemoryFragment> memoryFragments; // 记忆碎片列表
    
    // 新增：关系线系统
    private double relationshipTeacher;   // 班主任关系值 (-100 ~ 100)
    private double relationshipRival;     // 竞争对手关系值 (-100 ~ 100)
    private double relationshipFamily;    // 家庭关系值 (-100 ~ 100)
    private double relationshipWithPlayer; // NPC对玩家的关系值 (-100 ~ 100)
    
    // 新增：NPC信息可见性系统（认知解锁阶段）
    private int infoUnlockPhase;          // 0: 完全未知, 1: 姓名, 2: 性格倾向, 3: 预测区间, 4: 完全可见
    private boolean nameRevealed;         // 姓名是否已揭示（问题2：默认true！）
    private boolean personalityRevealed;  // 性格倾向是否已揭示
    private boolean predictionRevealed;   // 预测区间是否已揭示
    private double observationLevel;      // 观察程度 (0~100)
    
    // 问题1新增：最后一次考试确认的周数，0表示未确认
    private int lastConfirmedExamWeek;
    private int confirmedClassRank;       // 考试确认的班级排名
    private int confirmedSchoolRank;      // 考试确认的学校排名

    // ExamGenerator：最近一次考试结果快照（不参与 ranking）
    private ExamResult latestExamResult;

    // 考试结构参数（独立于 latent state）
    private ExamProfile examProfile;

    // 学生群体层级（社会结构分布）
    private StudentTier tier;

    // 学业基线快照（用于计算 effectiveAbility）
    private Map<Subject, AcademicBaseline> academicBaselines;

    // Phase K: 效果容器（统一管理 buff/debuff，禁止直接改属性）
    private deviation.gameplay.effect.EffectContainer effectContainer;

    // NPC 每周学业推进数据
    private double weeklyDelta;
    private CompetitionTrend trend;
    private CompetitionType type;
    private int currentRank;

    public Student() {
        this.subjects = new EnumMap<>(Subject.class);
        for (Subject s : Subject.values()) {
            subjects.put(s, new SubjectState());
        }
        this.fatigue = 30.0;
        this.emotion = 55.0;
        this.confidence = 50.0;
        this.selfConsistency = 70.0;
        this.totalScore = 0;
        this.classRank = 6;
        this.lastClassRank = 6;
        this.schoolRank = 300;
        this.lastSchoolRank = 300;
        this.logs = new ArrayList<>();
        
        // 初始化轨迹变量
        this.fatigueMemory = 30.0;
        this.strategyInertia = 0.5;
        this.stabilityMemory = 0.6;
        
        // 初始化历史策略记忆
        this.sprintHistoryWeight = 0.0;
        this.stableHistoryWeight = 0.5;
        this.mixedHistoryWeight = 0.0;
        
        // 初始化连续状态流变量
        this.fatigueMomentum = 0.0;
        this.emotionMomentum = 0.0;
        this.potentialEnergy = 0.0;
        
        // 初始化预测系统变量
        this.performanceBaseline = 500.0;  // 初始基线
        this.lastExamScore = 450.0;        // 初始考试分数
        
        // 初始化时间连续权重
        this.recentStrategyWeights = new double[RECENT_WEEKS];
        
        // 初始化人格固化系统
        this.identity = Identity.NONE;
        this.aggressiveTendency = 0.0;
        this.stableTendency = 0.0;
        this.recoveryTendency = 0.0;
        this.explorationTendency = 0.0;
        this.consecutiveIdentityWeeks = 0;
        
        // 初始化人格生命周期系统 v2
        this.identityStrength = 0.0;
        this.identityCrisis = false;
        this.crisisWeeks = 0;
        this.previousIdentity = Identity.NONE;
        this.identityTransitionWeeks = 0;
        
        // 初始化NPC反应
        this.npcReactionLog = "";
        
        // 初始化世界响应层
        this.classroomReputation = 0.0;
        this.teacherAttention = 50.0;
        this.familyPressure = 30.0;
        
        // 初始化叙事记忆层
        this.memoryFragments = new ArrayList<>();
        
        // 初始化关系线
        this.relationshipTeacher = 0.0;
        this.relationshipRival = 0.0;
        this.relationshipFamily = 30.0;
        this.relationshipWithPlayer = 0.0;
        
        // 初始化信息可见性系统：NPC 默认完全未知（Phase 0），由 InformationUnlockEngine 逐步解锁
        this.infoUnlockPhase = 0;
        this.nameRevealed = false;
        this.personalityRevealed = false;
        this.predictionRevealed = false;
        this.observationLevel = 0.0;
        
        // 问题1：初始化考试确认字段
        this.lastConfirmedExamWeek = 0;
        this.confirmedClassRank = 6;
        this.confirmedSchoolRank = 300;

        // Phase K: 初始化效果容器
        this.effectContainer = new deviation.gameplay.effect.EffectContainer();

        // 初始化 NPC 学业推进数据
        this.weeklyDelta = 0.0;
        this.trend = CompetitionTrend.STABLE;
        this.type = CompetitionType.DEFAULT_STUDENT;
        this.currentRank = 6;

        // 初始化学业基线快照
        this.academicBaselines = new EnumMap<>(Subject.class);

        // 信念状态将由BeliefEngine在创建后初始化
        this.beliefState = null;
    }

    public Student(String name, boolean isPlayer) {
        this();
        this.name = name;
        this.isPlayer = isPlayer;
    }

    public Student(String name, boolean isPlayer, NpcProfile profile) {
        this(name, isPlayer, profile, null);
    }

    public Student(String name, boolean isPlayer, NpcProfile profile, Random initRandom) {
        this(name, isPlayer);
        this.npcProfile = profile;
        this.initRandom = initRandom;
        initByProfile();
        this.initRandom = null;
    }

    private double initRandom() {
        if (this.initRandom != null) return this.initRandom.nextDouble();
        return Math.random();
    }

    private void initByProfile() {
        if (npcProfile == null) return;

        // 按 NPC 类型生成差异化科目能力向量 + 一致性参数
        EnumMap<Subject, Double> ability = new EnumMap<>(Subject.class);
        EnumMap<Subject, Double> bias = new EnumMap<>(Subject.class);
        double consistency;

        switch (npcProfile) {
            case STABLE_TOP:
                // 学霸：全科高能力，高一致性，低波动
                for (Subject s : Subject.coreSubjects()) ability.put(s, 75 + (initRandom() * 10));
                bias.put(Subject.MATH, 5.0);
                bias.put(Subject.PHYSICS, 5.0);
                consistency = 0.85;
                this.fatigue = 25.0;
                this.emotion = 65.0;
                break;

            case MATH_MONSTER:
                // 理科偏科：数理化极高，文科偏低
                ability.put(Subject.MATH, 88.0); ability.put(Subject.PHYSICS, 82.0);
                ability.put(Subject.CHEMISTRY, 78.0); ability.put(Subject.BIOLOGY, 65.0);
                ability.put(Subject.CHINESE, 45.0); ability.put(Subject.ENGLISH, 40.0);
                ability.put(Subject.HISTORY, 35.0); ability.put(Subject.GEOGRAPHY, 40.0);
                ability.put(Subject.POLITICS, 42.0);
                bias.put(Subject.MATH, 15.0); bias.put(Subject.PHYSICS, 10.0);
                bias.put(Subject.CHINESE, -10.0); bias.put(Subject.HISTORY, -15.0);
                consistency = 0.6;
                break;

            case ENGLISH_STABLE:
                // 语言类稳定：英+文科强，理科弱
                ability.put(Subject.ENGLISH, 82.0); ability.put(Subject.CHINESE, 72.0);
                ability.put(Subject.HISTORY, 70.0); ability.put(Subject.POLITICS, 68.0);
                ability.put(Subject.GEOGRAPHY, 65.0); ability.put(Subject.MATH, 50.0);
                ability.put(Subject.PHYSICS, 42.0); ability.put(Subject.CHEMISTRY, 45.0);
                ability.put(Subject.BIOLOGY, 55.0);
                bias.put(Subject.ENGLISH, 12.0); bias.put(Subject.HISTORY, 8.0);
                bias.put(Subject.PHYSICS, -8.0);
                consistency = 0.75;
                break;

            case PHYSICS_TALENT:
                // 物理偏科天才：物理极高，化学数学中等，文科弱
                ability.put(Subject.PHYSICS, 90.0); ability.put(Subject.MATH, 70.0);
                ability.put(Subject.CHEMISTRY, 65.0); ability.put(Subject.BIOLOGY, 60.0);
                ability.put(Subject.CHINESE, 48.0); ability.put(Subject.ENGLISH, 45.0);
                ability.put(Subject.HISTORY, 38.0); ability.put(Subject.GEOGRAPHY, 42.0);
                ability.put(Subject.POLITICS, 40.0);
                bias.put(Subject.PHYSICS, 18.0); bias.put(Subject.HISTORY, -12.0);
                consistency = 0.55;
                break;

            case HISTORY_LATE_BLOOMER:
                // 文科后劲：文科高，理科低，但恢复力强
                ability.put(Subject.HISTORY, 80.0); ability.put(Subject.POLITICS, 75.0);
                ability.put(Subject.GEOGRAPHY, 72.0); ability.put(Subject.CHINESE, 68.0);
                ability.put(Subject.ENGLISH, 62.0); ability.put(Subject.MATH, 45.0);
                ability.put(Subject.PHYSICS, 38.0); ability.put(Subject.CHEMISTRY, 42.0);
                ability.put(Subject.BIOLOGY, 50.0);
                bias.put(Subject.HISTORY, 15.0); bias.put(Subject.PHYSICS, -12.0);
                consistency = 0.5;
                break;

            case HIGH_PRESSURE_SPRINTER:
                // 高压冲刺：能力高但波动大，压力型
                for (Subject s : Subject.coreSubjects()) ability.put(s, 68 + (initRandom() * 12));
                bias.put(Subject.MATH, 8.0); bias.put(Subject.PHYSICS, 6.0);
                consistency = 0.35;
                this.fatigue = 60.0;
                this.emotion = 45.0;
                break;

            case HIDDEN_WORKER:
                // 隐性努力：中等偏上，极稳定
                for (Subject s : Subject.coreSubjects()) ability.put(s, 62 + (initRandom() * 8));
                bias.put(Subject.MATH, 3.0); bias.put(Subject.ENGLISH, 3.0);
                consistency = 0.8;
                break;

            case SLACKER_SWING:
                // 摆烂波动：能力偏低，极度不稳定
                for (Subject s : Subject.coreSubjects()) ability.put(s, 35 + (initRandom() * 20));
                bias.put(Subject.MATH, -5.0); bias.put(Subject.PHYSICS, -5.0);
                consistency = 0.15;
                this.emotion = 40.0;
                this.fatigue = 50.0;
                break;

            case FAMILY_PRESSURE:
                // 家庭压力：中等能力，理科偏高，文科弱
                ability.put(Subject.MATH, 65.0); ability.put(Subject.PHYSICS, 62.0);
                ability.put(Subject.CHEMISTRY, 60.0); ability.put(Subject.ENGLISH, 55.0);
                ability.put(Subject.CHINESE, 50.0); ability.put(Subject.HISTORY, 42.0);
                ability.put(Subject.POLITICS, 45.0); ability.put(Subject.GEOGRAPHY, 48.0);
                ability.put(Subject.BIOLOGY, 55.0);
                bias.put(Subject.MATH, 5.0); bias.put(Subject.HISTORY, -8.0);
                consistency = 0.45;
                break;

            case LATE_RISER:
                // 后期上浮：当前能力低，但潜力高（通过后续成长体现）
                for (Subject s : Subject.coreSubjects()) ability.put(s, 40 + (initRandom() * 15));
                bias.put(Subject.ENGLISH, 5.0); bias.put(Subject.MATH, -3.0);
                consistency = 0.55;
                break;

            case EXTREME_PERFORMER:
                // 极限执行者：极高能力但高压波动
                for (Subject s : Subject.coreSubjects()) ability.put(s, 80 + (initRandom() * 12));
                bias.put(Subject.MATH, 10.0); bias.put(Subject.PHYSICS, 8.0);
                bias.put(Subject.ENGLISH, 5.0);
                consistency = 0.5;
                break;

            case STEADY_MANAGER:
                // 稳态管理者：中等偏高，极度稳定
                for (Subject s : Subject.coreSubjects()) ability.put(s, 58 + (initRandom() * 10));
                bias.put(Subject.CHINESE, 3.0); bias.put(Subject.MATH, 3.0);
                consistency = 0.9;
                break;

            case INFO_HUNTER:
                // 信息猎手：偏科，文科强理科弱
                ability.put(Subject.HISTORY, 72.0); ability.put(Subject.POLITICS, 70.0);
                ability.put(Subject.GEOGRAPHY, 68.0); ability.put(Subject.CHINESE, 65.0);
                ability.put(Subject.ENGLISH, 60.0); ability.put(Subject.MATH, 48.0);
                ability.put(Subject.PHYSICS, 40.0); ability.put(Subject.CHEMISTRY, 44.0);
                ability.put(Subject.BIOLOGY, 52.0);
                bias.put(Subject.HISTORY, 10.0); bias.put(Subject.PHYSICS, -10.0);
                consistency = 0.6;
                break;

            default:
                for (Subject s : Subject.coreSubjects()) ability.put(s, 50.0);
                consistency = 0.5;
                break;
        }

        this.examProfile = new ExamProfile(ability, consistency, bias);

        // 分配 Tier
        this.tier = StudentTier.fromProfile(npcProfile);

        // ===== 能力诊断：打印每个学生初始化后的 ability 向量 =====
        System.out.print("[ABILITY-DIAG] name=" + name + " Tier=" + tier + " | ");
        for (Subject s : Subject.coreSubjects()) {
            System.out.printf("%s=%.0f ", s.getName(), ability.get(s));
        }
        System.out.println(" consistency=" + consistency);

        // 同步写入 SubjectState（latent state）—— 用于监控
        for (Subject s : Subject.values()) {
            SubjectState state = subjects.get(s);
            double ab = examProfile.getAbility(s);
            state.setMastery(ab);
            state.setProficiency(ab * 0.9);
            state.setConfidence(ab * 0.85);
            state.setForgetting(ab * 0.3);
        }

        // 捕获学业基线快照（用于 effectiveAbility 计算）
        captureAcademicBaseline();

        calculateTotalScore();
    }

    public void calculateTotalScore() {
        this.lastTotalScore = this.totalScore;
        this.totalScore = 0;
        for (Subject s : Subject.values()) {
            this.totalScore += subjects.get(s).getCurrentScore();
        }
    }
    
    public double getLastTotalScore() { return lastTotalScore; }
    public void setLastTotalScore(double lastTotalScore) { this.lastTotalScore = lastTotalScore; }

    /**
     * 捕获本周开始时的官方总分（用于计算本周成绩变化）
     * 在每周逻辑开始前调用，确保 lastTotalScore 反映本周开始时的状态
     */
    public void captureWeekStartScore() {
        this.lastTotalScore = this.totalScore;
    }

    // 基础状态访问器（连续版本）
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public boolean isPlayer() { return isPlayer; }
    public NpcProfile getNpcProfile() { return npcProfile; }
    public Map<Subject, SubjectState> getSubjects() { return subjects; }
    public SubjectState getSubjectState(Subject s) { return subjects.get(s); }
    
    public double getFatigue() { return fatigue; }
    public void setFatigue(double fatigue) { this.fatigue = clamp(fatigue, 0.0, 100.0); }
    public void addFatigue(double v) { setFatigue(fatigue + v); }
    
    public double getEmotion() { return emotion; }
    public void setEmotion(double emotion) { this.emotion = clamp(emotion, 0.0, 100.0); }
    public void addEmotion(double v) { setEmotion(emotion + v); }
    
    public double getConfidence() { return confidence; }
    public void setConfidence(double confidence) { this.confidence = clamp(confidence, 0.0, 100.0); }
    public void addConfidence(double v) { setConfidence(confidence + v); }
    
    public double getSelfConsistency() { return selfConsistency; }
    public void setSelfConsistency(double selfConsistency) { this.selfConsistency = clamp(selfConsistency, 0.0, 100.0); }
    public void addSelfConsistency(double v) { setSelfConsistency(selfConsistency + v); }
    
    public double getTotalScore() { return totalScore; }
    public void setTotalScore(double totalScore) { this.totalScore = totalScore; }
    public int getClassRank() { return classRank; }
    public void setClassRank(int classRank) { this.classRank = classRank; }
    public int getLastClassRank() { return lastClassRank; }
    public void setLastClassRank(int lastClassRank) { this.lastClassRank = lastClassRank; }
    public int getSchoolRank() { return schoolRank; }
    public void setSchoolRank(int schoolRank) { this.schoolRank = clamp(schoolRank, 1, 600); }
    public int getLastSchoolRank() { return lastSchoolRank; }
    public void setLastSchoolRank(int lastSchoolRank) { this.lastSchoolRank = lastSchoolRank; }
    public List<String> getLogs() { return logs; }
    public void addLog(String log) { this.logs.add(log); }
    public WeeklyPlan getCurrentPlan() { return currentPlan; }
    public void setCurrentPlan(WeeklyPlan currentPlan) { 
        this.lastWeekPlan = this.currentPlan;
        this.currentPlan = currentPlan; 
    }
    public WeeklyPlan getLastWeekPlan() { return lastWeekPlan; }

    // 轨迹变量
    public double getFatigueMemory() { return fatigueMemory; }
    public void setFatigueMemory(double value) { this.fatigueMemory = clamp(value, 0.0, 100.0); }
    public void addFatigueMemory(double v) { setFatigueMemory(fatigueMemory + v); }

    public double getStrategyInertia() { return strategyInertia; }
    public void setStrategyInertia(double value) { this.strategyInertia = clamp(value, 0.0, 1.0); }
    public void addStrategyInertia(double v) { setStrategyInertia(strategyInertia + v); }

    public double getStabilityMemory() { return stabilityMemory; }
    public void setStabilityMemory(double value) { this.stabilityMemory = clamp(value, 0.0, 1.0); }
    public void addStabilityMemory(double v) { setStabilityMemory(stabilityMemory + v); }
    
    // 历史策略记忆
    public double getSprintHistoryWeight() { return sprintHistoryWeight; }
    public void setSprintHistoryWeight(double value) { this.sprintHistoryWeight = clamp(value, 0.0, 1.0); }
    public void addSprintHistoryWeight(double v) { setSprintHistoryWeight(sprintHistoryWeight + v); }
    
    public double getStableHistoryWeight() { return stableHistoryWeight; }
    public void setStableHistoryWeight(double value) { this.stableHistoryWeight = clamp(value, 0.0, 1.0); }
    public void addStableHistoryWeight(double v) { setStableHistoryWeight(stableHistoryWeight + v); }
    
    public double getMixedHistoryWeight() { return mixedHistoryWeight; }
    public void setMixedHistoryWeight(double value) { this.mixedHistoryWeight = clamp(value, 0.0, 1.0); }
    public void addMixedHistoryWeight(double v) { setMixedHistoryWeight(mixedHistoryWeight + v); }
    
    // 连续状态流系统
    public double getFatigueMomentum() { return fatigueMomentum; }
    public void setFatigueMomentum(double value) { this.fatigueMomentum = clamp(value, -10.0, 10.0); }
    public void addFatigueMomentum(double v) { setFatigueMomentum(fatigueMomentum + v); }
    
    public double getEmotionMomentum() { return emotionMomentum; }
    public void setEmotionMomentum(double value) { this.emotionMomentum = clamp(value, -10.0, 10.0); }
    public void addEmotionMomentum(double v) { setEmotionMomentum(emotionMomentum + v); }
    
    public double getPotentialEnergy() { return potentialEnergy; }
    public void setPotentialEnergy(double value) { this.potentialEnergy = clamp(value, -50.0, 50.0); }
    public void addPotentialEnergy(double v) { setPotentialEnergy(potentialEnergy + v); }
    
    // 时间连续权重
    public double[] getRecentStrategyWeights() { return recentStrategyWeights; }
    public void shiftRecentWeights(double newWeight) {
        // 左移，最旧的扔掉，最新的放最后
        for (int i = 1; i < RECENT_WEEKS; i++) {
            recentStrategyWeights[i - 1] = recentStrategyWeights[i];
        }
        recentStrategyWeights[RECENT_WEEKS - 1] = newWeight;
    }
    
    // 计算时间连续权重和
    public double getTimeDecayedWeight() {
        double lambda = 0.15; // 衰减率
        double total = 0.0;
        for (int i = 0; i < RECENT_WEEKS; i++) {
            double weight = recentStrategyWeights[i];
            double decay = Math.exp(-lambda * (RECENT_WEEKS - 1 - i));
            total += weight * decay;
        }
        return total;
    }
    
    // 人格固化系统访问器
    public Identity getIdentity() { return identity; }
    public void setIdentity(Identity identity) { this.identity = identity; }
    
    public double getAggressiveTendency() { return aggressiveTendency; }
    public void setAggressiveTendency(double value) { this.aggressiveTendency = clamp(value, 0.0, 1.0); }
    
    public double getStableTendency() { return stableTendency; }
    public void setStableTendency(double value) { this.stableTendency = clamp(value, 0.0, 1.0); }
    
    public double getRecoveryTendency() { return recoveryTendency; }
    public void setRecoveryTendency(double value) { this.recoveryTendency = clamp(value, 0.0, 1.0); }
    
    public double getExplorationTendency() { return explorationTendency; }
    public void setExplorationTendency(double value) { this.explorationTendency = clamp(value, 0.0, 1.0); }
    
    public int getConsecutiveIdentityWeeks() { return consecutiveIdentityWeeks; }
    public void setConsecutiveIdentityWeeks(int value) { this.consecutiveIdentityWeeks = Math.max(0, value); }
    
    // NPC反应访问器
    public String getNpcReactionLog() { return npcReactionLog; }
    public void setNpcReactionLog(String log) { this.npcReactionLog = log; }
    
    // 人格生命周期系统 v2 访问器
    public double getIdentityStrength() { return identityStrength; }
    public void setIdentityStrength(double value) { this.identityStrength = clamp(value, 0.0, 100.0); }
    public void addIdentityStrength(double v) { setIdentityStrength(identityStrength + v); }
    
    public boolean isIdentityCrisis() { return identityCrisis; }
    public void setIdentityCrisis(boolean value) { this.identityCrisis = value; }
    
    public int getCrisisWeeks() { return crisisWeeks; }
    public void setCrisisWeeks(int value) { this.crisisWeeks = Math.max(0, value); }
    public void addCrisisWeeks(int v) { setCrisisWeeks(crisisWeeks + v); }
    
    public Identity getPreviousIdentity() { return previousIdentity; }
    public void setPreviousIdentity(Identity identity) { this.previousIdentity = identity; }
    
    public int getIdentityTransitionWeeks() { return identityTransitionWeeks; }
    public void setIdentityTransitionWeeks(int value) { this.identityTransitionWeeks = Math.max(0, value); }
    public void addIdentityTransitionWeeks(int v) { setIdentityTransitionWeeks(identityTransitionWeeks + v); }
    
    // 世界响应层（World Response Layer）访问器
    public double getClassroomReputation() { return classroomReputation; }
    public void setClassroomReputation(double value) { this.classroomReputation = clamp(value, -100.0, 100.0); }
    public void addClassroomReputation(double v) { setClassroomReputation(classroomReputation + v); }
    
    public double getTeacherAttention() { return teacherAttention; }
    public void setTeacherAttention(double value) { this.teacherAttention = clamp(value, 0.0, 100.0); }
    public void addTeacherAttention(double v) { setTeacherAttention(teacherAttention + v); }
    
    public double getFamilyPressure() { return familyPressure; }
    public void setFamilyPressure(double value) { this.familyPressure = clamp(value, 0.0, 100.0); }
    public void addFamilyPressure(double v) { setFamilyPressure(familyPressure + v); }

    // 叙事记忆层（Narrative Memory Layer）访问器
    public List<MemoryFragment> getMemoryFragments() { return memoryFragments; }
    public void addMemoryFragment(MemoryFragment fragment) { 
        memoryFragments.add(fragment); 
    }
    
    // 关系线系统访问器
    public double getRelationshipTeacher() { return relationshipTeacher; }
    public void setRelationshipTeacher(double value) { this.relationshipTeacher = clamp(value, -100.0, 100.0); }
    public void addRelationshipTeacher(double v) { setRelationshipTeacher(relationshipTeacher + v); }
    
    public double getRelationshipRival() { return relationshipRival; }
    public void setRelationshipRival(double value) { this.relationshipRival = clamp(value, -100.0, 100.0); }
    public void addRelationshipRival(double v) { setRelationshipRival(relationshipRival + v); }
    
    public double getRelationshipFamily() { return relationshipFamily; }
    public void setRelationshipFamily(double value) { this.relationshipFamily = clamp(value, -100.0, 100.0); }
    public void addRelationshipFamily(double v) { setRelationshipFamily(relationshipFamily + v); }
    
    public double getRelationshipWithPlayer() { return relationshipWithPlayer; }
    public void setRelationshipWithPlayer(double value) { this.relationshipWithPlayer = clamp(value, -100.0, 100.0); }
    public void addRelationshipWithPlayer(double v) { setRelationshipWithPlayer(relationshipWithPlayer + v); }
    
    // 预测系统访问器
    public double getPerformanceBaseline() { return performanceBaseline; }
    public void setPerformanceBaseline(double value) { this.performanceBaseline = clamp(value, 0.0, 600.0); }
    public void addPerformanceBaseline(double v) { setPerformanceBaseline(performanceBaseline + v); }
    
    public double getLastExamScore() { return lastExamScore; }
    public void setLastExamScore(double value) { this.lastExamScore = clamp(value, 0.0, 600.0); }
    
    // 信念状态字段
    private BeliefEngine.BeliefState beliefState;
    
    public BeliefEngine.BeliefState getBeliefState() { return beliefState; }
    public void setBeliefState(BeliefEngine.BeliefState beliefState) { this.beliefState = beliefState; }
    
    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
    
    private double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
    
    // 信息可见性系统访问器
    public int getInfoUnlockPhase() { return infoUnlockPhase; }
    public void setInfoUnlockPhase(int phase) { this.infoUnlockPhase = clamp(phase, 0, 4); }
    public void advanceInfoUnlockPhase() { setInfoUnlockPhase(infoUnlockPhase + 1); }
    
    public boolean isNameRevealed() { return nameRevealed; }
    public void setNameRevealed(boolean revealed) { this.nameRevealed = revealed; }
    
    public boolean isPersonalityRevealed() { return personalityRevealed; }
    public void setPersonalityRevealed(boolean revealed) { this.personalityRevealed = revealed; }
    
    public boolean isPredictionRevealed() { return predictionRevealed; }
    public void setPredictionRevealed(boolean revealed) { this.predictionRevealed = revealed; }
    
    public double getObservationLevel() { return observationLevel; }
    public void setObservationLevel(double level) { this.observationLevel = clamp(level, 0.0, 100.0); }
    public void addObservationLevel(double v) { setObservationLevel(observationLevel + v); }
    
    // 获取UI显示用的姓名（永远返回真实名字，不隐藏）
    public String getDisplayName() {
        return name;
    }
    
    // 获取UI显示用的性格描述（考虑解锁状态）
    public String getPersonalityDescription() {
        if (isPlayer) return "";
        if (personalityRevealed || infoUnlockPhase >= 2) {
            return getProfileDescription();
        }
        return "尚未了解";
    }
    
    private String getProfileDescription() {
        if (npcProfile == null) return "普通同学";
        switch (npcProfile) {
            case EXTREME_PERFORMER:
                return "似乎很好强";
            case STEADY_MANAGER:
                return "看起来很稳定";
            case INFO_HUNTER:
                return "好像消息很灵通";
            case PHYSICS_TALENT:
                return "似乎擅长物理";
            case HISTORY_LATE_BLOOMER:
                return "最近进步很快";
            case HIGH_PRESSURE_SPRINTER:
                return "看起来压力很大";
            case HIDDEN_WORKER:
                return "暗中很努力";
            case SLACKER_SWING:
                return "有些起伏不定";
            case FAMILY_PRESSURE:
                return "似乎有家庭压力";
            case LATE_RISER:
                return "后程发力型";
            default:
                return "普通同学";
        }
    }
    
    // 问题1：考试确认排名的getter/setter
    public int getLastConfirmedExamWeek() { return lastConfirmedExamWeek; }
    public void setLastConfirmedExamWeek(int week) { this.lastConfirmedExamWeek = week; }
    
    public int getConfirmedClassRank() { return confirmedClassRank; }
    public void setConfirmedClassRank(int rank) { this.confirmedClassRank = rank; }
    
    public int getConfirmedSchoolRank() { return confirmedSchoolRank; }
    public void setConfirmedSchoolRank(int rank) { this.confirmedSchoolRank = rank; }
    
    public ExamResult getLatestExamResult() { return latestExamResult; }
    public void setLatestExamResult(ExamResult result) { this.latestExamResult = result; }

    public ExamProfile getExamProfile() { return examProfile; }
    public void setExamProfile(ExamProfile profile) { this.examProfile = profile; }

    public StudentTier getTier() { return tier; }
    public void setTier(StudentTier tier) { this.tier = tier; }

    // 学业基线快照方法
    public void captureAcademicBaseline() {
        if (academicBaselines == null) {
            academicBaselines = new EnumMap<>(Subject.class);
        }
        for (Subject subject : Subject.values()) {
            // 只捕获缺失科目,不覆盖已有 baseline
            if (!academicBaselines.containsKey(subject)) {
                SubjectState state = subjects.get(subject);
                if (state != null) {
                    academicBaselines.put(subject, new AcademicBaseline(
                        state.getMastery(),
                        state.getProficiency(),
                        state.getConfidence(),
                        state.getForgetting(),
                        state.getTrend()
                    ));
                }
            }
        }
    }

    public boolean hasAcademicBaseline(Subject subject) {
        return academicBaselines != null && academicBaselines.containsKey(subject);
    }

    /** 快照恢复路径：直接用已保存的 baseline 覆盖，避免从当前 SubjectState 重新捕获 */
    public void restoreAcademicBaselines(Map<Subject, AcademicBaseline> baselines) {
        if (academicBaselines == null) {
            academicBaselines = new EnumMap<>(Subject.class);
        } else {
            academicBaselines.clear();
        }
        if (baselines != null) {
            academicBaselines.putAll(baselines);
        }
    }

    public AcademicBaseline getAcademicBaseline(Subject subject) {
        return academicBaselines != null ? academicBaselines.get(subject) : null;
    }

    public boolean hasConfirmedRank(int currentWeek) {
        return lastConfirmedExamWeek > 0 && lastConfirmedExamWeek <= currentWeek;
    }
    
    public void confirmRank(int week) {
        this.lastConfirmedExamWeek = week;
        this.confirmedClassRank = this.classRank;
        this.confirmedSchoolRank = this.schoolRank;
    }

    // NPC 每周学业推进数据访问器
    public double getWeeklyDelta() { return weeklyDelta; }
    public void setWeeklyDelta(double delta) { this.weeklyDelta = delta; }
    
    public CompetitionTrend getTrend() { return trend; }
    public void setTrend(CompetitionTrend trend) { this.trend = trend; }
    
    public CompetitionType getType() { return type; }
    public void setType(CompetitionType type) { this.type = type; }
    
    public int getCurrentRank() { return currentRank; }
    public void setCurrentRank(int rank) { this.currentRank = Math.max(1, rank); }

    // ==================== Phase K: EffectSystem ====================

    public deviation.gameplay.effect.EffectContainer getEffectContainer() { return effectContainer; }

    /** 设置效果容器（replace-only，用于 tick 或结算后替换） */
    public void setEffectContainer(deviation.gameplay.effect.EffectContainer container) {
        this.effectContainer = container;
    }

    /** 添加效果（返回新容器） */
    @Override
    public void addEffect(deviation.gameplay.effect.EffectModifier modifier) {
        this.effectContainer = this.effectContainer.addEffect(modifier);
    }

    /** 移除指定来源的效果 */
    @Override
    public void removeEffectsFrom(String sourceId) {
        this.effectContainer = this.effectContainer.removeEffectsFrom(sourceId);
    }

    /** 所有效果衰减一周（返回新容器） */
    @Override
    public void tickEffects() {
        this.effectContainer = this.effectContainer.tickDown();
    }

    @Override
    public String getEntityName() {
        return name;
    }
}
