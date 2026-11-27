package com.voxivoid.recipelab;

/**
 * The built-in looks: the camera's factory look, the film stocks (each a tone curve and colour matrix in the image
 * processor, {@link IspProfiles#FILMS}, on top of a plain Creative Style and a white balance shift), and the
 * picture profiles. Names follow the stocks; values are original.
 *
 * style   : Creative Style (stored enum verified on camera: 1 standard, 2 vivid, 3 neutral, 6 mono, 14 sepia; 13 is some style we have not identified, 4..12 still guessed from the runtime list order)
 * sat/con/sharp : Creative Style adjustments (-3..+3: the live preview takes more, but the store keeps only the menu range)
 * wbMode  : 0 = leave WB as is · 1 = auto · 14 = colour temperature (kelvin)
 * ab / gm : WB fine tune  amber(+)/blue(-)  green(+)/magenta(-)  (-7..+7)
 * pe      : Picture Effect (persistent; when on, Creative Style is ignored by the camera and RAW is disabled)
 * ev      : exposure bias in 1/3 EV steps (persistent)
 * dro     : DRO 0 off, 1..5, 6 auto (persistent)
 * sub     : effect sub-parameter — Soft High-key tint 0 blue / 1 pink / 2 green, Toy tone 0..4, Partial hue 0..3, Posterization 0 colour / 1 b&w
 */
public class Recipes {
    public static class Recipe {
        public final int group; public final String name; public final int style, sat, con, sharp, wbMode, kelvin, ab, gm, pe, ev, dro, sub;
        /** the picture profile the recipe applies on top ({@link IspProfiles}); null for a recipe without one */
        public final IspProfiles.Look look;
        Recipe(int group, String name, int style, int sat, int con, int sharp, int wbMode, int kelvin, int ab, int gm) {
            this(group, name, style, sat, con, sharp, wbMode, kelvin, ab, gm, 0, 0, DRO_AUTO);
        }
        Recipe(int group, String name, int style, int sat, int con, int sharp, int wbMode, int kelvin, int ab, int gm, int pe, int ev, int dro) {
            this(group, name, style, sat, con, sharp, wbMode, kelvin, ab, gm, pe, ev, dro, 0);
        }
        Recipe(int group, String name, int style, int sat, int con, int sharp, int wbMode, int kelvin, int ab, int gm, int pe, int ev, int dro, int sub) {
            this(group, name, style, sat, con, sharp, wbMode, kelvin, ab, gm, pe, ev, dro, sub, null);
        }
        Recipe(int group, String name, int style, int sat, int con, int sharp, int wbMode, int kelvin, int ab, int gm, int pe, int ev, int dro, int sub, IspProfiles.Look look) {
            this.sub = sub; this.look = look;
            this.group = group; this.name = name; this.style = style; this.sat = sat; this.con = con; this.sharp = sharp;
            this.wbMode = wbMode; this.kelvin = kelvin; this.ab = ab; this.gm = gm; this.pe = pe; this.ev = ev; this.dro = dro;
        }
        public boolean isEffect() { return pe != 0; }
        /** a recipe with a picture profile: it writes the image processor's curve and matrix as well as the settings store */
        public boolean hasProfile() { return look != null; }
        /** a recipe the user made, kept on the memory card ({@link CustomRecipes}), rather than one of the table below */
        public boolean isCustom() { return group == CUSTOM; }
        /** one-line summary for lists, in the display language: "Neutral  -4/-1  A1" */
        public String summary() {
            StringBuilder s = new StringBuilder();
            if (look != null) s.append(IspProfiles.curveLabel(look.curve)).append("  ");
            if (pe != 0) { s.append(peLabel(pe)); String sl = subLabel(pe, sub); if (sl != null) s.append(' ').append(sl); } else s.append(styleLabel(style)).append("  ").append(sat > 0 ? "+" : "").append(sat).append('/').append(con > 0 ? "+" : "").append(con);
            if (ev != 0) s.append("  ").append(evLabel(ev));
            if (dro != DRO_AUTO) s.append("  DRO ").append(droLabel(dro));
            if (wbMode == 14) s.append("  ").append(kelvin).append('K');
            if (ab != 0) s.append("  ").append(ab > 0 ? "A" + ab : "B" + (-ab));
            if (gm != 0) s.append("  ").append(gm > 0 ? "G" + gm : "M" + (-gm));
            return s.toString();
        }
    }

