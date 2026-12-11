package com.lunarzombieapocalyps.command;

import com.lunarzombieapocalyps.LunarZombieApocalypsPlugin;
import com.lunarzombieapocalyps.config.PluginConfig;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/**
 * Administrative command for inspecting status and reloading LunarZombieApocalyps safely.
 */
public final class LunarZombieCommand implements CommandExecutor, TabCompleter {

    private final LunarZombieApocalypsPlugin plugin;

    public LunarZombieCommand(LunarZombieApocalypsPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String label,
            @NotNull String[] args
    ) {
        if (!sender.hasPermission("lunarzombieapocalyps.admin")) {
            sender.sendMessage(Component.text("You do not have permission to use this command.", NamedTextColor.RED));
            return true;
        }

        if (args.length == 0) {
            sender.sendMessage(Component.text("Usage: /" + label + " <status|reload>", NamedTextColor.YELLOW));
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        if ("reload".equals(sub)) {
            plugin.reloadPluginConfig();
            sender.sendMessage(Component.text("[LunarZombieApocalyps] Configuration reloaded safely.", NamedTextColor.GREEN));
            return true;
        }

        if ("status".equals(sub)) {
            PluginConfig cfg = plugin.getPluginConfig();
            sender.sendMessage(Component.text("[LunarZombieApocalyps] Status:", NamedTextColor.GOLD));
            sender.sendMessage(Component.text("  enabled=" + cfg.isEnabled()
                    + ", pursuitHorizontalRange=" + cfg.getPursuitRange()
                    + ", pursuitVerticalRange=" + cfg.getPursuitVerticalRange()
                    + ", interactionRadius=" + cfg.getInteractionRadius()
                    + ", standardDigMaxY=" + cfg.getStandardDigMaxY(), NamedTextColor.GRAY));
            sender.sendMessage(Component.text("  protectedBlocks=" + cfg.getProtectedBlocks().size()
                    + ", protectContainers=" + cfg.isProtectInventoryContainers()
                    + ", protectInventoryVehicles=" + cfg.isProtectInventoryVehicles()
                    + ", trackedZombies=" + plugin.getController().getTrackedZombieCount(), NamedTextColor.GRAY));
            return true;
        }

        sender.sendMessage(Component.text("Unknown subcommand. Usage: /" + label + " <status|reload>", NamedTextColor.RED));
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String alias,
            @NotNull String[] args
    ) {
        if (args.length == 1 && sender.hasPermission("lunarzombieapocalyps.admin")) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            return List.of("status", "reload").stream()
                    .filter(opt -> opt.startsWith(prefix))
                    .toList();
        }
        return List.of();
    }
}
