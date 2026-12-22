package com.himagar.ui;

import javax.swing.LookAndFeel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.FontUIResource;
import javax.swing.plaf.nimbus.NimbusLookAndFeel;
import com.himagar.i18n.Messages;

import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.Window;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Switches between light and dark themes.
 * Uses FlatLaf if its JAR is on the classpath (e.g. when run with Maven),
 * otherwise falls back to Java's built-in Nimbus, so the app also runs
 * as a single JAR with no extra libraries.
 */
final class ThemeManager {

    private static final String UI_FONT_FAMILY = chooseUiFontFamily();

    private ThemeManager() {
    }

    static void apply(boolean dark) {
        // Set defaultFont BEFORE loading FlatLaf so every component font supports both English and Bangla
        FontUIResource defaultFont = new FontUIResource(
                UI_FONT_FAMILY, Font.PLAIN, Messages.isBangla() ? 15 : 13);
        UIManager.put("defaultFont", defaultFont);

        if (!tryFlatLaf(dark)) {
            applyNimbus(dark);
        }
        // Keep LookAndFeel defaults in sync for Nimbus fallback and newly created components
        UIManager.getLookAndFeelDefaults().put("defaultFont", defaultFont);
        for (Window w : Window.getWindows()) {
            SwingUtilities.updateComponentTreeUI(w);
        }
    }

    /** Picks an installed font that can render both English and Bangla script cleanly. */
    private static String chooseUiFontFamily() {
        Set<String> available = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        String[] preferred = {
                "Nirmala UI",       // built into Windows 8/10/11
                "Noto Sans Bengali", // common on Linux
                "Kohinoor Bangla",   // built into macOS
                "Kalpurush",
                "Vrinda"
        };
        for (String name : preferred) {
            if (available.contains(name)) {
                return name;
            }
        }
        return Font.SANS_SERIF;
    }

    private static boolean tryFlatLaf(boolean dark) {
        try {
            String name = dark ? "com.formdev.flatlaf.FlatDarkLaf" : "com.formdev.flatlaf.FlatLightLaf";
            LookAndFeel laf = (LookAndFeel) Class.forName(name).getDeclaredConstructor().newInstance();
            UIManager.setLookAndFeel(laf);
            UIManager.put("Component.arc", 10);
            UIManager.put("Button.arc", 10);
            UIManager.put("TextComponent.arc", 8);
            return true;
        } catch (ReflectiveOperationException | ClassCastException | javax.swing.UnsupportedLookAndFeelException e) {
            return false;
        }
    }

    private static void applyNimbus(boolean dark) {
        if (dark) {
            put("control", 0x2B2D31);
            put("nimbusBase", 0x1E1F22);
            put("nimbusLightBackground", 0x313338);
            put("text", 0xE6E6E6);
            put("nimbusFocus", 0x4A90D9);
            put("nimbusSelectionBackground", 0x3D6FB0);
            put("nimbusSelectedText", 0xFFFFFF);
            put("nimbusDisabledText", 0x8A8A8A);
            put("info", 0x3A3C42);
            put("nimbusBlueGrey", 0x4A4D55);
            put("Table.alternateRowColor", 0x2F3136);
            put("Table.background", 0x313338);
        } else {
            put("control", 0xF2F4F7);
            put("nimbusBase", 0x33628C);
            put("nimbusLightBackground", 0xFFFFFF);
            put("text", 0x1F1F1F);
            put("nimbusFocus", 0x73A4D1);
            put("nimbusSelectionBackground", 0x39698A);
            put("nimbusSelectedText", 0xFFFFFF);
            put("nimbusDisabledText", 0x8E8F91);
            put("info", 0xF2F2BD);
            put("nimbusBlueGrey", 0xA9B0BE);
            put("Table.alternateRowColor", 0xF5F7FA);
            put("Table.background", 0xFFFFFF);
        }
        try {
            UIManager.setLookAndFeel(new NimbusLookAndFeel());
        } catch (javax.swing.UnsupportedLookAndFeelException e) {
            // keep whatever look and feel is active
        }
    }

    private static void put(String key, int rgb) {
        UIManager.put(key, new ColorUIResource(new Color(rgb)));
    }
}
