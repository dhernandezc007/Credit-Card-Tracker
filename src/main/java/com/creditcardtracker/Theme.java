package com.creditcardtracker;

import java.util.List;
import java.util.prefs.Preferences;

import javafx.scene.Parent;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;

/** Shared look: stylesheet, light/dark mode, and per-card colors. */
final class Theme {

    private static final Preferences PREFS = Preferences.userNodeForPackage(Theme.class);
    private static final String DARK_KEY = "darkMode";
    private static final String STYLESHEET = Theme.class.getResource("styles.css").toExternalForm();

    /** Gradient pairs used for the card preview and list avatars. */
    private static final List<String[]> PALETTE = List.of(
            new String[] {"#6366f1", "#8b5cf6"},
            new String[] {"#0ea5e9", "#2563eb"},
            new String[] {"#10b981", "#0d9488"},
            new String[] {"#f59e0b", "#ef4444"},
            new String[] {"#ec4899", "#8b5cf6"},
            new String[] {"#14b8a6", "#3b82f6"},
            new String[] {"#f97316", "#db2777"},
            new String[] {"#64748b", "#1e293b"});

    private static boolean dark = PREFS.getBoolean(DARK_KEY, false);

    private Theme() {
    }

    static boolean isDark() {
        return dark;
    }

    static void setDark(boolean value) {
        dark = value;
        PREFS.putBoolean(DARK_KEY, value);
    }

    /** Adds the stylesheet and theme classes to a root node. */
    static void apply(Parent root) {
        if (!root.getStylesheets().contains(STYLESHEET)) {
            root.getStylesheets().add(STYLESHEET);
        }
        if (!root.getStyleClass().contains("app")) {
            root.getStyleClass().add("app");
        }
        root.getStyleClass().remove("dark");
        if (dark) {
            root.getStyleClass().add("dark");
        }
    }

    static void apply(Dialog<?> dialog) {
        DialogPane pane = dialog.getDialogPane();
        apply(pane);
    }

    static String[] colorsFor(String name) {
        return PALETTE.get(Math.floorMod(name.toLowerCase().hashCode(), PALETTE.size()));
    }

    static String gradientFor(String name) {
        String[] c = colorsFor(name);
        return "-fx-background-color: linear-gradient(to bottom right, " + c[0] + ", " + c[1] + ");";
    }

    static String initials(String name) {
        String[] words = name.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String w : words) {
            if (!w.isEmpty() && Character.isLetterOrDigit(w.charAt(0))) {
                sb.append(Character.toUpperCase(w.charAt(0)));
            }
            if (sb.length() == 2) {
                break;
            }
        }
        return sb.length() == 0 ? "?" : sb.toString();
    }
}
