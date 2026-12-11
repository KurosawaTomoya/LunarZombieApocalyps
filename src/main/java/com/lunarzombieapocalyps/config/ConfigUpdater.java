package com.lunarzombieapocalyps.config;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Objects;

/** Adds missing bundled settings without overwriting explicit server settings. */
public final class ConfigUpdater {
    private ConfigUpdater() {
    }

    public static void update(JavaPlugin plugin) {
        Path configPath = plugin.getDataFolder().toPath().resolve("config.yml");
        try (InputStream resource = Objects.requireNonNull(plugin.getResource("config.yml"))) {
            YamlConfiguration defaults = YamlConfiguration.loadConfiguration(
                    new InputStreamReader(resource, StandardCharsets.UTF_8));
            // Load directly: JavaPlugin#getConfig includes defaults, hiding missing keys.
            YamlConfiguration current = new YamlConfiguration();
            current.load(configPath.toFile());
            int added = mergeMissing(current, defaults);
            if (added == 0) {
                return;
            }
            Path backup = Files.createTempFile(configPath.getParent(), "config-backup-", ".yml");
            Files.copy(configPath, backup, StandardCopyOption.REPLACE_EXISTING);
            Path temporary = Files.createTempFile(configPath.getParent(), "config-update-", ".yml");
            try {
                current.save(temporary.toFile());
                Files.move(temporary, configPath, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(temporary);
            }
            plugin.getLogger().info("Updated config.yml: added " + added
                    + " settings; backup: " + backup.getFileName());
        } catch (IOException | InvalidConfigurationException ex) {
            throw new IllegalStateException("Unable to update config.yml safely", ex);
        }
    }

    static int mergeMissing(YamlConfiguration current, YamlConfiguration defaults) {
        int added = 0;
        // Migrate before adding defaults so an existing pursuit.range keeps its value.
        if (current.isSet("pursuit.range")) {
            for (String key : new String[]{"pursuit.horizontal-range", "pursuit.vertical-range"}) {
                if (!current.isSet(key)) {
                    current.set(key, current.get("pursuit.range"));
                    added++;
                }
            }
        }
        for (String key : defaults.getKeys(true)) {
            if (defaults.isConfigurationSection(key) || current.isSet(key)) {
                continue;
            }
            // Do not replace an explicitly configured scalar/list parent with a section.
            boolean blocked = false;
            for (int dot = key.indexOf('.'); dot >= 0; dot = key.indexOf('.', dot + 1)) {
                String parent = key.substring(0, dot);
                if (current.isSet(parent) && !current.isConfigurationSection(parent)) {
                    blocked = true;
                    break;
                }
            }
            if (blocked) {
                continue;
            }
            current.set(key, defaults.get(key));
            current.setComments(key, defaults.getComments(key));
            current.setInlineComments(key, defaults.getInlineComments(key));
            added++;
        }
        return added;
    }
}
