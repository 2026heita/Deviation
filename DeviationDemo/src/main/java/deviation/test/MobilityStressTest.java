package deviation.test;

import deviation.data.DemoDataFactory;
import deviation.data.WeekCalendar;
import deviation.engine.*;
import deviation.model.*;

import java.util.*;

/**
 * MobilityLayer 压力测试（真实学期考试链）
 *
 * 说明：
 *   - 只跑 WeekCalendar 定义的真实学期（第1~20周，共 6 场正式考试）
 *     BASELINE week1、MONTHLY week4/12/16、MIDTERM week8/20
 *   - BASELINE 与 NONE 不触发跃迁，因此实际可触发跃迁的正式考试更少
 *   - 概率设计目标为 0.5%~1.5%，极低；本测试用于观察真实链路中的跃迁/回归现象，
 *     不做强统计断言（生命周期/概率的确定性验证由 MobilityRegressionTest 承担）
 */
public class MobilityStressTest {

    public static void main(String[] args) {
        System.out.println("=== MobilityLayer Stress Test (真实学期第1~20周) ===");
        MobilityLayer.reset();

        GameState state = DemoDataFactory.createInitialGameState();
        List<Student> students = new ArrayList<>(state.getAllStudents());

        int totalExams = 0;
        int totalMobilityEvents = 0;
        int totalRegressEvents = 0;
        Map<String, Integer> studentMoveCount = new HashMap<>();

        int totalWeeks = WeekCalendar.getTotalWeeks();
        for (int week = 1; week <= totalWeeks; week++) {
            ExamType examType = WeekCalendar.getExamType(week);
            if (examType == ExamType.NONE) {
                continue;
            }
            totalExams++;

            // 记录考试前的有效层级
            Map<String, StudentTier> beforeTiers = new HashMap<>();
            for (Student s : students) {
                beforeTiers.put(s.getName(), EffectiveTierResolver.resolve(s));
            }

            ExamEngine.processBatchExam(students, week);

            // 统计层级变化（跃迁或回归都计入）
            for (Student s : students) {
                StudentTier before = beforeTiers.get(s.getName());
                StudentTier after = EffectiveTierResolver.resolve(s);
                if (before != after) {
                    if (after == s.getTier()) {
                        totalRegressEvents++;
                    } else {
                        totalMobilityEvents++;
                        studentMoveCount.merge(s.getName(), 1, Integer::sum);
                    }
                    System.out.printf("  [STATE-CHANGE] Week %d: %s %s → %s%n",
                        week, s.getName(), before.name(), after.name());
                }
            }
        }

        System.out.println("\n=== 总结 ===");
        System.out.printf("考试场次: %d (仅 WeekCalendar 正式考试)%n", totalExams);
        System.out.printf("跃迁事件: %d%n", totalMobilityEvents);
        System.out.printf("回归事件: %d%n", totalRegressEvents);

        if (!studentMoveCount.isEmpty()) {
            System.out.println("\n跃迁学生列表:");
            studentMoveCount.forEach((name, count) ->
                System.out.printf("  %-10s: %d 次跃迁%n", name, count));
        } else {
            System.out.println("本学期内无跃迁（0.5%~1.5% 极低概率 + BASELINE 不触发，属正常现象）");
        }
    }
}