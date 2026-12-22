package com.himagar.i18n;

import java.util.Locale;
import java.util.MissingResourceException;
import java.util.ResourceBundle;
import java.util.prefs.Preferences;

/**
 * All text shown on screen, in English or Bangla.
 *
 * INTERNATIONALIZATION (i18n): the words live in .properties files
 * (messages.properties = English, messages_bn.properties = Bangla), and
 * ResourceBundle picks the right file for the current Locale.
 * UTILITY CLASS: private constructor + only static members, like java.lang.Math.
 */
public final class Messages {

    public static final Locale ENGLISH = Locale.ENGLISH;
    public static final Locale BANGLA = Locale.forLanguageTag("bn");

    private static final String BUNDLE = "com.himagar.i18n.messages";
    private static final String PREF_KEY = "language";

    private static Locale locale = loadSavedLocale();
    private static ResourceBundle bundle = load(locale);

    private Messages() {
        // no objects: use Messages.get(...)
    }

    /** Text for a key, e.g. get("form.store") -> "Store Crop Lot". */
    public static String get(String key) {
        try {
            return bundle.getString(key);
        } catch (MissingResourceException e) {
            return key; // show the key instead of crashing
        }
    }

    /** VARARGS: text with values filled in, e.g. get("form.nextId", "B-101"). */
    public static String get(String key, Object... args) {
        return String.format(Locale.US, get(key), args);
    }

    public static Locale getLocale() {
        return locale;
    }

    public static boolean isBangla() {
        return BANGLA.getLanguage().equals(locale.getLanguage());
    }

    /** Switches language and remembers the choice for next time. */
    public static void setLocale(Locale newLocale) {
        locale = newLocale;
        bundle = load(newLocale);
        try {
            Preferences.userNodeForPackage(Messages.class).put(PREF_KEY, newLocale.toLanguageTag());
        } catch (RuntimeException ignored) {
            // preferences not available: the choice just is not remembered
        }
    }

    public static void toggle() {
        setLocale(isBangla() ? ENGLISH : BANGLA);
    }

    private static Locale loadSavedLocale() {
        try {
            String tag = Preferences.userNodeForPackage(Messages.class).get(PREF_KEY, "en");
            return "bn".equals(tag) ? BANGLA : ENGLISH;
        } catch (RuntimeException e) {
            return ENGLISH;
        }
    }

    private static ResourceBundle load(Locale l) {
        // no fallback to the computer's own language: English file is the base
        return ResourceBundle.getBundle(BUNDLE, l,
                ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES));
    }
}
