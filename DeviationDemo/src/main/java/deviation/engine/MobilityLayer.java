package deviation.engine;

import deviation.config.MobilityConfig;
import deviation.model.*;
import deviation.model.snapshot.GameSnapshot;
import deviation.util.ExamScoreRules;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;

/**
 * MobilityLayer：极低概率临时层级跃迁状态层（社会流动性模拟）
 *
 * 语义：
 *   "学生连续多场考试显著偏离自身预期后，以极低概率临时进入相邻社会/竞争层级；
 *    触发它的当前考试成绩不被追溯修改，新的 effectiveTier 从之后的考试链开始生效，
 *    并在若干考试后自动回归原始 Tier。"
 *
 * 数据流（证据 → 状态，不改当前分数）：
 *   考试 topology 结果 → 方向性偏离证据 → streak → probability → 临时层级
 *   → active duration → 自动回归 → cooldown
 *
 * 关键不变量：
 *   - Mobility 不修改任何 ExamResult 分数（只是状态层，不是分数层）
 *   - 永不调用 student.setTier()，只通过 MobilityRecord + EffectiveTierResolver 表达临时状态
 *   - 本场考试按 active effectiveTier 完成，MobilityLayer 只在本场结束时更新结构状态
 *   - active 期间禁止再次 roll / 连续跃迁；必须回归后进入 cooldown 才能再次满足 streak
 *
 * 接入位置：ExamEngine 中 FinalNormalization 之后调用 updateMobilityState(...)，
 *   证据使用分布锁定前的 topologyResults（避免 DistributionLock 掩盖真实偏离）。
 */
public final class MobilityLayer {

    /** 默认生产随机源 */


    /** 学生跃迁记录（对象身份语义；旧 GameState 释放后不强引用） */
    private static final Map<Student, MobilityRecord> studentRecords =
        Collections.synchronizedMap(new WeakHashMap<>());

    private MobilityLayer() {}

    /**
     * 更新全校学生的 Mobility 结构状态（使用默认随机源，生产入口）
     *
     * @param evidenceResults 证据结果（推荐使用 topologyResults，即 DistributionLock 之前的 pre-lock 结果）
     * @param examType        当前考试类型（决定概率倍率，NONE/BASELINE 不触发）
     * @param students        参与本场考试的学生列表
     */
    public static void updateMobilityState(Map<Student, ExamResult> evidenceResults,
                                           ExamType examType,
                                           List<Student> students) {
        updateMobilityState(evidenceResults, examType, students, new Random());
    }

    /**
     * 更新全校学生的 Mobility 结构状态（注入 Random，供可复现测试 / 统一 RNG 复用）
     */
    public static void updateMobilityState(Map<Student, ExamResult> evidenceResults,
                                           ExamType examType,
                                           List<Student> students,
                                           Random random) {
        if (evidenceResults == null || evidenceResults.isEmpty() || students == null) return;

        for (Student student : students) {
            ExamResult evidence = evidenceResults.get(student);
            if (evidence == null) continue;

            MobilityRecord record = studentRecords.computeIfAbsent(
                student, k -> new MobilityRecord(student.getTier()));

            // 1) 追加本场方向性偏离证据，并得到该学生自己的考试序号
            Direction dir = computeDirection(evidence);
            double deviationRatio = computeDeviationRatio(evidence);
            record.appendExam(dir, deviationRatio);
            int examSeq = record.history().size();

            // 2) active 期间：不允许再次 roll，仅检查是否需要自动回归
            if (record.hasActive()) {
                if (record.examsSinceTransition(examSeq) >= MobilityConfig.ACTIVE_MOBILITY_EXAMS) {
                    StudentTier fromTier = record.activeTier();
                    record.regress(examSeq);
                    logRegress(student, fromTier, record.originalTier());
                }
                // active 未满：保持 active，禁止 chain mobility
                continue;
            }

            // 3) 非 active：先检查冷却（进入跃迁或回归后都适用）
            if (record.isInCooldown(examSeq)) {
                continue;
            }

            // 4) 计算概率并判定跃迁（方向由偏离方向决定，随机不再决定方向）
            double probability = computeMobilityProbability(record, examType);
            if (probability <= 0) {
                continue;
            }
            if (random.nextDouble() >= probability) {
                continue;
            }

            Direction direction = record.lastDirection();
            StudentTier target = determineMobilityTarget(direction, record.effectiveTier());
            if (target == null) {
                continue; // 已在边界，无可跃迁目标
            }

            record.enterMobility(target, examSeq);
            logMobility(student, direction, probability);
        }
    }

    /**
     * 是否存在 active Mobility；有则返回其临时层级，否则返回 null。
     * 仅供 EffectiveTierResolver 使用。
     */
    static StudentTier readActiveTier(Student student) {
        MobilityRecord record = studentRecords.get(student);
        return record != null ? record.activeTier() : null;
    }

