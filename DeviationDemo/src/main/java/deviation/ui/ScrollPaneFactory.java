package deviation.ui;

import javafx.scene.Node;
import javafx.scene.control.ScrollPane;

/**
 * FINAL SCROLL SYSTEM — ScrollPane Factory
 *
 * Do NOT use "new ScrollPane()" directly.
 * Always use this factory to create ScrollPane instances.
 *
 * This guarantees:
 *   - UnifiedScrollController is installed
 *   - Consistent CSS
 *   - fitToWidth = true
 *   - pannable = false
 *   - hbar hidden
 */
public final class ScrollPaneFactory {

    /**
     * Create a ScrollPane with unified scroll control.
     *
     * @param content the node to display inside the scroll pane
     * @return a configured ScrollPane with UnifiedScrollController installed
     */
    public static ScrollPane create(Node content) {
        ScrollPane pane = new ScrollPane(content);
        UnifiedScrollController.install(pane);
        return pane;
    }

    /**
     * Create a ScrollPane with unified scroll control and custom style.
     *
     * @param content the node to display inside the scroll pane
     * @param additionalStyle additional CSS style to append
     * @return a configured ScrollPane with UnifiedScrollController installed
     */
    public static ScrollPane create(Node content, String additionalStyle) {
        ScrollPane pane = new ScrollPane(content);
        UnifiedScrollController.install(pane);
        if (additionalStyle != null && !additionalStyle.isEmpty()) {
            pane.setStyle(pane.getStyle() + " " + additionalStyle);
        }
        return pane;
    }

    private ScrollPaneFactory() {
        // Utility class — prevent instantiation
    }
}
