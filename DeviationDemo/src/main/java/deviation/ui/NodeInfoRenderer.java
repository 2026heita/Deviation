package deviation.ui;

import deviation.config.ObservationNodeConfig;
import deviation.config.ObservationNodeDatabase;
import deviation.engine.NarrativeState;
import deviation.ui.Style;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.paint.Color;

/**
 * 节点信息渲染器 — 严格模板填充（非解释器）
 *
 * UI字段映射标准（唯一允许格式）：
 * 名称 → title
 * 简介 → description
 * 前置条件 → prerequisitesText
 * 效果 → unlockedFeaturesText
 * 数值效果 → modifiersText
 * 研发周期 → researchTimeText
 * 代价 → costText
 * 未研发限制 → lockoutText
 */
public class NodeInfoRenderer {

    // ==================== NarrativeState 氛围方案（仅样式） ====================

    static class AtmosphereScheme {
        final Color panelBackground;
        final Color panelBorderColor;
        final Color titleColor;
        final Color sectionTitleColor;
        final Color textColor;
        final double layerSpacing;
        final double borderWidth;

        AtmosphereScheme(Color panelBackground, Color panelBorderColor, Color titleColor,
                         Color sectionTitleColor, Color textColor, double layerSpacing,
                         double borderWidth) {
            this.panelBackground = panelBackground;
            this.panelBorderColor = panelBorderColor;
            this.titleColor = titleColor;
            this.sectionTitleColor = sectionTitleColor;
            this.textColor = textColor;
            this.layerSpacing = layerSpacing;
            this.borderWidth = borderWidth;
        }
    }

    private static final AtmosphereScheme PERCEPTION_SCHEME = new AtmosphereScheme(
        Color.web("#1E1E2E"), Color.web("#6B7FD0"), Color.web("#8BA0FF"),
        Color.web("#9B8FDF"), Color.web("#9BA3B8"), 12.0, 1.0);

    private static final AtmosphereScheme SOCIAL_SCHEME = new AtmosphereScheme(
        Color.web("#22202E"), Color.web("#8A7BA0"), Color.web("#B0A5D0"),
        Color.web("#A899C5"), Color.web("#A0A0B8"), 14.0, 0.8);

    private static final AtmosphereScheme INTERPRETATION_SCHEME = new AtmosphereScheme(
        Color.web("#281E30"), Color.web("#9B6BD0"), Color.web("#C090E8"),
        Color.web("#B080D0"), Color.web("#9A90A8"), 13.0, 1.2);

    private static AtmosphereScheme getCurrentScheme() {
        if (!NarrativeState.isActive()) return null;
        NarrativeState.NarrativeType type = NarrativeState.getCurrentNarrativeType();
        if (type == NarrativeState.NarrativeType.PERCEPTION_ABNOMALY) return PERCEPTION_SCHEME;
        if (type == NarrativeState.NarrativeType.SOCIAL_OBSERVATION) return SOCIAL_SCHEME;
        return INTERPRETATION_SCHEME;
    }

    // ==================== 主渲染方法 ====================

    /**
     * 将节点信息渲染到详情面板 — 严格8段模板
     */
    public static void renderNodeDetail(String nodeId, VBox detailPanel) {
        if (detailPanel == null) return;
        System.out.println("[RENDER_NODE] " + nodeId);
        detailPanel.getChildren().clear();

        if (nodeId == null) {
            Label hint = new Label("点击节点查看详情\n右键点击设为研发目标");
            hint.setFont(Font.font("Microsoft YaHei", 13));
            hint.setTextFill(Style.TEXT_MUTED);
            hint.setWrapText(true);
            detailPanel.getChildren().add(hint);
            return;
        }

        ObservationNodeConfig config = ObservationNodeDatabase.getConfig(nodeId);
        if (config == null) {
            Label hint = new Label("节点配置未找到: " + nodeId);
            hint.setFont(Font.font("Microsoft YaHei", 13));
            hint.setTextFill(Style.TEXT_MUTED);
            detailPanel.getChildren().add(hint);
            return;
        }

        AtmosphereScheme scheme = getCurrentScheme();
        Color textColor = scheme != null ? scheme.textColor : Style.TEXT_SECONDARY;
        Color sectionColor = scheme != null ? scheme.sectionTitleColor : Style.TEXT_SECONDARY;

        applyPanelStyle(detailPanel, scheme);

        // ① 名称 → title
        detailPanel.getChildren().add(buildSection("名称", config.getTitle(), sectionColor, textColor, true));

        // ② 简介 → description
        detailPanel.getChildren().add(buildSection("简介", config.getDescription(), sectionColor, textColor));

        // ③ 前置条件 → prerequisitesText
        detailPanel.getChildren().add(buildSection("前置条件", config.getPrerequisitesText(), sectionColor, textColor));

        // ④ 效果 → unlockedFeaturesText
        detailPanel.getChildren().add(buildBulletSection("效果", config.getUnlockedFeaturesText(), sectionColor, textColor));

        // ⑤ 数值效果 → modifiersText
        detailPanel.getChildren().add(buildBulletSection("数值效果", config.getModifiersText(), sectionColor, textColor));

        // ⑥ 研发周期 → researchTimeText
        detailPanel.getChildren().add(buildSection("研发周期", config.getResearchTimeText(), sectionColor, textColor));

        // ⑦ 代价 → costText
        detailPanel.getChildren().add(buildSection("代价", config.getCostText(), sectionColor, textColor));

        // ⑧ 未研发限制 → lockoutText
        detailPanel.getChildren().add(buildBulletSection("未研发限制", config.getLockoutText(), sectionColor, textColor));
    }

