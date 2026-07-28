package kez.politempire.kezzOptimizer;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.EntityType;

import java.util.*;

public class ConfigManager {

    private final KezzOptimizer plugin;
    private final TreeMap<Integer, OptimizationProfile> profiles = new TreeMap<>();

    public ConfigManager(KezzOptimizer plugin) {
        this.plugin = plugin;
        loadConfig();
    }

    public void reload() {
        plugin.reloadConfig();
        loadConfig();
    }

    private void loadConfig() {
        profiles.clear();
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("tpslevels");
        if (section == null) return;

        for (String key : section.getKeys(false)) {
            try {
                int tpsLevel = Integer.parseInt(key);
                ConfigurationSection levelSec = section.getConfigurationSection(key);
                if (levelSec == null) continue;

                OptimizationProfile profile = new OptimizationProfile(tpsLevel);

                List<String> mobs = levelSec.getStringList("mobs");
                for (String entry : mobs) {
                    String[] parts = entry.split(":");
                    if (parts.length == 2) {
                        try {
                            EntityType type = EntityType.valueOf(parts[0].toUpperCase());
                            int limit = Integer.parseInt(parts[1]);
                            profile.addMobLimit(type, limit);
                        } catch (IllegalArgumentException e) {
                            plugin.getLogger().warning("Неизвестный моб: " + parts[0]);
                        }
                    }
                }

                profile.setSnowGenerate(levelSec.getBoolean("snowgenerate", false));
                profile.setRandomTickSpeed(levelSec.getInt("randomtickspeed", 3));
                profile.setBoatOnIce(levelSec.getBoolean("boatonice", false));
                profile.setChunkRadius(levelSec.getInt("chunkradius", 5));
                profile.setUnloadMaxEntityChunks(levelSec.getBoolean("unloadmaxentitychunks", false));

                profiles.put(tpsLevel, profile);

            } catch (NumberFormatException e) {
                plugin.getLogger().warning("Ошибка конфигурации TPS: " + key);
            }
        }
    }

    public OptimizationProfile getProfileForTPS(double currentTPS) {
        for (Map.Entry<Integer, OptimizationProfile> entry : profiles.entrySet()) {
            if (currentTPS <= entry.getKey()) {
                return entry.getValue();
            }
        }
        return null;
    }

    public OptimizationProfile getMaxProfile() {
        if (profiles.isEmpty()) return null;
        return profiles.firstEntry().getValue();
    }

    public static class OptimizationProfile {
        private final int tpsLevel;
        private final Map<EntityType, Integer> mobLimits = new EnumMap<>(EntityType.class);
        private boolean snowGenerate;
        private int randomTickSpeed;
        private boolean boatOnIce;
        private int chunkRadius;
        private boolean unloadMaxEntityChunks;

        public OptimizationProfile(int tpsLevel) { this.tpsLevel = tpsLevel; }
        public void addMobLimit(EntityType type, int limit) { mobLimits.put(type, limit); }

        public Map<EntityType, Integer> getMobLimits() { return mobLimits; }
        public boolean isSnowGenerate() { return snowGenerate; }
        public void setSnowGenerate(boolean v) { this.snowGenerate = v; }
        public int getRandomTickSpeed() { return randomTickSpeed; }
        public void setRandomTickSpeed(int v) { this.randomTickSpeed = v; }
        public boolean isBoatOnIce() { return boatOnIce; }
        public void setBoatOnIce(boolean v) { this.boatOnIce = v; }
        public int getChunkRadius() { return chunkRadius; }
        public void setChunkRadius(int v) { this.chunkRadius = v; }
        public boolean isUnloadMaxEntityChunks() { return unloadMaxEntityChunks; }
        public void setUnloadMaxEntityChunks(boolean v) { this.unloadMaxEntityChunks = v; }
        public int getTpsLevel() { return tpsLevel; }
    }
}