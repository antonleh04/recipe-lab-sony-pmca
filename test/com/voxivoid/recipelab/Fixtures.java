package com.voxivoid.recipelab;

import static com.voxivoid.recipelab.Params.*;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Shared test data: a factory-fresh camera as rows and as store bytes, and a fake store to write into. */
final class Fixtures {
    private Fixtures() {}

    /**
     * A recipe by name: one of the stand-ins below when there is one, else the table's. The stand-ins are recipes the
     * app no longer ships, kept because they exercise what the settings store can do (a Picture Effect and its option,
     * colour temperature, DRO levels, every style) and the tests of those paths were written against them.
     */
    static Recipes.Recipe recipe(String name) {
        for (Recipes.Recipe r : STAND_INS) if (r.name.equals(name)) return r;
        return Recipes.ALL[indexOf(name)];
    }

    private static final int G = 1, AUTO = 1, K = 14;
    static final Recipes.Recipe[] STAND_INS = {
        new Recipes.Recipe(G, "Sony FL (film-like)",               Recipes.NEUTRAL, -3, -1,  0, AUTO, 0,     1,  0),
        new Recipes.Recipe(G, "Sony SH (soft high-key)",           Recipes.LIGHT,   -2, -2,  0, AUTO, 0,     1,  0,  5,  3, 6),
        new Recipes.Recipe(G, "Provia",                            Recipes.STD,      1,  0,  0, AUTO, 0,     0,  0,  0,  0, 6),
        new Recipes.Recipe(G, "Velvia",                            Recipes.VIVID,    3,  2,  0, AUTO, 0,     0,  0),
        new Recipes.Recipe(G, "Eterna",                            Recipes.NEUTRAL, -3, -2, -1, AUTO, 0,     0,  0,  0, -1, 3),
        new Recipes.Recipe(G, "Acros +Ye (yellow filter)",         Recipes.MONO,     0,  1,  1, K,    4000,  0,  0),
        new Recipes.Recipe(G, "Acros +R (red filter)",             Recipes.MONO,     0,  0,  0, K,    2500,  0,  0,  7,  0, 6),
        new Recipes.Recipe(G, "Acros +G (green filter)",           Recipes.MONO,     0,  1,  1, K,    5600,  0,  4),
        new Recipes.Recipe(G, "Kodak Portra 400",                  Recipes.PORTRAIT,-1, -1,  0, AUTO, 0,     3,  1,  0,  2, 6),
        new Recipes.Recipe(G, "Kodak Gold 200",                    Recipes.STD,      2,  1,  0, AUTO, 0,     3,  1,  0,  1, 6),
        new Recipes.Recipe(G, "Kodak Vision3 500T (daylight)",     Recipes.NEUTRAL, -1,  0,  0, K,    3200,  0,  0,  0,  1, 3),
        new Recipes.Recipe(G, "Kodak Vision 200T (Asteroid City)", Recipes.NEUTRAL, -2, -3,  0, K,    5000,  2,  3,  0,  1, 3),
        new Recipes.Recipe(G, "Cinestill 50D (Blue Velvet)",       Recipes.STD,     -2, -1,  0, K,    5500, -1, -1),
        new Recipes.Recipe(G, "Cinestill 800T",                    Recipes.NEUTRAL,  0,  0,  0, K,    3200,  0, -1,  0,  1, 6),
        new Recipes.Recipe(G, "Rec709 Video (flat-ish)",           Recipes.NEUTRAL, -2, -2,  0, AUTO, 0,     0,  0,  0,  0, 5),
        new Recipes.Recipe(G, "GR Retro",                          Recipes.STD,     -3, -1,  0, AUTO, 0,     3, -1,  4,  0, 6),
    };

    static int indexOf(String name) {
        for (int i = 0; i < Recipes.ALL.length; i++) if (Recipes.ALL[i].name.equals(name)) return i;
        fail("no recipe named " + name);
        return -1;
    }

    /** the rows as the app reads them from a factory-fresh camera: Standard, AWB, 5500K on the dial, DRO auto, JPEG Fine */
    static int[] factoryRows() {
        int[] r = new int[N];
        r[R_STYLE] = Recipes.STD; r[R_WBMODE] = WB_AUTO; r[R_KELVIN] = 55; r[R_DRO] = Recipes.DRO_AUTO; r[R_QUAL] = Q_FINE;
        Params.putLook(null, r);                                   // no picture profile
        return r;
    }