    // ==================== 模板构建方法 ====================

    /** 普通段落：标题 + 文本 */
    private static VBox buildSection(String sectionTitle, String content, Color sectionColor, Color textColor) {
        return buildSection(sectionTitle, content, sectionColor, textColor, false);
    }

    private static VBox buildSection(String sectionTitle, String content, Color sectionColor, Color textColor, boolean isName) {
        VBox container = new VBox(4);
        container.setPadding(new Insets(isName ? 0 : 8, 0, 0, 0));

        Label title = new Label(sectionTitle + "：");
        title.setFont(Font.font("Microsoft YaHei", FontWeight.BOLD, isName ? 14 : 12));
        title.setTextFill(sectionColor);
        container.getChildren().add(title);

        if (content != null && !content.isEmpty()) {
            String[] lines = content.split("\n");
            for (String line : lines) {
                String trimmed = line.trim();
                if (!trimmed.isEmpty()) {
                    Label text = new Label(trimmed);
                    text.setFont(Font.font("Microsoft YaHei", 12));
                    text.setTextFill(textColor);
                    text.setWrapText(true);
                    container.getChildren().add(text);
                }
            }
        }

        return container;
    }

    /** 要点段落：标题 + 圆点列表 */
    private static VBox buildBulletSection(String sectionTitle, String content, Color sectionColor, Color textColor) {
        VBox container = new VBox(4);
        container.setPadding(new Insets(8, 0, 0, 0));

        Label title = new Label(sectionTitle + "：");
        title.setFont(Font.font("Microsoft YaHei", FontWeight.BOLD, 12));
        title.setTextFill(sectionColor);
        container.getChildren().add(title);

        if (content != null && !content.isEmpty()) {
            String[] lines = content.split("\n");
            for (String line : lines) {
                String trimmed = line.trim();
                if (!trimmed.isEmpty()) {
                    container.getChildren().add(buildBulletPoint(trimmed, textColor));
                }
            }
        }

        return container;
    }

    // ==================== 辅助方法 ====================

    private static void applyPanelStyle(VBox panel, AtmosphereScheme scheme) {
        if (scheme != null) {
            panel.setStyle(
                "-fx-background-color: #" + toHex(scheme.panelBackground) + ";" +
                "-fx-border-color: #" + toHex(scheme.panelBorderColor) + ";" +
                "-fx-border-width: " + scheme.borderWidth + ";" +
                "-fx-border-radius: 4;"
            );
            panel.setPadding(new Insets(16, 14, 16, 14));
            panel.setSpacing(scheme.layerSpacing);
        } else {
            panel.setStyle("");
            panel.setPadding(new Insets(16, 14, 16, 14));
            panel.setSpacing(12);
        }
    }

    private static String toHex(Color color) {
        return String.format("%02X%02X%02X",
            (int)(color.getRed() * 255),
            (int)(color.getGreen() * 255),
            (int)(color.getBlue() * 255));
    }

    private static Label buildBulletPoint(String text, Color color) {
        Label label = new Label("• " + text);
        label.setFont(Font.font("Microsoft YaHei", 12));
        label.setTextFill(color);
        label.setWrapText(true);
        return label;
    }
}