    /** 获取某个学生的当前有效层级（含跃迁状态），向后兼容旧调用方 */
    public static StudentTier getEffectiveTier(Student student) {
        return EffectiveTierResolver.resolve(student);
    }

    /** 重置所有状态（供测试使用） */
    public static void reset() {
        studentRecords.clear();
    }

    // ==================== Snapshot 导出/导入 ====================

    /**
     * 导出 Mobility 运行时状态（按 population index 作稳定 key，不暴露 WeakHashMap / 对象引用）。
     * 仅供 SnapshotService 使用。
     */
    public static List<GameSnapshot.MobilityRecordSnapshot> exportState(List<Student> studentsInOrder) {
        List<GameSnapshot.MobilityRecordSnapshot> out = new java.util.ArrayList<>();
        for (int i = 0; i < studentsInOrder.size(); i++) {
            Student s = studentsInOrder.get(i);
            MobilityRecord r = studentRecords.get(s);
            if (r == null) continue;
            List<GameSnapshot.ExamDirectionSnapshot> historySnap = new java.util.ArrayList<>();
            for (ExamSnapshot h : r.history) {
                historySnap.add(new GameSnapshot.ExamDirectionSnapshot(h.direction.name(), h.deviationRatio));
            }
            out.add(new GameSnapshot.MobilityRecordSnapshot(
                i,
                r.originalTier.name(),
                r.currentMobilityTier != null ? r.currentMobilityTier.name() : null,
                r.mobilityStartExam,
                r.lastTransitionExam,
                historySnap));
        }
        return out;
    }

    /** 导入 Mobility 运行时状态（重建 WeakHashMap key，绑定回恢复后的 Student 对象）。 */
    public static void importState(List<Student> studentsInOrder,
                                   List<GameSnapshot.MobilityRecordSnapshot> records) {
        studentRecords.clear();
        if (records == null) return;
        for (GameSnapshot.MobilityRecordSnapshot snap : records) {
            if (snap.getStudentIndex() < 0 || snap.getStudentIndex() >= studentsInOrder.size()) continue;
            Student s = studentsInOrder.get(snap.getStudentIndex());
            MobilityRecord r = new MobilityRecord(StudentTier.valueOf(snap.getOriginalTier()));
            r.currentMobilityTier = snap.getCurrentMobilityTier() != null
                ? StudentTier.valueOf(snap.getCurrentMobilityTier()) : null;
            r.mobilityStartExam = snap.getMobilityStartExam();
            r.lastTransitionExam = snap.getLastTransitionExam();
            for (GameSnapshot.ExamDirectionSnapshot h : snap.getHistory()) {
                r.history.add(new ExamSnapshot(Direction.valueOf(h.getDirection()), h.getDeviationRatio()));
            }
            studentRecords.put(s, r);
        }
    }

    // ==================== 内部结构函数 ====================

    /** 方向性偏离：deviationRatio 由 (actual - expected) / maxTotal 决定，不再用 Math.abs 丢失方向 */
    static Direction computeDirection(ExamResult evidence) {
        double deviationRatio = computeDeviationRatio(evidence);
        if (deviationRatio > MobilityConfig.DEVIATION_THRESHOLD_RATIO) return Direction.UP;
        if (deviationRatio < -MobilityConfig.DEVIATION_THRESHOLD_RATIO) return Direction.DOWN;
        return Direction.NONE;
    }

    /** 偏离比 = (actualTotal - expectedTotal) / 满分总分（正值向上，负值向下） */
    static double computeDeviationRatio(ExamResult evidence) {
        double maxTotal = ExamScoreRules.getMaxTotal();
        if (maxTotal <= 0) return 0.0;
        return (evidence.getTotalScore() - evidence.getExpectedTotal()) / maxTotal;
    }

    /**
     * 跃迁概率：
     *   streak < MIN_DEVIATION_STREAK → 0
     *   满足 streak → base 概率 + 更长 streak bonus + extreme bonus，× examTypeMultiplier，
     *   最终 clamp 到 [0, MAX_MOBILITY_PROBABILITY]
     */
    static double computeMobilityProbability(MobilityRecord record, ExamType examType) {
        int streak = record.currentStreak();
        if (streak < MobilityConfig.MIN_DEVIATION_STREAK) return 0.0;

        double p = MobilityConfig.BASE_MOBILITY_PROBABILITY;
        int bonusStreak = streak - MobilityConfig.MIN_DEVIATION_STREAK;
        p += bonusStreak * MobilityConfig.STREAK_BONUS;
        if (record.isExtreme()) {
            p += MobilityConfig.EXTREME_BONUS;
        }
        double multiplier = MobilityConfig.EXAM_TYPE_MULTIPLIER.getOrDefault(examType, 0.0);
        p *= multiplier;

        return Math.max(0.0, Math.min(MobilityConfig.MAX_MOBILITY_PROBABILITY, p));
    }

