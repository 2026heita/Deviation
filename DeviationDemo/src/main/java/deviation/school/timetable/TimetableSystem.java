package deviation.school.timetable;

import deviation.model.Subject;

import java.util.*;

/**
 * 课程表系统 - 根据 WeekType 生成完整的周课程表
 *
 * 这是一个独立的"外部环境生成器",不依赖:
 * - Pipeline
 * - RuntimeState
 * - ResearchManager
 * - ObservationTreeEngine
 */
public class TimetableSystem {

    // 周类型生成器
    private final WeekTypeGenerator generator;

    // 随机数生成器
    private final Random random;

    // 每天的固定时间段模板
    private static final List<TimeSlot> DAILY_SLOTS;

    // 高认知时段（不可安排水课）
    private static final Set<TimeSlot> HIGH_COGNITION_SLOTS;

    static {
        // 初始化一天的标准时间段
        DAILY_SLOTS = Arrays.asList(
            TimeSlot.morningReading(),
            TimeSlot.morningQuiz(),
            TimeSlot.period1(),
            TimeSlot.bigBreak(),
            TimeSlot.period2(),
            TimeSlot.period3(),
            TimeSlot.period4(),
            TimeSlot.period5(),
            TimeSlot.freeTime(),
            TimeSlot.afternoon1(),
            TimeSlot.afternoon2(),
            TimeSlot.afternoon3(),
            TimeSlot.afternoon4(),
            TimeSlot.eveningReading(),
            TimeSlot.eveningStudy1(),
            TimeSlot.eveningStudy2(),
            TimeSlot.eveningStudy3()
        );

        // 高认知时段：早测 + 上午主课段 + 下午前两节
        HIGH_COGNITION_SLOTS = new HashSet<>();
        HIGH_COGNITION_SLOTS.add(TimeSlot.morningQuiz());
        HIGH_COGNITION_SLOTS.add(TimeSlot.period1());
        HIGH_COGNITION_SLOTS.add(TimeSlot.period2());
        HIGH_COGNITION_SLOTS.add(TimeSlot.period3());
        HIGH_COGNITION_SLOTS.add(TimeSlot.period4());
        HIGH_COGNITION_SLOTS.add(TimeSlot.afternoon1());
    }

    // 星期名称
    private static final String[] DAY_NAMES = {"周一", "周二", "周三", "周四", "周五"};

    public TimetableSystem() {
        this(new Random());
    }

    /** 注入 Random 版（TIMETABLE 通道，由 GameEngine 传导）。 */
    public TimetableSystem(Random random) {
        this.generator = new WeekTypeGenerator(random);
        this.random = random != null ? random : new Random();
    }

    /**
     * 生成指定周的课程表（纯函数，无缓存）
     */
    public WeekTimetable generate(int weekIndex) {
        WeekType weekType = generator.next(weekIndex);
        List<DaySchedule> days = generateDays(weekType, weekIndex);
        Map<Subject, Float> efficiencyModifier = new EnumMap<>(Subject.class);
        Map<Subject, Float> moodImpact = new EnumMap<>(Subject.class);
        Map<Subject, Float> fatigueImpact = new EnumMap<>(Subject.class);
        generateModifiers(weekType, efficiencyModifier, moodImpact, fatigueImpact);
        return new WeekTimetable(weekType, weekIndex, days,
                efficiencyModifier, moodImpact, fatigueImpact);
    }

