package kez.politempire.kezzOptimizer;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class Commands implements CommandExecutor {

    private final KezzOptimizer plugin;

    public Commands(KezzOptimizer plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("kezzoptimizer.use")) {
            sender.sendMessage("§cНет прав.");
            return true;
        }

        // Поддержка обоих вариантов команды
        if (args.length == 0 || args[0].equalsIgnoreCase("menu")) {
            if (sender instanceof Player) plugin.getGuiManager().openMainMenu((Player) sender);
            else sender.sendMessage("GUI только для игроков.");
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "reload":
                if (checkPerm(sender, "kezzoptimizer.reload")) {
                    plugin.getCfgManager().reload();
                    sender.sendMessage("§aКонфигурация перезагружена.");
                }
                break;
            case "optimize":
                if (checkPerm(sender, "kezzoptimizer.optimize")) {
                    plugin.getTpsManager().toggleForcedMode();
                }
                break;
            case "killmobs":
                if (checkPerm(sender, "kezzoptimizer.killmobs")) {
                    int n = plugin.getChunkManager().killAllMobs();
                    plugin.logAction(sender.getName() + " удалил " + n + " мобов.");
                    sender.sendMessage("§aУдалено " + n + " мобов.");
                }
                break;
            case "cleardrops":
                if (checkPerm(sender, "kezzoptimizer.cleardrops")) {
                    int n = plugin.getChunkManager().clearDrops();
                    plugin.logAction(sender.getName() + " удалил " + n + " предметов.");
                    sender.sendMessage("§aУдалено " + n + " предметов.");
                }
                break;
            case "chunkentity":
                if (checkPerm(sender, "kezzoptimizer.chunkentity") && sender instanceof Player) {
                    plugin.getChunkManager().openChunkGui((Player) sender, 0, false);
                }
                break;
            default:
                sender.sendMessage("§cИспользуйте /kezzoptimizer menu");
                break;
        }
        return true;
    }

    private boolean checkPerm(CommandSender sender, String perm) {
        if (!sender.hasPermission(perm)) {
            sender.sendMessage("§cНет прав: " + perm);
            return false;
        }
        return true;
    }
}