    public static final int STD = 1, VIVID = 2, NEUTRAL = 3, PORTRAIT = 4, LANDSCAPE = 5, MONO = 6, CLEAR = 7, DEEP = 8, LIGHT = 9, SUNSET = 10, NIGHT = 11, AUTUMN = 12, SEPIA = 14;
    /** index = stored enum; value = runtime color-mode name (API); null = an enum value the camera uses for something we have not identified */
    public static final String[] STYLE_NAMES = { null, "standard", "vivid", "neutral", "portrait", "landscape", "mono", "clear", "deep", "light", "sunset", "night", "red-leaves", null, "sepia" };
    public static final String[] STYLE_LABEL = { "?", "Standard", "Vivid", "Neutral", "Portrait", "Landscape", "B&W", "Clear", "Deep", "Light", "Sunset", "Night", "Autumn", "?", "Sepia" };

    private static final int AUTO = 1, K = 14;

    /** Picture Effect: stored byte = index in the runtime list (verified) */
    public static final String[] PE_KEYS = { "off", "toy-camera", "pop-color", "posterization", "retro-photo", "soft-high-key", "part-color", "rough-mono", "soft-focus", "hdr-art", "richtone-mono", "miniature", "illust", "watercolor" };
    public static final String[] PE_LABEL = { "off", "Toy", "Pop", "Poster", "Retro", "High-key", "Part col", "HC mono", "Soft foc", "HDR art", "Rich mono", "Miniature", "Illust", "Watercol" };
    public static final int PE_OFF = 0, PE_TOY = 1, PE_POP = 2, PE_RETRO = 4, PE_HIGHKEY = 5, PE_HCMONO = 7;
    /** a style whose runtime name we know — the others are enum values seen in the store but never identified */
    public static boolean styleKnown(int v) { return v >= 1 && v < STYLE_NAMES.length && STYLE_NAMES[v] != null; }
    /**
     * Chip / HUD labels in the display language, with a "?n" fallback for an unidentified or out-of-table stored value.
     * STYLE_LABEL and PE_LABEL are the English; a translation keys them by the runtime name (see {@link Lang}).
     */
    public static String styleLabel(int v) { return styleKnown(v) ? STYLE_LABEL[v] : "?" + v; }
    public static String peLabel(int v) { return v >= 0 && v < PE_LABEL.length ? PE_LABEL[v] : "?" + v; }
    /** effect sub-parameter (tint / tone / hue / mode): runtime key, stored slot, value names — index = stored byte */
    public static String subKey(int pe) { switch (pe) { case 5: return "pe-soft-high-key-effect"; case 1: return "pe-toy-camera-effect"; case 6: return "pe-part-color-effect"; case 3: return "pe-posterization-effect"; default: return null; } }
    public static int subId(int pe) { switch (pe) { case 5: return 0x010709d8; case 1: return 0x010706f3; case 6: return 0x010706ee; case 3: return 0x010706ef; default: return 0; } }
    public static String[] subValues(int pe) {
        switch (pe) {
            case 5: return new String[] { "blue", "pink", "green" };
            case 1: return new String[] { "normal", "cool", "warm", "green", "magenta" };
            case 6: return new String[] { "red", "green", "blue", "yellow" };
            case 3: return new String[] { "posterization-color", "posterization-bw" };
            default: return null;
        }
    }
    /**
     * The value the camera's runtime takes for an effect sub-parameter (the {@code pe-…-effect-values} list it reports):
     * the recipe's value, except B&W posterization, which recipe files spell {@code posterization-bw} and the camera
     * {@code posterization-mono}. The camera ignores a value not in its list, so before this B&W posterization shot in
     * colour. Null for an effect without a sub-parameter or an index out of range.
     */
    public static String subRuntime(int pe, int sub) {
        String[] v = subValues(pe);
        if (v == null || sub < 0 || sub >= v.length) return null;
        return v[sub].equals("posterization-bw") ? "posterization-mono" : v[sub];
    }
    public static String subLabel(int pe, int sub) {
        String[] v = subValues(pe);
        if (v == null) return null;
        return sub >= 0 && sub < v.length ? v[sub].replace("posterization-", "") : "?" + sub;
    }
    /** DRO: 0 off, 1..5 level, 6 auto */
    public static final int DRO_OFF = 0, DRO_AUTO = 6;
    public static String droLabel(int v) { return v == DRO_AUTO ? Lang.t("value_auto") : v == 0 ? Lang.t("value_off") : Lang.t("value_level", v); }
    /** exposure bias in 1/3 EV steps -> "+0.7" */
    public static String evLabel(int ev) {
        if (ev == 0) return "0";
        int a = Math.abs(ev); String frac = a % 3 == 0 ? ".0" : a % 3 == 1 ? ".3" : ".7";
        return (ev > 0 ? "+" : "-") + (a / 3) + frac;
    }