    /** the same camera's settings store, byte by byte (values 0..255 as the store holds them) */
    static Map<Integer, Integer> factoryStore() {
        Map<Integer, Integer> s = new HashMap<Integer, Integer>();
        s.put(ID_STYLE, 1); s.put(ID_CON, 0); s.put(ID_SAT, 0); s.put(ID_SHARP, 0); s.put(ID_PP_NO, 0);
        s.put(ID_WB_MODE, WB_AUTO); s.put(ID_WB_TEMP, 55);
        s.put(ID_WB_AB, 0); s.put(ID_WB_GM, 0); s.put(ID_WB_AB_AWB, 0); s.put(ID_WB_GM_AWB, 0); s.put(ID_WB_AB_K, 0); s.put(ID_WB_GM_K, 0);
        s.put(ID_PE, 0); s.put(ID_EV, 0); s.put(ID_EV2, 0);
        s.put(ID_DRO, 1); s.put(ID_DRO_LVL, 1);
        s.put(ID_QFMT, 0); s.put(ID_QJPG, 1); s.put(ID_QFMT2, 0); s.put(ID_QJPG2, 1);
        return s;
    }

    /** what MainActivity.stageRecipe() leaves in edit: the recipe over the current rows, quality from the Factory base */
    static int[] staged(Recipes.Recipe r, int[] cur, int baseQuality) {
        int[] e = cur.clone();
        Params.stage(r, e);
        e[R_QUAL] = Params.recipeQuality(r, baseQuality);
        return e;
    }

    /** a byte as NativeBackup.readByte returns it: sign-extended; 0 for a slot the store has never seen */
    static int byteAt(Map<Integer, Integer> store, int id) {
        Integer v = store.get(id);
        return v == null ? 0 : (byte) (int) v;
    }

    /** what MainActivity.load() reads from this store -- keep in step with that method */
    static int[] load(Map<Integer, Integer> store) {
        int[] cur = new int[N];
        for (int i = 1; i < N; i++) {
            int id = ROW_ID[i];
            if (id == SUB_SLOT) { int sid = Recipes.subId(cur[R_PE]); cur[i] = sid == 0 ? 0 : byteAt(store, sid) & 0xff; continue; }
            if (id == QUALITY_SLOTS) { cur[i] = Params.qualityFromStore(byteAt(store, ID_QFMT) & 0xff, byteAt(store, ID_QJPG) & 0xff); continue; }
            if (id == ISP || id == NO_SLOT) continue;
            cur[i] = Params.fromStore(id, byteAt(store, id));
        }
        int[] kept = new int[N];                                   // the profile: what the app keeps, not the store
        Params.putLook(null, kept);
        for (int i = R_GAMMA; i <= R_SCURVE; i++) if (store.containsKey(lookKey(i))) kept[i] = store.get(lookKey(i));
        IspProfiles.Look l = Params.look(kept);
        Params.putLook(l == null ? null : l.normal(), cur);
        return cur;
    }

    /** the SUB byte MainActivity.storedSub() would read for the staged effect */
    static int storedSub(Map<Integer, Integer> store, int[] edit) {
        int sid = Recipes.subId(edit[R_PE]);
        return sid == 0 ? edit[R_SUB] : byteAt(store, sid) & 0xff;
    }

    /** performs the writes the way NativeBackup.writeByte does: one byte each */
    static void apply(Map<Integer, Integer> store, List<Write> writes) {
        for (Write w : writes) store.put(w.id, w.value & 0xff);
    }

    /** where the fake store keeps what MainActivity keeps in its preferences: the stored picture profile, row by row */
    static int lookKey(int row) { return -1000 - row; }

    /** a store that went in: the staged profile becomes the kept one (MainActivity.storeLook) */
    static void storeLook(Map<Integer, Integer> store, int[] edit) {
        for (int i = R_GAMMA; i <= R_SCURVE; i++) store.put(lookKey(i), edit[i]);
    }

    static Write w(int id, int value) { return new Write(id, value); }
}
