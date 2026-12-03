package com.lunarzombieapocalyps.config;

import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PluginConfigTest {

    @Test
    @DisplayName("Bundled config.yml loads cleanly with expected Paper 1.21.11 defaults")
    void bundledConfigYamlLoadsDefaults() {
        InputStream stream = getClass().getClassLoader().getResourceAsStream("config.yml");
        assertNotNull(stream, "config.yml resource must exist on classpath");
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));

        PluginConfig cfg = PluginConfig.fromConfiguration(yaml, Logger.getLogger("PluginConfigTest"));
        assertTrue(cfg.isEnabled());
        assertEquals(64.0, cfg.getPursuitRange());
        assertEquals(3.0, cfg.getInteractionRadius());
        assertEquals(60, cfg.getStandardDigMaxY());
        assertTrue(cfg.getTargetGameModes().contains(GameMode.SURVIVAL));
        assertTrue(cfg.getTargetGameModes().contains(GameMode.ADVENTURE));
        assertEquals(2, cfg.getTargetGameModes().size());
        assertTrue(cfg.isEnforceCoreProtectedBlocks());
        assertTrue(cfg.isProtectInventoryContainers());
        assertTrue(cfg.isProtectInventoryVehicles());
        assertTrue(cfg.isPreserveWaterloggedFluid());
        assertTrue(cfg.getProtectedBlocks().containsAll(PluginConfig.CORE_PROTECTED_BLOCKS));
        assertEquals(Material.COBBLESTONE, cfg.getVillagerPlaceMaterial());
    }

    @Test
    @DisplayName("Core protected blocks remain enforced even if omitted from custom config")
    void coreProtectedBlocksEnforcedWhenEnabled() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("safety.enforce-core-protected-blocks", true);
        yaml.set("safety.protected-blocks", java.util.List.of("OBSIDIAN"));
        yaml.set("interaction.villager-place-material", "BEDROCK");

        PluginConfig cfg = PluginConfig.fromConfiguration(yaml, Logger.getLogger("PluginConfigTest"));
        assertTrue(cfg.getProtectedBlocks().contains(Material.OBSIDIAN));
        assertTrue(cfg.getProtectedBlocks().containsAll(PluginConfig.CORE_PROTECTED_BLOCKS));
        // Invalid protected place material falls back safely to COBBLESTONE
        assertEquals(Material.COBBLESTONE, cfg.getVillagerPlaceMaterial());
    }

    @Test
    @DisplayName("Unknown future material names in config are ignored gracefully without crashing startup")
    void unknownMaterialNamesIgnoredSafely() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("safety.protected-blocks", java.util.List.of("OBSIDIAN", "FUTURE_NON_EXISTENT_BLOCK_XYZ"));
        yaml.set("interaction.villager-place-material", "FUTURE_NON_EXISTENT_BLOCK_XYZ");

        PluginConfig cfg = PluginConfig.fromConfiguration(yaml, Logger.getLogger("PluginConfigTest"));
        assertTrue(cfg.getProtectedBlocks().contains(Material.OBSIDIAN));
        assertEquals(Material.COBBLESTONE, cfg.getVillagerPlaceMaterial());
    }

    @Test
    @DisplayName("Bundled plugin.yml declares api-version 1.21.11")
    void bundledPluginYmlDeclaresTargetApiVersion() {
        InputStream stream = getClass().getClassLoader().getResourceAsStream("plugin.yml");
        assertNotNull(stream, "plugin.yml resource must exist on classpath");
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));
        assertEquals("1.21.11", yaml.getString("api-version"));
    }
}