    /**
     * 跃迁目标由方向决定（一次只移动一个结构层级），与随机无关。
     */
    static StudentTier determineMobilityTarget(Direction direction, StudentTier current) {
        if (direction == Direction.UP) {
            switch (current) {
                case LOW:      return StudentTier.MID;
                case MID:      return StudentTier.MID_HIGH;
                case MID_HIGH: return StudentTier.TOP;
                case SPECIAL:  return StudentTier.MID_HIGH;
                case TOP:      return null; // 已到顶端，无向上目标
                default:       return null;
            }
        } else if (direction == Direction.DOWN) {
            switch (current) {
                case TOP:      return StudentTier.MID_HIGH;
                case MID_HIGH: return StudentTier.MID;
                case MID:      return StudentTier.LOW;
                case SPECIAL:  return StudentTier.LOW;
                case LOW:      return null; // 已到底端，无向下目标
                default:       return null;
            }
        }
        return null; // NONE 方向不跃迁
    }

    // ==================== 事件日志 ====================

    /** 进入跃迁：简洁日志，不消费额外 RNG */
    private static void logMobility(Student student, Direction direction, double probability) {
        System.out.println(String.format(
            "[MOBILITY] name=%s direction=%s baseTier=%s effectiveTier=%s streak=%d probability=%.4f",
            student.getName(),
            direction.name(),
            student.getTier(),
            EffectiveTierResolver.resolve(student),
            currentStreakOf(student),
            probability));
    }

    /** 回归：日志打印 base →（回归到 original） */
    private static void logRegress(Student student, StudentTier fromTier, StudentTier toTier) {
        System.out.println(String.format(
            "[MOBILITY-REGRESS] name=%s %s → %s",
            student.getName(),
            fromTier,
            toTier));
    }

    private static int currentStreakOf(Student student) {
        MobilityRecord record = studentRecords.get(student);
        return record != null ? record.currentStreak() : 0;
    }

    // ==================== 内部状态 ====================

    /** 方向性偏离 */
    enum Direction {
        UP, DOWN, NONE
    }

    /** 每场考试的偏离证据快照 */
    static class ExamSnapshot {
        final Direction direction;
        final double deviationRatio;

        ExamSnapshot(Direction direction, double deviationRatio) {
            this.direction = direction;
            this.deviationRatio = deviationRatio;
        }
    }

    /** 单个学生的跃迁状态机 */
    static class MobilityRecord {
        final StudentTier originalTier;
        StudentTier currentMobilityTier;   // null = 未跃迁
        int mobilityStartExam = -1;        // 进入跃迁的考试序号
        int lastTransitionExam = 0;        // 最近一次进入/回归的考试序号（0 = 从未）
        final List<ExamSnapshot> history = new java.util.ArrayList<>();

        MobilityRecord(StudentTier tier) {
            this.originalTier = tier != null ? tier : StudentTier.MID;
        }

        StudentTier originalTier() {
            return originalTier;
        }

        List<ExamSnapshot> history() {
            return Collections.unmodifiableList(history);
        }

        void appendExam(Direction direction, double deviationRatio) {
            history.add(new ExamSnapshot(direction, deviationRatio));
        }

        /** 当前 effectiveTier（active 则临时层，否则原始层） */
        StudentTier effectiveTier() {
            return currentMobilityTier != null ? currentMobilityTier : originalTier;
        }

        /** active Mobility 的临时层，无则 null */
        StudentTier activeTier() {
            return currentMobilityTier;
        }

        boolean hasActive() {
            return currentMobilityTier != null;
        }

        int examsSinceTransition(int examSeq) {
            return mobilityStartExam > 0 ? (examSeq - mobilityStartExam) : 0;
        }

        boolean isInCooldown(int examSeq) {
            return lastTransitionExam > 0 && (examSeq - lastTransitionExam) < MobilityConfig.COOLDOWN_EXAMS;
        }

        void enterMobility(StudentTier target, int examSeq) {
            this.currentMobilityTier = target;
            this.mobilityStartExam = examSeq;
            this.lastTransitionExam = examSeq;
        }

        void regress(int examSeq) {
            this.currentMobilityTier = null;
            this.mobilityStartExam = -1;
            this.lastTransitionExam = examSeq;
        }

        Direction lastDirection() {
            if (history.isEmpty()) return Direction.NONE;
            return history.get(history.size() - 1).direction;
        }

        /** 连续同方向偏离场次；NONE 或方向翻转会打断 */
        int currentStreak() {
            if (history.isEmpty()) return 0;
            Direction last = lastDirection();
            if (last == Direction.NONE) return 0;
            int streak = 0;
            for (int i = history.size() - 1; i >= 0; i--) {
                if (history.get(i).direction == last) {
                    streak++;
                } else {
                    break;
                }
            }
            return streak;
        }

        /** 本场是否为极端表现（最近一场偏离比超极端阈值） */
        boolean isExtreme() {
            if (history.isEmpty()) return false;
            return Math.abs(history.get(history.size() - 1).deviationRatio) >= MobilityConfig.EXTREME_DEVIATION_RATIO;
        }
    }
}