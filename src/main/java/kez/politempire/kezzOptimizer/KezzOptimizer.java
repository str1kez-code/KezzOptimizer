package kez.politempire.kezzOptimizer;

import org.bukkit.Bukkit;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.plugin.java.JavaPlugin;

public class KezzOptimizer extends JavaPlugin {

    private static KezzOptimizer instance;
    private ConfigManager configManager;
    private ChunkManager chunkManager;
    private TPSManager tpsManager;
    private GuiManager guiManager;
    private Commands commands;

    private BossBar optimizationBossBar;
    private boolean isForcedMode = false;

    // ПУБЛИЧНЫЙ конструктор - исправление ошибки
    public KezzOptimizer() {
        super();
    }

    @Override
    public void onEnable() {
        instance = this;
        long start = System.currentTimeMillis();

        // Проверяем наличие config.yml в JAR
        if (getResource("config.yml") == null) {
            getLogger().severe("config.yml не найден в JAR файле!");
            getLogger().severe("Проверьте структуру проекта!");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        // Создаем папку плагина если её нет
        getDataFolder().mkdirs();

        // Сохраняем конфиг если его нет
        saveDefaultConfig();

        this.configManager = new ConfigManager(this);
        this.chunkManager = new ChunkManager(this);
        this.tpsManager = new TPSManager(this);
        this.guiManager = new GuiManager(this);
        this.commands = new Commands(this);

        getCommand("kezzoptimizer").setExecutor(commands);
        getCommand("ko").setExecutor(commands);
        getServer().getPluginManager().registerEvents(chunkManager, this);
        getServer().getPluginManager().registerEvents(guiManager, this);

        this.optimizationBossBar = Bukkit.createBossBar("§c§lРежим экономии сервера", BarColor.RED, BarStyle.SOLID);

        this.tpsManager.startMonitoring();

        logConsole("§aKezzOptimizer v" + getDescription().getVersion() + " загружен за " + (System.currentTimeMillis() - start) + "мс.");
    }

    @Override
    public void onDisable() {
        if (tpsManager != null) tpsManager.stopMonitoring();
        if (optimizationBossBar != null) optimizationBossBar.removeAll();
        if (chunkManager != null) chunkManager.restoreDefaults();

        HandlerList.unregisterAll(this);
        logConsole("§cKezzOptimizer выключен.");
    }

    public static KezzOptimizer getInstance() { return instance; }
    public ConfigManager getCfgManager() { return configManager; }
    public ChunkManager getChunkManager() { return chunkManager; }
    public TPSManager getTpsManager() { return tpsManager; }
    public GuiManager getGuiManager() { return guiManager; }
    public BossBar getBossBar() { return optimizationBossBar; }

    public boolean isForcedMode() { return isForcedMode; }

    public void setForcedMode(boolean forcedMode) {
        this.isForcedMode = forcedMode;
        if (forcedMode) {
            Bukkit.getOnlinePlayers().forEach(optimizationBossBar::addPlayer);
        } else {
            optimizationBossBar.removeAll();
        }
    }

    public void logAction(String message) {
        String formatted = "§8[§6KezzOptimizer§8] §f" + message;
        Bukkit.getConsoleSender().sendMessage(formatted);
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.isOp() || p.hasPermission("kezzoptimizer.use")) {
                p.sendMessage(formatted);
            }
        }
    }

    private void logConsole(String msg) {
        Bukkit.getConsoleSender().sendMessage("§8[§6KezzOptimizer§8] " + msg);
    }
}