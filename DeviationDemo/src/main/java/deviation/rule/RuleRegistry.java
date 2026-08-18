package deviation.rule;

import java.util.ArrayList;
import java.util.List;

public class RuleRegistry {

    private final List<Rule> rules = new ArrayList<>();

    public void register(Rule rule) {
        rules.add(rule);
    }

    public List<Rule> getRules() {
        return rules;
    }

    // 按作用域 + 阶段过滤
    public List<Rule> getMatchedRules(String scope, String phase) {
        return rules.stream()
                .filter(r -> r.getScope().equals(scope) || r.getScope().equals("global"))
                .filter(r -> r.getPhase().equals(phase))
                .sorted((a, b) -> Integer.compare(b.getPriority(), a.getPriority()))
                .toList();
    }
}
