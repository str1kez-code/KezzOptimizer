package kez.politempire.kezzOptimizer;

import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

public class TPSManager {

    private final KezzOptimizer plugin;
    private BukkitTask task;
    private ConfigManager.OptimizationProfile currentProfile = null;

    public TPSManager(KezzOptimizer plugin) {
        this.plugin = plugin;
    }

    private double getTPS() {
        try {
            // Используем встроенный метод для получения TPS в Paper
            return Bukkit.getTPS()[0];
        } catch (Exception e) {
            return 20.0;
        }
    }

    public double getCurrentTpsSafe() {
        return Math.min(20.0, getTPS());
    }

    public void startMonitoring() {
        this.task = new BukkitRunnable() {
            @Override
            public void run() {
                if (plugin.isForcedMode()) return;

                double currentTPS = getCurrentTpsSafe();
                ConfigManager.OptimizationProfile newProfile = plugin.getCfgManager().getProfileForTPS(currentTPS);

                if (newProfile != null) {
                    if (currentProfile == null || newProfile.getTpsLevel() != currentProfile.getTpsLevel()) {
                        currentProfile = newProfile;
                        applyOptimization(newProfile, currentTPS);
                    }
                } else {
                    if (currentProfile != null) {
                        currentProfile = null;
                        disableOptimization();
                    }
                }
            }
        }.runTaskTimer(plugin, 100L, 60L);
    }

    public void stopMonitoring() {
        if (task != null && !task.isCancelled()) task.cancel();
    }

    public void toggleForcedMode() {
        boolean newState = !plugin.isForcedMode();
        plugin.setForcedMode(newState);

        if (newState) {
            ConfigManager.OptimizationProfile maxProfile = plugin.getCfgManager().getMaxProfile();
            if (maxProfile != null) {
                currentProfile = maxProfile;
                plugin.logAction("ВКЛЮЧЕНА принудительная оптимизация (Профиль: " + maxProfile.getTpsLevel() + " TPS)");
                plugin.getChunkManager().applyProfile(maxProfile);
            } else {
                plugin.logAction("Ошибка: Нет профилей в конфиге.");
            }
        } else {
            plugin.logAction("Принудительная оптимизация ВЫКЛЮЧЕНА.");
            currentProfile = null;
            plugin.getChunkManager().restoreDefaults();
        }
    }

    private void applyOptimization(ConfigManager.OptimizationProfile profile, double tps) {
        plugin.logAction(String.format("TPS %.2f. Применен профиль: %d TPS", tps, profile.getTpsLevel()));
        plugin.getChunkManager().applyProfile(profile);
    }

    private void disableOptimization() {
        plugin.logAction("TPS стабилизировался. Оптимизация отключена.");
        plugin.getChunkManager().restoreDefaults();
    }

    public ConfigManager.OptimizationProfile getCurrentProfile() { return currentProfile; }
}