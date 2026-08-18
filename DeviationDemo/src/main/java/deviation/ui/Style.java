package deviation.ui;

import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import java.util.Base64;

public class Style {

    public static final Color BG_DARK = Color.rgb(17, 18, 23);
    public static final Color BG_MID = Color.rgb(30, 32, 42);
    public static final Color BG_LIGHT = Color.rgb(38, 40, 55);
    public static final Color BG_TABLE_ROW_ODD = Color.rgb(24, 26, 34);
    public static final Color BG_TABLE_ROW_EVEN = Color.rgb(30, 32, 42);
    public static final Color BG_HEADER = Color.rgb(30, 32, 42);
    public static final Color BG_TABLE_SELECT = Color.rgb(36, 59, 102);

    public static final Color BORDER = Color.rgb(58, 61, 82);
    public static final Color BORDER_STRONG = Color.rgb(72, 76, 100);

    public static final Color ACCENT_BLUE = Color.rgb(76, 141, 255);
    public static final Color ACCENT_PURPLE = Color.rgb(154, 107, 255);
    public static final Color ACCENT_YELLOW = Color.rgb(224, 184, 76);
    public static final Color ACCENT_RED = Color.rgb(232, 93, 117);
    public static final Color ACCENT_GREEN = Color.rgb(84, 214, 138);
    public static final Color ACCENT_ORANGE = Color.rgb(220, 140, 80);
    public static final Color ACCENT_GOLD = Color.rgb(200, 170, 90);

    public static final Color TEXT_PRIMARY = Color.rgb(232, 234, 242);
    public static final Color TEXT_SECONDARY = Color.rgb(155, 160, 181);
    public static final Color TEXT_MUTED = Color.rgb(110, 115, 135);
    public static final Color TEXT_TABLE = Color.rgb(216, 220, 239);

    public static final String FONT_FAMILY = "Microsoft YaHei";

    public static final String TABLE_CSS =
        ".table-view { -fx-background-color: #181A22; -fx-table-cell-border-color: transparent; }" +
        ".table-view .column-header-background { -fx-background-color: #1A1D26; }" +
        ".table-view .column-header { -fx-background-color: #1A1D26; -fx-border-color: #2A2D3A; -fx-border-width: 0 1 1 0; }" +
        ".table-view .column-header .label { -fx-text-fill: #9BA0B5; -fx-font-size: 12px; -fx-font-weight: bold; }" +
        ".table-view .table-row-cell { -fx-background-color: #181A22; -fx-cell-size: 38; }" +
        ".table-view .table-row-cell:odd { -fx-background-color: #1E202A; }" +
        ".table-view .table-row-cell:selected { -fx-background-color: #243B66; }" +
        ".table-view .table-cell { -fx-text-fill: #D8DCEF; -fx-alignment: CENTER; -fx-padding: 2 4 2 4; }" +
        ".table-view .virtual-flow .scroll-bar:vertical { -fx-opacity: 0; -fx-pref-width: 1; -fx-max-width: 1; -fx-min-width: 1; }" +
        ".table-view .virtual-flow .scroll-bar:horizontal { -fx-opacity: 0; -fx-pref-height: 0; -fx-max-height: 0; -fx-min-height: 0; }" +
        ".text-area { -fx-background-color: #111217; -fx-control-inner-background: #111217; }" +
        ".text-area .content { -fx-background-color: #111217; }" +
        ".text-area .scroll-pane { -fx-background-color: #111217; }" +
        ".text-area .scroll-pane .viewport { -fx-background-color: #111217; }" +
        ".text-area .scroll-pane .scroll-bar:vertical { -fx-background-color: #111217; }" +
        ".text-area .scroll-pane .scroll-bar:vertical .thumb { -fx-background-color: #3A3D52; }" +
        ".text-area .scroll-pane .scroll-bar:horizontal { -fx-opacity: 0; -fx-pref-height: 0; }" +
        ".combo-box:disabled { -fx-opacity: 1.0; }" +
        ".combo-box:disabled .list-cell { -fx-opacity: 1.0; }" +
        ".tab-pane { -fx-background-color: #111217; }" +
        ".tab-pane > .tab-content-area { -fx-background-color: #111217; }" +
        ".tab-pane .tab { -fx-background-color: #1A1D26; }" +
        ".tab-pane .tab:selected { -fx-background-color: #242632; }" +
        ".tab-pane .tab-header-background { -fx-background-color: #161722; }";

    public static final String CSS_MAIN =
        "-fx-background-color: #111217;";

