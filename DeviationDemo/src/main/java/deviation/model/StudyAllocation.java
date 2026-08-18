package deviation.model;

import java.util.EnumMap;
import java.util.Map;

/**
 * 自习时间分配模型
 * 记录学生在各科目上分配的自习块数量
 */
public class StudyAllocation {
    
    private final EnumMap<Subject, Integer> subjectBlocks;
    private final int restBlocks;
    private final int observationBlocks;
    private final int assignedBlocks;
    private final int eligibleBlocks;
    
    public StudyAllocation(EnumMap<Subject, Integer> subjectBlocks, int restBlocks, 
                          int observationBlocks, int assignedBlocks, int eligibleBlocks) {
        // Defensive copy: 防止外部修改影响内部状态
        this.subjectBlocks = subjectBlocks != null 
            ? new EnumMap<>(subjectBlocks) 
            : new EnumMap<>(Subject.class);
        
        // Validation: 确保参数合法性
        if (assignedBlocks < 0) {
            throw new IllegalArgumentException("assignedBlocks 不能为负数: " + assignedBlocks);
        }
        if (eligibleBlocks < 0) {
            throw new IllegalArgumentException("eligibleBlocks 不能为负数: " + eligibleBlocks);
        }
        if (assignedBlocks > eligibleBlocks) {
            throw new IllegalArgumentException(
                "assignedBlocks (" + assignedBlocks + ") 不能大于 eligibleBlocks (" + eligibleBlocks + ")");
        }
        if (restBlocks < 0) {
            throw new IllegalArgumentException("restBlocks 不能为负数: " + restBlocks);
        }
        if (observationBlocks < 0) {
            throw new IllegalArgumentException("observationBlocks 不能为负数: " + observationBlocks);
        }
        
        this.restBlocks = restBlocks;
        this.observationBlocks = observationBlocks;
        this.assignedBlocks = assignedBlocks;
        this.eligibleBlocks = eligibleBlocks;
    }
    
    /**
     * 获取指定科目的自习块数
     */
    public int getSubjectBlocks(Subject subject) {
        return subjectBlocks.getOrDefault(subject, 0);
    }
    
    /**
     * 获取指定科目的占比（相对于已分配的总块数）
     */
    public double getSubjectShare(Subject subject) {
        if (assignedBlocks == 0) return 0.0;
        return (double) getSubjectBlocks(subject) / assignedBlocks;
    }
    
    /**
     * 获取覆盖率（已分配块数 / 符合条件的总块数）
     */
    public double getCoverage() {
        if (eligibleBlocks == 0) return 0.0;
        return (double) assignedBlocks / eligibleBlocks;
    }
    
    public int getRestBlocks() {
        return restBlocks;
    }
    
    public int getObservationBlocks() {
        return observationBlocks;
    }
    
    public int getAssignedBlocks() {
        return assignedBlocks;
    }
    
    public int getEligibleBlocks() {
        return eligibleBlocks;
    }
    
    /**
     * 获取所有科目的分配映射（只读）
     */
    public Map<Subject, Integer> getAllSubjectBlocks() {
        return new EnumMap<>(subjectBlocks);
    }
    
    /**
     * 创建空的分配（用于 NPC 或无自习时间）
     */
    public static StudyAllocation empty() {
        return new StudyAllocation(new EnumMap<>(Subject.class), 0, 0, 0, 0);
    }
    
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("StudyAllocation[");
        sb.append("eligible=").append(eligibleBlocks);
        sb.append(", assigned=").append(assignedBlocks);
        sb.append(", coverage=").append(String.format("%.2f", getCoverage()));
        sb.append(", rest=").append(restBlocks);
        sb.append(", observe=").append(observationBlocks);
        sb.append(", subjects={");
        for (Map.Entry<Subject, Integer> entry : subjectBlocks.entrySet()) {
            sb.append(entry.getKey().getChineseName()).append("=").append(entry.getValue()).append(",");
        }
        if (!subjectBlocks.isEmpty()) {
            sb.setLength(sb.length() - 1); // 移除最后的逗号
        }
        sb.append("}]");
        return sb.toString();
    }
}
