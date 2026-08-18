package deviation.model;

/**
 * SubjectCorrelationMatrix：学科相关性矩阵（最小必要）
 * 
 * 定义科目之间的联动关系，用于生成"联动偏科"效果。
 * 
 * 相关性含义：
 *   > 0  : 正相关（如数学↔物理）—— 强一科，另一科也倾向偏强
 *   < 0  : 负相关（如理科↔文科）—— 强理科，文科倾向偏弱
 *   = 0  : 无关联
 * 
 * 取值范围：[-1.0, 1.0]
 */
public final class SubjectCorrelationMatrix {

    /** 获取两科目之间的相关性系数 */
    public static double get(Subject a, Subject b) {
        if (a == b) return 1.0;

        // 理科内部强正相关
        if (a.isScience() && b.isScience()) return 0.6;
        // 文科内部中等正相关
        if (a.isArts() && b.isArts()) return 0.4;
        // 文理交叉：轻度负相关（偏科效应）
        if (a.isScience() && b.isArts()) return -0.2;
        if (a.isArts() && b.isScience()) return -0.2;

        // 语言类与数理交叉
        if (a == Subject.ENGLISH || b == Subject.ENGLISH) {
            if (a == Subject.MATH || b == Subject.MATH) return 0.1;
            if (a == Subject.HISTORY || b == Subject.HISTORY) return 0.3;
        }

        // 特定强关联
        if ((a == Subject.MATH && b == Subject.PHYSICS) ||
            (a == Subject.PHYSICS && b == Subject.MATH)) return 0.8;
        if ((a == Subject.MATH && b == Subject.CHEMISTRY) ||
            (a == Subject.CHEMISTRY && b == Subject.MATH)) return 0.7;
        if ((a == Subject.HISTORY && b == Subject.POLITICS) ||
            (a == Subject.POLITICS && b == Subject.HISTORY)) return 0.7;
        if ((a == Subject.GEOGRAPHY && b == Subject.HISTORY) ||
            (a == Subject.HISTORY && b == Subject.GEOGRAPHY)) return 0.5;

        return 0.0;
    }

    /** 计算某科目受其他科目影响的联动分数 */
    public static double getCorrelatedInfluence(Subject target, ExamProfile profile) {
        double influence = 0.0;
        for (Subject sb : Subject.coreSubjects()) {
            if (sb == target) continue;
            double corr = get(target, sb);
            double otherAbility = profile.getAbility(sb);
            // 正相关：其他科强 → 本科也倾向强
            // 负相关：其他科强 → 本科倾向弱
            influence += corr * (otherAbility - 50.0) * 0.15;
        }
        return influence;
    }
}
