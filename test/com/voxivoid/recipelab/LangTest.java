package com.voxivoid.recipelab;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** The text table: no key twice, every key the code asks for is there, and every key in it is asked for. */
class LangTest {
    private static Set<String> keys() {
        Set<String> k = new LinkedHashSet<String>();
        for (String[] kv : TextEn.TEXT) {
            assertEquals(2, kv.length, "a table row is {key, text}");
            assertTrue(k.add(kv[0]), "the table lists " + kv[0] + " twice");
        }
        return k;
    }

    @Test void everyKeyTheCodeAsksForIsInTheTable() throws Exception {
        File dir = new File("src/com/voxivoid/recipelab");
        assumeTrue(dir.isDirectory(), "run from the repository root to scan the sources");
        Set<String> en = keys(), asked = new HashSet<String>();
        Pattern key = Pattern.compile("\"([a-z][a-z0-9]*_[a-z0-9_]+)\"");
        for (File f : dir.listFiles()) {
            if (!f.getName().endsWith(".java") || f.getName().startsWith("Text")) continue;
            for (String line : Files.readAllLines(f.toPath(), StandardCharsets.UTF_8)) {
                if (!line.contains("Lang.t(")) continue;
                Matcher m = key.matcher(line);
                while (m.find()) { asked.add(m.group(1)); assertTrue(en.contains(m.group(1)), f.getName() + " asks for " + m.group(1)); }
            }
        }
        assertTrue(asked.size() > 100, "the scan found the keys (" + asked.size() + ")");
    }

    @Test void everyKeyInTheTableIsAskedFor() throws Exception {
        File dir = new File("src/com/voxivoid/recipelab");
        assumeTrue(dir.isDirectory(), "run from the repository root to scan the sources");
        StringBuilder src = new StringBuilder();
        for (File f : dir.listFiles()) if (f.getName().endsWith(".java") && !f.getName().startsWith("Text")) src.append(new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8));
        for (String k : keys()) assertTrue(src.indexOf("\"" + k + "\"") >= 0, k + " is in the table but nothing shows it");
    }

    @Test void textFillsItsPlaceholdersAndAMissingKeyShowsItself() {
        assertEquals("Picked — 3 values written", Lang.t("status_picked_many", 3));
        assertEquals("no_such_key", Lang.t("no_such_key"), "a missing key shows itself rather than crashing the camera app");
        assertTrue(Lang.has("dev_title"));
        assertFalse(Lang.has("no_such_key"));
    }
}
