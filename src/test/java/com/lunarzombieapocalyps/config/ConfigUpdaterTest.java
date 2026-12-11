package com.lunarzombieapocalyps.config;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ConfigUpdaterTest {
    @Test
    void mergesMissingSettingsPreservingCustomValuesAndComments() throws Exception {
        var current = new YamlConfiguration();
        current.loadFromString("# custom comment\npursuit:\n  range: 120.0\n  horizontal-range: 96.0\nallowed-worlds: []\ncustom-key: keep\n");
        var defaults = new YamlConfiguration();
        defaults.loadFromString("pursuit:\n  horizontal-range: 64.0\n  vertical-range: 64.0\n  # speed comment\n  move-speed: 1.05\nallowed-worlds: [world]\n");
        assertEquals(2, ConfigUpdater.mergeMissing(current, defaults));
        assertEquals(96.0, current.getDouble("pursuit.horizontal-range"));
        assertEquals(120.0, current.getDouble("pursuit.vertical-range"));
        assertEquals(List.of(), current.getStringList("allowed-worlds"));
        assertEquals("keep", current.getString("custom-key"));
        assertTrue(current.saveToString().contains("custom comment"));
        assertTrue(current.saveToString().contains("speed comment"));
        assertEquals(0, ConfigUpdater.mergeMissing(current, defaults));
    }

    @Test
    void respectsExplicitParentAndIgnoresAttachedDefaults() throws Exception {
        var current = new YamlConfiguration();
        current.loadFromString("pursuit: disabled\n");
        var defaults = new YamlConfiguration();
        defaults.set("pursuit.horizontal-range", 64.0);
        defaults.set("enabled", true);
        current.setDefaults(defaults);
        assertEquals(1, ConfigUpdater.mergeMissing(current, defaults));
        assertEquals("disabled", current.getString("pursuit"));
        assertTrue(current.isSet("enabled"));
    }
}
