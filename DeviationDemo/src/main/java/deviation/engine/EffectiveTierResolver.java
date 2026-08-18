package deviation.engine;

import deviation.model.Student;
import deviation.model.StudentTier;

/**
 * EffectiveTierResolver：本场考试"当前使用的层级"统一入口
 *
 * 语义：
 *   存在 active Mobility → currentMobilityTier
 *   否则 → student.getTier()
 *   都为空 → MID
 *
 * 所有 tier-dependent 逻辑（Generator / Constraint / Topology / DistributionLock /
 * FinalNormalization / 诊断）都应经由本 resolver 读取，而不再直接调 student.getTier()。
 * 后续若引入政策 Tier / 学校 Tier 等临时状态，在 resolver 内扩展即可。
 */
public final class EffectiveTierResolver {

    private EffectiveTierResolver() {}

    /**
     * 解析某个学生本场考试当前使用的有效层级
     */
    public static StudentTier resolve(Student student) {
        StudentTier mobilityTier = MobilityLayer.readActiveTier(student);
        if (mobilityTier != null) {
            return mobilityTier;
        }
        StudentTier baseTier = student != null ? student.getTier() : null;
        return baseTier != null ? baseTier : StudentTier.MID;
    }
}