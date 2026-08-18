package deviation.model;

/**
 * NPC 规划风格：从 NpcProfile 的稳定特征确定性推导，决定每周计划倾向。
 *
 * 不依赖姓名 / hash / 首字母 —— 同一 NpcProfile 恒映射到同一风格。
 * NpcProfile 已在 StudentSnapshot 中按枚举名持久化，故风格可由 profile 确定性重建，
 * 无需新增 snapshot 字段，不触发 schema 升级。
 */
public enum NpcPlanningStyle {

    /** 均衡：兼顾主科与补弱 */
    BALANCED,
    /** 补弱型：资源偏向当前薄弱 / 遗忘严重学科 */
    WEAKNESS_RECOVERY,
    /** 强项聚焦：资源偏向当前优势学科，强项冲分 */
    STRENGTH_FOCUS,
    /** 稳定型：稳中求进，保护现有优势 */
    STABILITY;

    /**
     * 从 NpcProfile 的特征映射到规划风格（确定性、无姓名分支）。
     * 优先级：稳定 > 强项 > 补弱 > 均衡。
     */
    public static NpcPlanningStyle fromProfile(NpcProfile profile) {
        if (profile == null) return BALANCED;
        if (profile.getStabilityBias() >= 0.9) return STABILITY;
        if (profile.getMathBias() >= 0.9 || profile.getPhysicsBias() >= 0.9) return STRENGTH_FOCUS;
        if (profile.getRecoveryBias() >= 0.8) return WEAKNESS_RECOVERY;
        return BALANCED;
    }
}