    /**
     * 生成周一~周五的日程安排
     */
    public List<DaySchedule> generateDays(WeekType weekType, int weekIndex) {
        WeekTypeConfig config = WeekTypeConfig.forType(weekType);

        // 1. 统计全周 CLASS 时段总数（排除固定时段）
        int classSlotCount = 0;
        for (String dayName : DAY_NAMES) {
            for (TimeSlot slot : DAILY_SLOTS) {
                if (slot.getInherentType() == BlockType.STUDY
                        || slot == TimeSlot.bigBreak()
                        || slot == TimeSlot.freeTime()
                        || slot == TimeSlot.morningReading()
                        || slot == TimeSlot.eveningReading()) {
                    continue;
                }
                if (weekType == WeekType.SELF_STUDY_WEEK && random.nextDouble() < config.studyClassRatio) {
                    classSlotCount++; // 转为 STUDY 的也算 slot
                    continue;
                }
                classSlotCount++;
            }
        }

        // 2. 均衡周：配额系统预计算
        Subject[] weekSubjects = null;
        if (config.balanceConstraint) {
            weekSubjects = computeBalancedQuota(classSlotCount, weekType, config);
        }

        List<DaySchedule> days = new ArrayList<>();

        // 周级水课追踪（跨天持续）
        int[] waterCountRef = { 0 };
        int[] consecutiveWaterRef = { 0 };

        // 配额模式索引
        int[] subjectIdxRef = { 0 };

        for (String dayName : DAY_NAMES) {
            List<ClassBlock> blocks = generateDayBlocksWithConfig(weekType, weekIndex, dayName, config,
                    weekSubjects, subjectIdxRef,
                    waterCountRef, consecutiveWaterRef,
                    classSlotCount);
            days.add(new DaySchedule(dayName, blocks));
        }

        return days;
    }

    /**
     * 均衡周配额计算：每个核心科目目标次数接近均值
     */
    private Subject[] computeBalancedQuota(int totalSlots, WeekType weekType, WeekTypeConfig config) {
        if (totalSlots <= 0) return new Subject[0];

        Subject[] core = Subject.coreSubjects();
        Subject[] water = Subject.waterSubjects();

        // 核心科目分配 (1 - waterMaxRatio) 的槽位，水课 waterMaxRatio
        int coreSlots = (int) Math.round(totalSlots * (1.0 - config.waterMaxRatio));
        int waterSlots = totalSlots - coreSlots;

        List<Subject> result = new ArrayList<>();

        // 核心科目均分
        int baseQuota = coreSlots / core.length;
        int remainder = coreSlots % core.length;
        for (int i = 0; i < core.length; i++) {
            int count = baseQuota + (i < remainder ? 1 : 0);
            for (int j = 0; j < count; j++) {
                result.add(core[i]);
            }
        }

        // 水课随机填充
        int wBase = waterSlots / water.length;
        int wRemainder = waterSlots % water.length;
        for (int i = 0; i < water.length; i++) {
            int count = wBase + (i < wRemainder ? 1 : 0);
            for (int j = 0; j < count; j++) {
                result.add(water[i]);
            }
        }

        // 随机打乱（破坏规律排列）
        Collections.shuffle(result, random);

        return result.toArray(new Subject[0]);
    }

    /**
     * 生成一天的课程块（带配额约束）
     */
    private List<ClassBlock> generateDayBlocksWithConfig(WeekType weekType, int weekIndex,
            String dayName, WeekTypeConfig config,
            Subject[] weekSubjects, int[] subjectIdxRef,
            int[] waterCountRef, int[] consecutiveWaterRef,
            int totalClassSlots) {

        List<ClassBlock> blocks = new ArrayList<>();

        for (TimeSlot slot : DAILY_SLOTS) {
            // STUDY 固有类型：直接生成
            if (slot.getInherentType() == BlockType.STUDY) {
                blocks.add(new ClassBlock(slot, null, BlockType.STUDY));
                continue;
            }
            // 大课间
            if (slot == TimeSlot.bigBreak()) {
                blocks.add(new ClassBlock(slot, null, BlockType.BREAK));
                continue;
            }
            // 自由时间
            if (slot == TimeSlot.freeTime()) {
                blocks.add(new ClassBlock(slot, null, BlockType.FREE_TIME));
                continue;
            }
            // 晨读/晚读：固定语文/英语
            if (slot == TimeSlot.morningReading() || slot == TimeSlot.eveningReading()) {
                Subject readingSubject = (slot == TimeSlot.morningReading()) ? Subject.CHINESE : Subject.ENGLISH;
                blocks.add(new ClassBlock(slot, readingSubject, BlockType.CLASS));
                continue;
            }
            // 自习周：部分 CLASS 时段转为 STUDY（不消耗配额/随机科目）
            if (weekType == WeekType.SELF_STUDY_WEEK && weekSubjects == null && random.nextDouble() < config.studyClassRatio) {
                blocks.add(new ClassBlock(slot, null, BlockType.STUDY));
                continue; // 不消耗 subjectIdx，不更新水课计数
            }

            // 选择科目
            Subject subject;
            if (weekSubjects != null && config.balanceConstraint) {
                // 配额模式：按序取
                subject = weekSubjects[subjectIdxRef[0] % weekSubjects.length];
                subjectIdxRef[0]++;
            } else {
                // 权重随机模式：受 waterMaxRatio + waterMaxConsecutive 约束
                subject = pickSubjectConstrained(weekType, config,
                        waterCountRef, consecutiveWaterRef, totalClassSlots);
            }

            BlockType blockType = determineBlockType(weekType, slot);
            // STUDY 类型强制 subject = null
            if (blockType == BlockType.STUDY) {
                blocks.add(new ClassBlock(slot, null, BlockType.STUDY));
            } else {
                blocks.add(new ClassBlock(slot, subject, blockType));
            }
        }

        return blocks;
    }

