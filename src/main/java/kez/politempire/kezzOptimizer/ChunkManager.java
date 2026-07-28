package kez.politempire.kezzOptimizer;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.Chunk;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockFormEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.vehicle.VehicleCreateEvent;
import org.bukkit.event.vehicle.VehicleMoveEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

public class ChunkManager implements Listener {

    private final KezzOptimizer plugin;
    private final Map<String, Integer> defaultViewDistances = new HashMap<>();

    public ChunkManager(KezzOptimizer plugin) {
        this.plugin = plugin;
        for (World world : Bukkit.getWorlds()) {
            defaultViewDistances.put(world.getName(), world.getViewDistance());
        }
    }

    public void applyProfile(ConfigManager.OptimizationProfile profile) {
        for (World world : Bukkit.getWorlds()) {
            if (world.getViewDistance() != profile.getChunkRadius()) {
                world.setViewDistance(profile.getChunkRadius());
            }
            world.setGameRule(GameRule.RANDOM_TICK_SPEED, profile.getRandomTickSpeed());
        }
        if (profile.isUnloadMaxEntityChunks()) unloadHeaviestChunk();
    }

    public void restoreDefaults() {
        for (World world : Bukkit.getWorlds()) {
            world.setViewDistance(defaultViewDistances.getOrDefault(world.getName(), 10));
            world.setGameRule(GameRule.RANDOM_TICK_SPEED, 3);
        }
    }

    private void unloadHeaviestChunk() {
        Bukkit.getScheduler().runTask(plugin, () -> {
            Chunk maxC = null; int maxE = 0;
            for(World w : Bukkit.getWorlds()) for(Chunk c : w.getLoadedChunks()) {
                int count = c.getEntities().length;
                if(count > maxE) { maxE = count; maxC = c; }
            }
            if(maxC != null && maxE > 20) maxC.unload(true);
        });
    }

    public int clearDrops() {
        int count = 0;
        for (World w : Bukkit.getWorlds()) {
            for (Entity e : w.getEntities()) {
                if (e instanceof Item) { e.remove(); count++; }
            }
        }
        return count;
    }

    public void cleanSpecificChunk(ChunkData data) {
        World w = Bukkit.getWorld(data.world);
        if (w == null) return;
        Chunk c = w.getChunkAt(data.x, data.z);
        if (!c.isLoaded()) c.load();

        for (Entity e : c.getEntities()) {
            if (e instanceof Monster || e instanceof Animals || e instanceof Item) {
                if (e.getCustomName() == null && !(e instanceof Tameable && ((Tameable) e).isTamed())) {
                    e.remove();
                }
            }
        }
    }

    public int killAllMobs() {
        int count = 0;
        for (World w : Bukkit.getWorlds()) {
            for (Entity e : w.getEntities()) {
                if (e instanceof Monster || e instanceof Animals) {
                    if (e.getCustomName() != null) continue;
                    if (e instanceof Tameable && ((Tameable) e).isTamed()) continue;
                    if (e instanceof NPC) continue;
                    e.remove(); count++;
                }
            }
        }
        return count;
    }

