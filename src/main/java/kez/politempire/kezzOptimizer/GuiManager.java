package kez.politempire.kezzOptimizer;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;

public class GuiManager implements Listener {

    private final KezzOptimizer plugin;

    public GuiManager(KezzOptimizer plugin) {
        this.plugin = plugin;
    }

    public void openMainMenu(Player player) {
        Inventory inv = Bukkit.createInventory(new MainMenuHolder(), 27, "§8KezzOptimizer: Панель");

        inv.setItem(11, createItem(Material.CREEPER_HEAD, "§c§lОчистка мобов", "§7Удалить всех враждебных мобов", "§eНажмите для очистки"));
        inv.setItem(12, createItem(Material.HOPPER, "§6§lЧанки (Энтити)", "§7Поиск чанков с мобами", "§eЛКМ - Сканировать"));
        inv.setItem(13, createItem(Material.COMPARATOR, "§b§lСтатистика", "§7RAM, TPS, Чанки", "§eНажмите для просмотра"));
        inv.setItem(14, createItem(Material.FURNACE, "§6§lЧанки (Тайлы)", "§7Поиск механизмов", "§eЛКМ - Сканировать"));
        inv.setItem(15, createItem(Material.FEATHER, "§f§lУдалить дроп", "§7Удалить предметы на земле", "§eНажмите для очистки"));

        boolean active = plugin.isForcedMode();
        inv.setItem(22, createItem(active ? Material.LIME_DYE : Material.GRAY_DYE,
                active ? "§a§lОптимизация: ВКЛ" : "§7§lОптимизация: АВТО",
                "§7Нажмите для переключения",
                "§8TPS: " + String.format("%.2f", plugin.getTpsManager().getCurrentTpsSafe())));

        fillBorders(inv);
        player.openInventory(inv);
    }

    public void openStatsMenu(Player player) {
        Inventory inv = Bukkit.createInventory(null, 9, "§8Статистика сервера");

        long maxMemory = Runtime.getRuntime().maxMemory() / 1024 / 1024;
        long allocatedMemory = Runtime.getRuntime().totalMemory() / 1024 / 1024;
        long usedMemory = allocatedMemory - (Runtime.getRuntime().freeMemory() / 1024 / 1024);

        int totalChunks = 0;
        int totalEntities = 0;
        for (World w : Bukkit.getWorlds()) {
            totalChunks += w.getLoadedChunks().length;
            totalEntities += w.getEntities().size();
        }

        inv.setItem(2, createItem(Material.REDSTONE_BLOCK, "§cRAM Usage",
                "§7Исп: §f" + usedMemory + " MB", "§7Всего: §f" + allocatedMemory + " MB"));
        inv.setItem(4, createItem(Material.CLOCK, "§eTPS",
                "§7Текущий: §a" + String.format("%.2f", plugin.getTpsManager().getCurrentTpsSafe())));
        inv.setItem(6, createItem(Material.GRASS_BLOCK, "§aWorld Stats",
                "§7Чанков: §f" + totalChunks, "§7Энтити: §f" + totalEntities));
        inv.setItem(8, createItem(Material.ARROW, "§cНазад", "§7В меню"));

        player.openInventory(inv);
    }

    private ItemStack createItem(Material mat, String name, String... lore) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            meta.setLore(Arrays.asList(lore));
            item.setItemMeta(meta);
        }
        return item;
    }

    private void fillBorders(Inventory inv) {
        ItemStack glass = createItem(Material.BLACK_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < inv.getSize(); i++) {
            if (inv.getItem(i) == null) inv.setItem(i, glass);
        }
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (e.getClickedInventory() == null) return;
        Player p = (Player) e.getWhoClicked();

        if (e.getInventory().getHolder() instanceof MainMenuHolder) {
            e.setCancelled(true);
            switch (e.getSlot()) {
                case 11: p.closeInventory(); p.performCommand("kezzoptimizer killmobs"); break;
                case 12: p.closeInventory(); plugin.getChunkManager().openChunkGui(p, 0, false); break;
                case 13: openStatsMenu(p); break;
                case 14: p.closeInventory(); plugin.getChunkManager().openChunkGui(p, 0, true); break;
                case 15: p.closeInventory(); p.performCommand("kezzoptimizer cleardrops"); break;
                case 22: p.performCommand("kezzoptimizer optimize"); openMainMenu(p); break;
            }
        }
        else if (e.getView().getTitle().equals("§8Статистика сервера")) {
            e.setCancelled(true);
            if (e.getSlot() == 8) openMainMenu(p);
        }
        else if (e.getInventory().getHolder() instanceof ChunkManager.ChunkGuiHolder) {
            e.setCancelled(true);
            ChunkManager.ChunkGuiHolder holder = (ChunkManager.ChunkGuiHolder) e.getInventory().getHolder();

            if (e.getCurrentItem() != null && e.getCurrentItem().getType() == Material.ARROW) {
                if (e.getSlot() == 45 && holder.getPage() > 0)
                    plugin.getChunkManager().openGuiSync(p, holder.getData(), holder.getPage() - 1, holder.isTiles());
                if (e.getSlot() == 53)
                    plugin.getChunkManager().openGuiSync(p, holder.getData(), holder.getPage() + 1, holder.isTiles());
                return;
            }

            if (e.getCurrentItem() != null && e.getCurrentItem().getType().toString().contains("CONCRETE")) {
                int index = e.getSlot() + (holder.getPage() * 45);
                if (index < holder.getData().size()) {
                    ChunkManager.ChunkData data = holder.getData().get(index);
                    if (e.getClick().isLeftClick()) {
                        plugin.getChunkManager().teleportToChunk(p, data);
                    } else if (e.getClick().isRightClick()) {
                        plugin.getChunkManager().cleanSpecificChunk(data);
                        p.sendMessage("§a[KezzOptimizer] §fЧанк очищен!");
                        p.closeInventory();
                    }
                }
            }
        }
    }

    public static class MainMenuHolder implements InventoryHolder {
        @Override public Inventory getInventory() { return null; }
    }
}