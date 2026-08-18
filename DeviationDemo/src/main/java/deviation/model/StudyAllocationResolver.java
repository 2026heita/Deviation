package deviation.model;

import deviation.school.timetable.BlockType;
import deviation.school.timetable.WeekTimetable;
import deviation.school.timetable.DaySchedule;
import deviation.school.timetable.ClassBlock;

import java.util.EnumMap;

/**
 * 自习时间分配解析器
 * 根据 WeekTimetable 和 PlayerWeekPlanState 计算实际的自习分配
 */
public class StudyAllocationResolver {
    
    // 自习选项标签常量
    private static final String LABEL_REST = "娱乐/休息";
    private static final String LABEL_OBSERVE = "观察";
    
    /**
     * 解析指定周的自习分配
     * @param plan 周计划状态
     * @param timetable 周课表
     * @return 自习分配结果
     */
    public static StudyAllocation resolve(PlayerWeekPlanState plan, WeekTimetable timetable) {
        // 空值安全检查
        if (plan == null || timetable == null) {
            return StudyAllocation.empty();
        }
        
        EnumMap<Subject, Integer> subjectBlocks = new EnumMap<>(Subject.class);
        int restBlocks = 0;
        int observationBlocks = 0;
        int assignedBlocks = 0;
        int eligibleBlocks = 0;
        
        // 遍历周一到周五
        for (int dayIdx = 0; dayIdx < 5; dayIdx++) {
            DaySchedule day = timetable.getDay(dayIdx);
            if (day == null) continue;
            
            // 遍历每个课程块
            int blockIdx = 0;
            for (ClassBlock block : day.getBlocks()) {
                if (block == null) continue;
                
                BlockType blockType = block.getType();
                
                // 只有 STUDY 和 FREE_TIME 类型的块可以安排自习
                if (blockType != BlockType.STUDY && blockType != BlockType.FREE_TIME) {
                    blockIdx++;
                    continue;
                }
                
                // 这是一个符合条件的自习块
                eligibleBlocks++;
                
                // 获取玩家的选择
                String choice = plan.getStudyChoice(dayIdx, blockIdx);
                if (choice == null || choice.isEmpty()) {
                    blockIdx++;
                    continue;
                }
                
                // 解析选择类型
                if (LABEL_REST.equals(choice)) {
                    restBlocks++;
                    assignedBlocks++;
                } else if (LABEL_OBSERVE.equals(choice)) {
                    observationBlocks++;
                    assignedBlocks++;
                } else {
                    // 尝试解析为科目
                    Subject subject = Subject.fromChineseName(choice);
                    if (subject != null) {
                        subjectBlocks.merge(subject, 1, Integer::sum);
                        assignedBlocks++;
                    }
                    // 无效选择忽略，不计入 assignedBlocks
                }
                blockIdx++;
            }
        }
        
        return new StudyAllocation(subjectBlocks, restBlocks, observationBlocks, 
                                   assignedBlocks, eligibleBlocks);
    }
}
