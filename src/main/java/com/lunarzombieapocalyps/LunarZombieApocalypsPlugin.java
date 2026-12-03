package com.lunarzombieapocalyps;

import com.lunarzombieapocalyps.command.LunarZombieCommand;
import com.lunarzombieapocalyps.config.PluginConfig;
import com.lunarzombieapocalyps.runtime.ZombieApocalypseController;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Main Paper 1.21.11 plugin entrypoint for LunarZombieApocalyps.
 */
public final class LunarZombieApocalypsPlugin extends JavaPlugin {

    private PluginConfig pluginConfig;
    private ZombieApocalypseController controller;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.pluginConfig = PluginConfig.fromConfiguration(getConfig(), getLogger());
        this.controller = new ZombieApocalypseController(this, pluginConfig);
        this.controller.start();

        PluginCommand command = getCommand("lunarzombie");
        if (command != null) {
            LunarZombieCommand executor = new LunarZombieCommand(this);
            command.setExecutor(executor);
            command.setTabCompleter(executor);
        }

        getLogger().info("LunarZombieApocalyps enabled (target Paper 1.21.11, server " + getServer().getMinecraftVersion() + "): pursuitRange="
                + pluginConfig.getPursuitRange()
                + ", radius=" + pluginConfig.getInteractionRadius()
                + ", standardDigMaxY=" + pluginConfig.getStandardDigMaxY()
                + ", protectedBlocks=" + pluginConfig.getProtectedBlocks().size());
    }

    @Override
    public void onDisable() {
        if (controller != null) {
            controller.stop();
        }
        getLogger().info("LunarZombieApocalyps disabled and runtime state cleaned up.");
    }

    public void reloadPluginConfig() {
        reloadConfig();
        this.pluginConfig = PluginConfig.fromConfiguration(getConfig(), getLogger());
        if (controller != null) {
            controller.reload(pluginConfig);
        }
    }

    public PluginConfig getPluginConfig() {
        return pluginConfig;
    }

    public ZombieApocalypseController getController() {
        return controller;
    }
}