    public static final String CSS_PANEL =
        "-fx-background-color: #1E202A; -fx-border-color: #3A3D52; -fx-border-width: 1;";

    public static final String CSS_TEXT_AREA =
        "-fx-background-color: #16171F; -fx-control-inner-background: #16171F; "
        + "-fx-text-fill: #C8CAD5; -fx-font-size: 12px; -fx-border-color: #3A3D52; -fx-border-width: 1;";

    public static final String CSS_BUTTON =
        "-fx-background-color: #1E2335; -fx-text-fill: #E8EAF2; -fx-font-size: 14px; -fx-font-weight: bold; " +
        "-fx-padding: 12 24 12 24; -fx-background-radius: 2; -fx-border-color: #4C8DFF; -fx-border-width: 1.5;";
    public static final String CSS_BUTTON_HOVER =
        "-fx-background-color: #283250; -fx-text-fill: #FFFFFF; -fx-font-size: 14px; -fx-font-weight: bold; " +
        "-fx-padding: 12 24 12 24; -fx-background-radius: 2; -fx-border-color: #7AB4FF; -fx-border-width: 1.5;";
    public static final String CSS_BUTTON_DISABLED =
        "-fx-background-color: #1C1E28; -fx-text-fill: #606575; -fx-font-size: 14px; " +
        "-fx-padding: 12 24 12 24; -fx-background-radius: 2; -fx-border-color: #3A3D52; -fx-border-width: 1;";

    public static final String CSS_HINT =
        "-fx-background-color: #1E1C14; -fx-text-fill: #E0D090; -fx-font-size: 12px; -fx-padding: 8; " +
        "-fx-border-color: #4A4428; -fx-border-width: 1;";

    public static final String STYLE_MAIN = CSS_MAIN;
    public static final String STYLE_PANEL = CSS_PANEL;
    public static final String STYLE_STAT_BLOCK = "-fx-background-color: #1E202A; -fx-border-color: #3A3D52; -fx-border-width: 1;";
    public static final String STYLE_STAT_BLOCK_WARN = "-fx-background-color: #2A1E22; -fx-border-color: #5A3040; -fx-border-width: 1;";
    public static final String STYLE_STAT_BLOCK_EXAM = "-fx-background-color: #1E1C2C; -fx-border-color: #5A4C80; -fx-border-width: 1.5;";

    public static final Insets PANEL_PADDING = new Insets(10);
    public static final Insets SECTION_PADDING = new Insets(8);

    public static Font titleFont() { return Font.font(FONT_FAMILY, FontWeight.BOLD, 15); }
    public static Font subtitleFont() { return Font.font(FONT_FAMILY, FontWeight.BOLD, 12); }
    public static Font bodyFont() { return Font.font(FONT_FAMILY, 13); }
    public static Font smallFont() { return Font.font(FONT_FAMILY, 11); }
    public static Font blockTitleFont() { return Font.font(FONT_FAMILY, FontWeight.BOLD, 10); }
    public static Font blockValueFont() { return Font.font("System", FontWeight.BOLD, 18); }

    public static final String COMBOBOX_CSS =
        ".combo-box .list-cell { -fx-background-color: #1A1C24; -fx-text-fill: #E8EAF2; }" +
        ".combo-box .arrow-button { -fx-background-color: #1A1C24; -fx-border-color: transparent; }" +
        ".combo-box .arrow { -fx-background-color: #9BA0B5; }" +
        ".combo-box-popup .list-view { -fx-background-color: #1A1C24; -fx-border-color: #3A3D52; }" +
        ".combo-box-popup .list-cell { -fx-background-color: #1A1C24; -fx-text-fill: #E8EAF2; }" +
        ".combo-box-popup .list-cell:hover { -fx-background-color: #262837; }" +
        ".combo-box-popup .list-cell:selected { -fx-background-color: #30344A; }" +
        ".combo-box-base:focused { -fx-background-color: #1A1C24; -fx-border-color: #4C8DFF; }" +
        ".combo-box-base { -fx-background-color: #1A1C24; -fx-border-color: #3A3D52; }";

    public static void applyStylesheet(Scene scene) {
        scene.getRoot().setStyle(CSS_MAIN);
        try {
            String b64 = Base64.getEncoder().encodeToString(
                (TABLE_CSS + COMBOBOX_CSS).getBytes("UTF-8"));
            scene.getStylesheets().add("data:text/css;base64," + b64);
        } catch (Exception ignore) {}
    }
}