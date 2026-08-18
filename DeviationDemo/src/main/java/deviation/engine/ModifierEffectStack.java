package deviation.engine;

import java.util.*;

/**
 * Modifier 效果栈（Effect Stack）
 *
 * 职责：仅描述 "节点造成了什么影响"
 * 约束：
 * - 与 ObservationNodeDefinition 完全解耦
 * - Definition 的 modifiers 是静态声明，EffectStack 是动态运行时汇总
 * - 支持 push/pop 用于 event rollback / timeline rewind
 *
 * 适用场景：
 * - 节点完成后激活的 modifier 汇总
 * - 临时 buff 的附加与撤销
 * - save/load 序列化
 * - 效果冲突/覆盖处理
 */
public class ModifierEffectStack {

    /** 单个 modifier 条目 */
    public static final class Entry {
        private final String key;
        private final double value;
        private final String sourceNodeId; // 产生该 modifier 的节点
        private final boolean temporary;

        public Entry(String key, double value, String sourceNodeId, boolean temporary) {
            this.key = key;
            this.value = value;
            this.sourceNodeId = sourceNodeId;
            this.temporary = temporary;
        }

        public String getKey() { return key; }
        public double getValue() { return value; }
        public String getSourceNodeId() { return sourceNodeId; }
        public boolean isTemporary() { return temporary; }

        @Override
        public String toString() {
            return "Entry{key='" + key + "', value=" + value +
                    ", source='" + sourceNodeId + "', temp=" + temporary + "}";
        }
    }

    // --- 效果栈（有序，后进先出用于 rollback） ---
    private final List<Entry> stack = new ArrayList<>();

    /** 压入一个 modifier 效果 */
    public void push(Entry entry) {
        stack.add(entry);
    }

    /** 弹出最后一个效果（用于 rollback） */
    public Entry pop() {
        if (stack.isEmpty()) return null;
        return stack.remove(stack.size() - 1);
    }

    /** 弹出指定节点产生的所有效果 */
    public List<Entry> popAllFromSource(String sourceNodeId) {
        List<Entry> removed = new ArrayList<>();
        Iterator<Entry> it = stack.iterator();
        while (it.hasNext()) {
            Entry e = it.next();
            if (e.getSourceNodeId().equals(sourceNodeId)) {
                removed.add(e);
                it.remove();
            }
        }
        return removed;
    }

    /** 获取某个 key 的累计值（叠加模式） */
    public double getSum(String key) {
        double sum = 0.0;
        for (Entry e : stack) {
            if (e.getKey().equals(key)) {
                sum += e.getValue();
            }
        }
        return sum;
    }

    /** 获取某个 key 的最新值（覆盖模式） */
    public double getLatest(String key) {
        for (int i = stack.size() - 1; i >= 0; i--) {
            if (stack.get(i).getKey().equals(key)) {
                return stack.get(i).getValue();
            }
        }
        return 0.0;
    }

    /** 获取所有当前活跃的效果 */
    public List<Entry> getAll() {
        return Collections.unmodifiableList(stack);
    }

    /** 清空所有效果 */
    public void clear() {
        stack.clear();
    }

    /** 当前效果数量 */
    public int size() {
        return stack.size();
    }

    @Override
    public String toString() {
        return "ModifierEffectStack{entries=" + stack.size() + "}";
    }
}