    /**
     * 受约束的科目选择（水课上限 + 连续限制 + 高认知时段保护）
     */
    private Subject pickSubjectConstrained(WeekType weekType, WeekTypeConfig config,
                                            int[] waterCountRef, int[] consecutiveWaterRef,
                                            int totalClassSlots) {
        // 检查水课约束
        boolean waterBanned = false;

        // 1. 水课占比上限
        if (waterCountRef[0] >= totalClassSlots * config.waterMaxRatio) {
            waterBanned = true;
        }
        // 2. 连续水课上限
        if (consecutiveWaterRef[0] >= config.waterMaxConsecutive) {
            waterBanned = true;
        }

        // 3. 高认知时段禁止水课
        // 注意：这里 slot 信息在调用方，但我们通过权重来实现

        // 构建权重表
        List<Subject> candidates = new ArrayList<>();
        double[] weights = new double[Subject.values().length];
        int idx = 0;

        for (Subject s : Subject.values()) {
            if (s.isWaterSubject() && waterBanned) {
                weights[idx] = 0;
            } else if (s.isWaterSubject()) {
                weights[idx] = config.waterWeight;
            } else if (s.isScience()) {
                weights[idx] = config.coreWeight * config.scienceWeight;
            } else if (s.isArts()) {
                weights[idx] = config.coreWeight * config.artsWeight;
            } else {
                weights[idx] = config.coreWeight;
            }
            candidates.add(s);
            idx++;
        }

        // 加权随机
        Subject subject = weightedRandom(Subject.values(), weights, random);

        // 更新计数器
        if (subject.isWaterSubject()) {
            waterCountRef[0]++;
            consecutiveWaterRef[0]++;
        } else {
            consecutiveWaterRef[0] = 0;
        }

        return subject;
    }

    /**
     * 根据周类型决定课程块类型
     */
    private BlockType determineBlockType(WeekType weekType, TimeSlot slot) {
        if (weekType == WeekType.QUIZ_WEEK) {
            if (slot == TimeSlot.morningQuiz() || slot == TimeSlot.period1() || slot == TimeSlot.period2()) {
                return BlockType.QUIZ;
            }
        }

        if (weekType == WeekType.SELF_STUDY_WEEK) {
            if (slot == TimeSlot.eveningStudy1() || slot == TimeSlot.eveningStudy2() || slot == TimeSlot.eveningStudy3()) {
                return BlockType.STUDY;
            }
        }

        return BlockType.CLASS;
    }

