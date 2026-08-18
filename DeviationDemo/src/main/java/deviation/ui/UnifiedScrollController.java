package deviation.ui;

import javafx.animation.AnimationTimer;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.ScrollEvent;

/**
 * FINAL SCROLL SYSTEM
 *
 * Do NOT implement custom scrolling.
 * All ScrollPane instances MUST use this controller.
 *
 * Prohibited (globally):
 *   - Timeline scroll
 *   - TranslateY scrolling
 *   - velocity scrolling
 *   - inertia scrolling
 *   - damping / friction
 *   - smoothScroll()
 *   - AnimationTimer custom scrolling
 *   - ScrollPane.setOnScroll()
 *
 * Target experience:
 *   VSCode / IntelliJ / IDE Console / Industrial Control UI
 *   = "input immediate response + render micro-interpolation"
 *
 * Frozen parameters (DO NOT MODIFY unless global scroll feel breaks):
 *   LERP = 0.16
 *   ADAPTIVE_BASE_SPEED = 0.0012
 *   ADAPTIVE_MAX_RATIO = 6.0
 *   EPSILON = 0.0005
 */
public final class UnifiedScrollController {

    // ========== FROZEN PARAMETERS (DO NOT MODIFY) ==========
    private static final double LERP = 0.16;
    private static final double ADAPTIVE_BASE_SPEED = 0.0022;
    private static final double ADAPTIVE_MAX_RATIO = 6.0;
    private static final double EPSILON = 0.0005;
    // =======================================================

    private static final boolean DEBUG = false;

    /**
     * Install unified scroll controller on a ScrollPane.
     * This is the ONLY allowed way to handle scrolling in this project.
     *
     * @param pane the ScrollPane to control
     * @throws IllegalArgumentException if pane already has a custom scroll handler
     */
    public static void install(ScrollPane pane) {
        // Guard: reject panes with custom scroll handlers
        if (pane.getOnScroll() != null) {
            throw new IllegalStateException(
                "Custom scroll handler forbidden. "
                + "Use UnifiedScrollController.install() exclusively."
            );
        }

        if (pane.getProperties().containsKey("UNIFIED_SCROLL_INSTALLED")) {
            return;
        }
        pane.getProperties().put("UNIFIED_SCROLL_INSTALLED", true);

        pane.setPannable(false);
        pane.setFitToWidth(true);
        pane.setFitToHeight(false);
        pane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        pane.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        pane.setStyle(
            "-fx-background-insets: 0; "
            + "-fx-padding: 0; "
            + "-fx-background-color: transparent; "
            + "-fx-background: transparent;"
        );

        final double[] targetVvalue = {pane.getVvalue()};
        final double[] renderVvalue = {pane.getVvalue()};
        final boolean[] running = {false};
        final int[] timerCount = {0};

        final AnimationTimer renderTimer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                timerCount[0]++;

                double diff = targetVvalue[0] - renderVvalue[0];

                if (Math.abs(diff) < EPSILON) {
                    renderVvalue[0] = targetVvalue[0];
                    pane.setVvalue(renderVvalue[0]);
                    running[0] = false;
                    stop();
                    return;
                }

                renderVvalue[0] += diff * LERP;
                renderVvalue[0] = Math.max(0, Math.min(1, renderVvalue[0]));
                pane.setVvalue(renderVvalue[0]);

                if (DEBUG) {
                    String owner = (String) pane.getProperties().getOrDefault("scroll_owner", "unknown");
                    System.out.println("[SCROLL] owner=" + owner + " target=" + String.format("%.4f", targetVvalue[0]) + " render=" + String.format("%.4f", renderVvalue[0]) + " timer=" + timerCount[0]);
                }
            }
        };

        pane.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene == null) {
                renderTimer.stop();
                running[0] = false;
            }
        });

        pane.addEventFilter(ScrollEvent.SCROLL, e -> {
            double contentHeight = pane.getContent().getBoundsInLocal().getHeight();
            double viewportHeight = pane.getViewportBounds().getHeight();
            double ratio = (viewportHeight > 0 && contentHeight > viewportHeight)
                    ? contentHeight / viewportHeight
                    : 1.0;
            double adaptiveRatio = Math.max(ratio, 2.5);
            double adaptiveSpeed = ADAPTIVE_BASE_SPEED * Math.min(adaptiveRatio, ADAPTIVE_MAX_RATIO);

            double delta = -e.getDeltaY() * adaptiveSpeed;
            double next = targetVvalue[0] + delta;
            next = Math.max(0, Math.min(1, next));
            targetVvalue[0] = next;

            if (!running[0]) {
                running[0] = true;
                renderTimer.start();
            }

            e.consume();
        });
    }

    public static void reset(ScrollPane pane) {
        pane.setVvalue(0);
    }
}