    // ---- groups (brands) — recipes below MUST be listed in group order
    public static final String[] GROUPS = { "Camera", "Color Film", "B&W Film", "Pic Profiles" };
    /** the group of a custom recipe: not a brand, so never an index into GROUPS */
    public static final int CUSTOM = -2;
    private static final int CAMERA = 0, COLOR = 1, BW = 2, PROFILES = 3;

    public static final Recipe[] ALL = {
        new Recipe(CAMERA, "FACTORY (ST)",       STD, 0, 0, 0, AUTO, 0, 0, 0),
        // ---- colour film: the stock's curve and colour; the white balance shift is its cast. DRO off: the curve is the curve
        //                   name               stock               style  wb    kelvin  A/B  G/M
        film(COLOR, "Portra 400",       "portra-400",       STD,   AUTO, 0,      2,   0),
        film(COLOR, "Gold 200",         "gold-200",         STD,   AUTO, 0,      3,   1),
        film(COLOR, "Ektar 100",        "ektar-100",        STD,   AUTO, 0,      0,   0),
        film(COLOR, "Cinestill 800T",   "cinestill-800t",   STD,   K,    3800,   0,  -1),   // tungsten film: cool in daylight, neutral under lamps
        film(COLOR, "Classic Chrome",   "classic-chrome",   STD,   AUTO, 0,      1,   0),
        film(COLOR, "Classic Neg",      "classic-negative", STD,   AUTO, 0,      0,   1),
        film(COLOR, "Velvia",           "velvia",           STD,   AUTO, 0,      0,  -1),
        film(COLOR, "Eterna",           "eterna",           STD,   AUTO, 0,      0,   0),
        // ---- black and white: B&W style as well, so the picture stays monochrome on a body that cannot run the profile
        film(BW,    "Tri-X 400",        "tri-x-400",        MONO,  AUTO, 0,      0,   0),
        film(BW,    "HP5",              "hp5",              MONO,  AUTO, 0,      0,   0),
        film(BW,    "Acros",            "acros",            MONO,  AUTO, 0,      0,   0),
        // ---- Pic Profiles: picture profiles (A6000 firmware 3.21): the published curves and gamuts, DRO off so nothing reshapes the curve
        profile("S-Log2",       IspProfiles.SLOG2,  IspProfiles.SGAMUT3),
        profile("S-Log3 Cine",  IspProfiles.SLOG3,  IspProfiles.SGAMUT3_CINE),
        profile("S-Log3",       IspProfiles.SLOG3,  IspProfiles.SGAMUT3),
        profile("ITU709",       IspProfiles.ITU709, IspProfiles.CAMERA),
        profile("HLG",          IspProfiles.HLG,    IspProfiles.BT2020),
        // Sony's own curves, read from the A6500's firmware (IspProfiles); the A6000 has no Movie/Still/Cinema colour
        // modes, so they take the camera's matrix
        profile("Movie",        IspProfiles.MOVIE,  IspProfiles.CAMERA),
        profile("Still",        IspProfiles.STILL,  IspProfiles.CAMERA),
        profile("Cine1",        IspProfiles.CINE1,  IspProfiles.CAMERA),
        profile("Cine2",        IspProfiles.CINE2,  IspProfiles.CAMERA),
        profile("Cine3",        IspProfiles.CINE3,  IspProfiles.CAMERA),
        profile("Cine4",        IspProfiles.CINE4,  IspProfiles.CAMERA),
        profile("ITU709(800%)", IspProfiles.ITU709_800, IspProfiles.CAMERA),
    };