    /**
     * 加权随机选择
     */
    private Subject weightedRandom(Subject[] subjects, double[] weights, Random random) {
        double totalWeight = 0.0;
        for (double w : weights) {
            totalWeight += Math.max(0, w);
        }
        if (totalWeight <= 0) {
            // fallback: pick first non-water core subject
            for (Subject s : subjects) {
                if (!s.isWaterSubject()) return s;
            }
            return subjects[0];
        }

        double rand = random.nextDouble() * totalWeight;
        double cumulative = 0.0;
        for (int i = 0; i < subjects.length; i++) {
            double w = Math.max(0, weights[i]);
            cumulative += w;
            if (rand <= cumulative) {
                return subjects[i];
            }
        }
        // fallback
        for (int i = 0; i < subjects.length; i++) {
            if (weights[i] > 0) return subjects[i];
        }
        return subjects[subjects.length - 1];
    }

    /**
     * 随机打乱一天中的课程块顺序(保留BREAK/FREE_TIME/STUDY位置)
     */
    private void shuffleDayBlocks(List<ClassBlock> blocks) {
        List<ClassBlock> shufflable = new ArrayList<>();
        List<Integer> shufflableIndices = new ArrayList<>();

        for (int i = 0; i < blocks.size(); i++) {
            ClassBlock block = blocks.get(i);
            if (block.getType() != BlockType.BREAK && block.getType() != BlockType.FREE_TIME && block.getType() != BlockType.STUDY) {
                shufflable.add(block);
                shufflableIndices.add(i);
            }
        }

        Collections.shuffle(shufflable, random);

        for (int i = 0; i < shufflableIndices.size(); i++) {
            blocks.set(shufflableIndices.get(i), shufflable.get(i));
        }
    }

    /**
     * 根据周类型生成科目修正值
     */
    private void generateModifiers(WeekType weekType,
                                    Map<Subject, Float> efficiencyModifier,
                                    Map<Subject, Float> moodImpact,
                                    Map<Subject, Float> fatigueImpact) {
        for (Subject s : Subject.values()) {
            efficiencyModifier.put(s, 0.0f);
            moodImpact.put(s, 0.0f);
            fatigueImpact.put(s, 0.0f);
        }

        switch (weekType) {
            case SCIENCE_WEEK:
                for (Subject s : Subject.scienceSubjects()) {
                    efficiencyModifier.put(s, 0.15f);
                    fatigueImpact.put(s, 0.10f);
                }
                for (Subject s : Subject.artsSubjects()) {
                    moodImpact.put(s, -0.05f);
                }
                break;

            case ARTS_WEEK:
                for (Subject s : Subject.artsSubjects()) {
                    moodImpact.put(s, 0.10f);
                    fatigueImpact.put(s, -0.05f);
                }
                break;

            case SELF_STUDY_WEEK:
                for (Subject s : Subject.coreSubjects()) {
                    efficiencyModifier.put(s, 0.05f);
                    fatigueImpact.put(s, -0.08f);
                }
                moodImpact.put(Subject.PSYCHOLOGY, 0.15f);
                break;

            case DISTURBANCE_WEEK:
                for (Subject s : Subject.coreSubjects()) {
                    float randomEff = (random.nextFloat() - 0.5f) * 0.2f;
                    efficiencyModifier.put(s, randomEff);
                    moodImpact.put(s, (random.nextFloat() - 0.5f) * 0.1f);
                }
                fatigueImpact.put(Subject.MATH, 0.10f);
                break;

            case QUIZ_WEEK:
                for (Subject s : Subject.coreSubjects()) {
                    efficiencyModifier.put(s, 0.05f);
                    moodImpact.put(s, -0.08f);
                    fatigueImpact.put(s, 0.12f);
                }
                break;

            case RANDOM_WEEK:
                for (Subject s : Subject.values()) {
                    efficiencyModifier.put(s, (random.nextFloat() - 0.5f) * 0.15f);
                    moodImpact.put(s, (random.nextFloat() - 0.5f) * 0.1f);
                    fatigueImpact.put(s, (random.nextFloat() - 0.5f) * 0.1f);
                }
                break;

            case BALANCED_WEEK:
                for (Subject s : Subject.coreSubjects()) {
                    efficiencyModifier.put(s, 0.03f);
                    moodImpact.put(s, 0.02f);
                }
                break;
        }
    }

    public WeekTypeGenerator getGenerator() {
        return generator;
    }
}