    public void openChunkGui(Player player, int page, boolean isTiles) {
        player.sendMessage("§7Сканирование... Ждите.");
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            List<ChunkData> heavyChunks = new ArrayList<>();
            for (World w : Bukkit.getWorlds()) {
                for (Chunk c : w.getLoadedChunks()) {
                    int count = isTiles ? c.getEntities().length : c.getEntities().length;
                    if (count > 0) heavyChunks.add(new ChunkData(w.getName(), c.getX(), c.getZ(), count));
                }
            }
            heavyChunks.sort((a, b) -> Integer.compare(b.count, a.count));
            Bukkit.getScheduler().runTask(plugin, () -> openGuiSync(player, heavyChunks, page, isTiles));
        });
    }

    public void openGuiSync(Player player, List<ChunkData> chunks, int page, boolean isTiles) {
        ChunkGuiHolder holder = new ChunkGuiHolder(chunks, page, isTiles);
        Inventory inv = Bukkit.createInventory(holder, 54, isTiles ? "§8Тайлы (Стр. " + (page+1) + ")" : "§8Энтити (Стр. " + (page+1) + ")");

        int start = page * 45;
        int end = Math.min(start + 45, chunks.size());

        for (int i = start; i < end; i++) {
            ChunkData data = chunks.get(i);
            Material mat = data.count > (isTiles ? 64 : 50) ? Material.RED_CONCRETE : Material.YELLOW_CONCRETE;
            ItemStack item = new ItemStack(mat);
            ItemMeta meta = item.getItemMeta();
            meta.setDisplayName("§6Чанк: " + data.x + ", " + data.z);
            meta.setLore(Arrays.asList("§7Мир: §f" + data.world, "§7Кол-во: §e" + data.count, "§eЛКМ - ТП", "§cПКМ - Очистить"));
            item.setItemMeta(meta);
            inv.setItem(i - start, item);
        }

        if (page > 0) inv.setItem(45, createArrow("§a<- Назад"));
        if (chunks.size() > (page + 1) * 45) inv.setItem(53, createArrow("§aВперед ->"));
        player.openInventory(inv);
    }

    private ItemStack createArrow(String name) {
        ItemStack item = new ItemStack(Material.ARROW);
        ItemMeta m = item.getItemMeta();
        m.setDisplayName(name);
        item.setItemMeta(m);
        return item;
    }

    public void teleportToChunk(Player p, ChunkData data) {
        World w = Bukkit.getWorld(data.world);
        if (w != null) {
            Block top = w.getHighestBlockAt(data.x * 16 + 8, data.z * 16 + 8);
            p.teleport(top.getLocation().add(0, 1.5, 0));
            p.sendMessage("§aТП к чанку " + data.x + "," + data.z);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent e) {
        ConfigManager.OptimizationProfile profile = plugin.getTpsManager().getCurrentProfile();
        if (profile == null || e.getSpawnReason() == CreatureSpawnEvent.SpawnReason.CUSTOM) return;
        Map<EntityType, Integer> limits = profile.getMobLimits();
        if (limits.containsKey(e.getEntityType())) {
            long count = Arrays.stream(e.getLocation().getChunk().getEntities())
                    .filter(ent -> ent.getType() == e.getEntityType()).count();
            if (count >= limits.get(e.getEntityType())) e.setCancelled(true);
        }
    }

    @EventHandler
    public void onSnow(BlockFormEvent e) {
        ConfigManager.OptimizationProfile p = plugin.getTpsManager().getCurrentProfile();
        if (p != null && !p.isSnowGenerate() && (e.getNewState().getType() == Material.SNOW || e.getNewState().getType() == Material.ICE)) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onBoatPlace(VehicleCreateEvent e) {
        ConfigManager.OptimizationProfile p = plugin.getTpsManager().getCurrentProfile();
        if (p != null && !p.isBoatOnIce() && e.getVehicle() instanceof Boat && isIceBelow(e.getVehicle().getLocation())) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onBoatMove(VehicleMoveEvent e) {
        ConfigManager.OptimizationProfile p = plugin.getTpsManager().getCurrentProfile();
        if (p != null && !p.isBoatOnIce() && e.getVehicle() instanceof Boat && isIceBelow(e.getVehicle().getLocation())) {
            e.getVehicle().remove();
            e.getVehicle().getWorld().dropItemNaturally(e.getVehicle().getLocation(), new ItemStack(Material.OAK_BOAT));
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        if (plugin.isForcedMode()) plugin.getBossBar().addPlayer(e.getPlayer());
    }

    private boolean isIceBelow(Location loc) {
        Material m = loc.getBlock().getRelative(0, -1, 0).getType();
        return m == Material.ICE || m == Material.PACKED_ICE || m == Material.BLUE_ICE || m == Material.FROSTED_ICE;
    }

    public static class ChunkData {
        String world; int x, z, count;
        ChunkData(String w, int x, int z, int c) { this.world = w; this.x = x; this.z = z; this.count = c; }
    }

    public static class ChunkGuiHolder implements InventoryHolder {
        private final List<ChunkData> data;
        private final int page;
        private final boolean tiles;
        ChunkGuiHolder(List<ChunkData> d, int p, boolean t) { this.data = d; this.page = p; this.tiles = t; }
        @Override public Inventory getInventory() { return null; }
        public List<ChunkData> getData() { return data; }
        public int getPage() { return page; }
        public boolean isTiles() { return tiles; }
    }
}