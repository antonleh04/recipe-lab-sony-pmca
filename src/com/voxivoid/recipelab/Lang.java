package com.voxivoid.recipelab;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * The text of every message, label and legend on screen, from one key → text table ({@link TextEn}). Recipe, brand,
 * style, effect and quality names are not in it: their English lives in {@link Recipes} and {@link Params}.
 *
 * No android.* import may appear in this class (tools/test.sh).
 */
final class Lang {
    private Lang() {}

    private static final Map<String, String> TEXT = new HashMap<String, String>();
    static {
        for (String[] kv : TextEn.TEXT) TEXT.put(kv[0], kv[1]);
    }

    /**
     * The text of {@code key}, with {@code args} put into its {@code %1$s}-style placeholders. A missing key comes back
     * as itself, so it shows on screen instead of crashing the camera app (LangTest checks that none is missing).
     */
    static String t(String key, Object... args) {
        String s = TEXT.get(key);
        if (s == null) return key;
        return args.length == 0 ? s : String.format(Locale.US, s, args);   // Locale.US: digits stay ASCII whatever the camera's locale
    }

    /** whether the table holds a key */
    static boolean has(String key) { return TEXT.containsKey(key); }
}