    /** a film stock recipe: the stock's curve with its own colour, no adjustment, DRO off, sliders at 0 */
    private static Recipe film(int group, String name, String stock, int style, int wb, int kelvin, int ab, int gm) {
        int i = IspProfiles.indexOf(IspProfiles.CURVE_CODES, stock);
        if (!IspProfiles.isFilm(i)) throw new IllegalArgumentException("no film stock " + stock);
        return new Recipe(group, name, style, 0, 0, 0, wb, kelvin, ab, gm, 0, 0, DRO_OFF, 0, new IspProfiles.Look(i, IspProfiles.defaultGamut(i)));
    }

    /** a built-in picture profile recipe: Standard, auto white balance, DRO off, the curve and colour mode with no adjustment */
    private static Recipe profile(String name, int curve, int gamut) {
        return new Recipe(PROFILES, name, STD, 0, 0, 0, AUTO, 0, 0, 0, 0, 0, DRO_OFF, 0, new IspProfiles.Look(curve, gamut));
    }

    /**
     * The camera's factory look: the first recipe of the Sony group, a recipe like the others — users looked for it and
     * did not find it when it was hidden. Reset settings stores it too, and the sample run shoots it as the reference frame.
     */
    public static final int FACTORY = 0;
    /** how many recipes the wheel and the brand list walk: the whole table */
    public static final int LISTED = ALL.length;

    /** first recipe index of each group, and how many it lists */
    public static final int[] GROUP_START = new int[GROUPS.length];
    public static final int[] GROUP_COUNT = new int[GROUPS.length];
    static {
        for (int g = 0; g < GROUPS.length; g++) GROUP_START[g] = -1;
        for (int i = 0; i < ALL.length; i++) {
            int g = ALL[i].group;
            if (GROUP_START[g] < 0) GROUP_START[g] = i;
            GROUP_COUNT[g]++;
        }
    }

    // ---- navigation: every step wraps over the list, dir is +1 / -1
    /** the recipe after / before i over the whole list */
    public static int next(int i, int dir) { return (i + LISTED + dir) % LISTED; }
    /** the first recipe of the brand after / before i's */
    public static int nextGroupStart(int i, int dir) { return GROUP_START[(ALL[i].group + GROUPS.length + dir) % GROUPS.length]; }
    /** the recipe after / before i within its brand */
    public static int nextInGroup(int i, int dir) {
        int g = ALL[i].group, start = GROUP_START[g], n = GROUP_COUNT[g];
        return start + ((i - start + n + dir) % n);
    }

    /** where a recipe sits in the list, as the panel shows it: "12 / 77" */
    public static String position(int i) { return (i + 1) + " / " + LISTED; }

    // ---- names on screen: the display language's, where it has one. The canonical English above stays the identifier
    // that favorites, the sample manifest and the tests use, so a change of language never loses a mark.
    /** a recipe's name as the panel and the list show it; a custom recipe's is the user's own, never translated */
    public static String displayName(Recipe r) { return r.name; }
    /** the canonical name, shown small under a translated one; null when the display name is the canonical one */
    public static String originalName(Recipe r) { String d = displayName(r); return d.equals(r.name) ? null : r.name; }
    /** a brand as the list shows it, or "Custom" for a custom recipe */
    public static String groupLabel(int g) { return g == CUSTOM ? Lang.t("group_custom") : GROUPS[g]; }
}
