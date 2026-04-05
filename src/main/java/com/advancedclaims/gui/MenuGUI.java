package com.advancedclaims.gui;

import com.advancedclaims.AdvancedClaims;
import com.advancedclaims.domain.ClaimData;
import com.advancedclaims.service.AdminService;
import com.advancedclaims.service.ClaimService;
import com.advancedclaims.service.EconomyService;
import com.advancedclaims.util.Messages;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitRunnable;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class MenuGUI implements Listener {
    private final AdvancedClaims plugin;
    private final ClaimService claims;
    private final EconomyService economy;
    private final AdminService adminService;
    private final Messages msg;
    private final Map<String, BukkitRunnable> activeParticleTasks = new HashMap<>();

    public MenuGUI(AdvancedClaims plugin, ClaimService claims, EconomyService economy, AdminService adminService, Messages msg) {
        this.plugin = plugin;
        this.claims = claims;
        this.economy = economy;
        this.adminService = adminService;
        this.msg = msg;
    }

    // === Open GUIs ===

    public void openMenu(Player player) {
        Inventory inv = Bukkit.createInventory(null, 9, msg.title("gui-title-main"));
        double balance = economy.getBalance(player.getUniqueId());
        inv.setItem(3, ItemBuilder.create(Material.PAPER, msg.styled("gui-balance", NamedTextColor.GOLD, balance)));
        inv.setItem(5, ItemBuilder.create(Material.GRASS_BLOCK, msg.styled("gui-my-claims", NamedTextColor.GREEN)));
        player.openInventory(inv);
    }

    public void openClaimsList(Player player) {
        List<ClaimData> playerClaims = claims.getPlayerClaims(player.getUniqueId().toString());
        Inventory inv = Bukkit.createInventory(null, ItemBuilder.inventorySize(playerClaims.size()), msg.title("gui-title-claims"));

        for (int i = 0; i < playerClaims.size() && i < 54; i++) {
            ClaimData c = playerClaims.get(i);
            List<Component> lore = buildClaimLore(c);
            inv.setItem(i, ItemBuilder.create(Material.MAP, msg.styled("gui-claim-name", NamedTextColor.AQUA, i + 1), lore));
        }
        player.openInventory(inv);
    }

    public void openAdminSettings(Player player) {
        Inventory inv = Bukkit.createInventory(null, 36, msg.title("gui-title-admin"));
        int maxX = plugin.getConfig().getInt("settings.max-claim-size-x", 100);
        int maxZ = plugin.getConfig().getInt("settings.max-claim-size-z", 100);

        inv.setItem(0, ItemBuilder.button(Material.RED_STAINED_GLASS_PANE, "-10", NamedTextColor.RED));
        inv.setItem(1, buildSettingItem(Material.RED_CONCRETE, msg.raw("gui-max-size-x"), maxX));
        inv.setItem(2, ItemBuilder.button(Material.LIME_STAINED_GLASS_PANE, "+10", NamedTextColor.GREEN));

        inv.setItem(5, ItemBuilder.button(Material.RED_STAINED_GLASS_PANE, "-10", NamedTextColor.RED));
        inv.setItem(6, buildSettingItem(Material.BLUE_CONCRETE, msg.raw("gui-max-size-z"), maxZ));
        inv.setItem(7, ItemBuilder.button(Material.LIME_STAINED_GLASS_PANE, "+10", NamedTextColor.GREEN));

        List<String> admins = adminService.getAdmins();
        for (int i = 0; i < admins.size() && i < 7; i++) {
            OfflinePlayer op = Bukkit.getOfflinePlayer(UUID.fromString(admins.get(i)));
            String name = op.getName() != null ? op.getName() : admins.get(i).substring(0, 8);
            inv.setItem(18 + i, ItemBuilder.create(Material.PLAYER_HEAD,
                    msg.styled("gui-claim-name", NamedTextColor.AQUA, name),
                    msg.styled("gui-click-remove", NamedTextColor.RED)));
            // Override display name to player name
            var item = inv.getItem(18 + i);
            var meta = item.getItemMeta();
            meta.displayName(Component.text(name, NamedTextColor.AQUA).decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false));
            item.setItemMeta(meta);
        }

        inv.setItem(26, ItemBuilder.button(Material.EMERALD, msg.raw("gui-add-admin"), NamedTextColor.GREEN));
        player.openInventory(inv);
    }

    private void openAddAdminMenu(Player player) {
        List<Player> online = new ArrayList<>(Bukkit.getOnlinePlayers());
        online.removeIf(p -> adminService.isAdmin(p.getUniqueId().toString()));

        Inventory inv = Bukkit.createInventory(null, ItemBuilder.inventorySize(online.size()), msg.title("gui-title-add-admin"));
        for (int i = 0; i < online.size() && i < 54; i++) {
            Player p = online.get(i);
            inv.setItem(i, ItemBuilder.create(Material.PLAYER_HEAD,
                    Component.text(p.getName(), NamedTextColor.GREEN).decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false),
                    Component.text(p.getUniqueId().toString(), NamedTextColor.GRAY).decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false)));
        }
        player.openInventory(inv);
    }

    // === Click Handlers ===

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        Component titleComp = event.getView().title();
        if (titleComp.equals(msg.title("gui-title-main"))) handleMainClick(event);
        else if (titleComp.equals(msg.title("gui-title-admin"))) handleAdminClick(event);
        else if (titleComp.equals(msg.title("gui-title-add-admin"))) handleAddAdminClick(event);
        else if (titleComp.equals(msg.title("gui-title-claims"))) handleClaimsClick(event);
    }

    private void handleMainClick(InventoryClickEvent event) {
        event.setCancelled(true);
        if (event.getCurrentItem() == null) return;
        if (event.getCurrentItem().getType() == Material.GRASS_BLOCK) {
            openClaimsList((Player) event.getWhoClicked());
        }
    }

    private void handleAdminClick(InventoryClickEvent event) {
        event.setCancelled(true);
        if (event.getCurrentItem() == null) return;
        Player player = (Player) event.getWhoClicked();
        int slot = event.getSlot();

        String key = null;
        int delta = 0;
        if (slot == 0) { key = "settings.max-claim-size-x"; delta = -10; }
        else if (slot == 2) { key = "settings.max-claim-size-x"; delta = 10; }
        else if (slot == 5) { key = "settings.max-claim-size-z"; delta = -10; }
        else if (slot == 7) { key = "settings.max-claim-size-z"; delta = 10; }

        if (key != null) {
            int newVal = Math.max(10, plugin.getConfig().getInt(key, 100) + delta);
            plugin.getConfig().set(key, newVal);
            plugin.saveConfig();
            openAdminSettings(player);
            return;
        }

        if (slot >= 18 && slot <= 24 && event.getCurrentItem().getType() == Material.PLAYER_HEAD) {
            List<String> admins = adminService.getAdmins();
            int index = slot - 18;
            if (index < admins.size()) {
                String removedUUID = admins.get(index);
                adminService.removeAdmin(removedUUID);
                OfflinePlayer removed = Bukkit.getOfflinePlayer(UUID.fromString(removedUUID));
                String name = removed.getName() != null ? removed.getName() : removedUUID.substring(0, 8);
                player.sendMessage(msg.get("gui-admin-removed", NamedTextColor.YELLOW, name));
                openAdminSettings(player);
            }
            return;
        }

        if (slot == 26 && event.getCurrentItem().getType() == Material.EMERALD) {
            openAddAdminMenu(player);
        }
    }

    private void handleAddAdminClick(InventoryClickEvent event) {
        event.setCancelled(true);
        if (event.getCurrentItem() == null || event.getCurrentItem().getType() != Material.PLAYER_HEAD) return;
        Player player = (Player) event.getWhoClicked();

        ItemMeta meta = event.getCurrentItem().getItemMeta();
        if (meta.lore() == null || meta.lore().isEmpty()) return;
        String targetUUID = ((net.kyori.adventure.text.TextComponent) meta.lore().get(0)).content();

        if (!adminService.isAdmin(targetUUID)) {
            adminService.addAdmin(targetUUID);
            String targetName = ((net.kyori.adventure.text.TextComponent) meta.displayName()).content();
            player.sendMessage(msg.get("gui-admin-added", NamedTextColor.GREEN, targetName));
        }
        openAdminSettings(player);
    }

    private void handleClaimsClick(InventoryClickEvent event) {
        event.setCancelled(true);
        if (event.getCurrentItem() == null || event.getCurrentItem().getType() != Material.MAP) return;
        Player player = (Player) event.getWhoClicked();

        List<ClaimData> playerClaims = claims.getPlayerClaims(player.getUniqueId().toString());
        int slot = event.getSlot();
        if (slot >= 0 && slot < playerClaims.size()) {
            ClaimData c = playerClaims.get(slot);
            int centerX = (c.minX() + c.maxX()) / 2;
            int centerZ = (c.minZ() + c.maxZ()) / 2;
            Location tp = player.getWorld().getHighestBlockAt(centerX, centerZ).getLocation().add(0.5, 1, 0.5);
            player.closeInventory();
            player.teleport(tp);
            player.sendMessage(msg.get("gui-teleported", NamedTextColor.GREEN, slot + 1));
            showClaimBorder(player, c);
        }
    }

    // === Particles ===

    public void toggleClaimBorder(Player player, int claimIndex) {
        List<ClaimData> playerClaims = claims.getPlayerClaims(player.getUniqueId().toString());

        if (claimIndex < 1 || claimIndex > playerClaims.size()) {
            player.sendMessage(msg.get("menu-show-not-found", NamedTextColor.RED, claimIndex));
            return;
        }

        String key = player.getUniqueId() + ":" + claimIndex;
        BukkitRunnable existing = activeParticleTasks.get(key);
        if (existing != null) {
            existing.cancel();
            activeParticleTasks.remove(key);
            player.sendMessage(msg.get("menu-show-off", NamedTextColor.YELLOW, claimIndex));
            return;
        }

        ClaimData c = playerClaims.get(claimIndex - 1);
        BukkitRunnable task = spawnBorderParticles(player, c, -1);
        activeParticleTasks.put(key, task);
        player.sendMessage(msg.get("menu-show-on", NamedTextColor.GREEN, claimIndex));
    }

    private void showClaimBorder(Player player, ClaimData c) {
        spawnBorderParticles(player, c, 100);
    }

    private BukkitRunnable spawnBorderParticles(Player player, ClaimData c, int maxTicks) {
        World world = player.getWorld();
        BukkitRunnable task = new BukkitRunnable() {
            int ticks = 0;
            @Override
            public void run() {
                if (!player.isOnline() || (maxTicks > 0 && ticks >= maxTicks)) { cancel(); return; }
                double y = c.maxY() + 1.0;
                double step = 0.5;
                for (double x = c.minX(); x <= c.maxX() + 1; x += step) {
                    player.spawnParticle(Particle.HAPPY_VILLAGER, new Location(world, x, y, c.minZ()), 1, 0, 0, 0, 0);
                    player.spawnParticle(Particle.HAPPY_VILLAGER, new Location(world, x, y, c.maxZ() + 1), 1, 0, 0, 0, 0);
                }
                for (double z = c.minZ(); z <= c.maxZ() + 1; z += step) {
                    player.spawnParticle(Particle.HAPPY_VILLAGER, new Location(world, c.minX(), y, z), 1, 0, 0, 0, 0);
                    player.spawnParticle(Particle.HAPPY_VILLAGER, new Location(world, c.maxX() + 1, y, z), 1, 0, 0, 0, 0);
                }
                for (double vy = y - 5; vy <= y; vy += step) {
                    player.spawnParticle(Particle.HAPPY_VILLAGER, new Location(world, c.minX(), vy, c.minZ()), 1, 0, 0, 0, 0);
                    player.spawnParticle(Particle.HAPPY_VILLAGER, new Location(world, c.maxX() + 1, vy, c.minZ()), 1, 0, 0, 0, 0);
                    player.spawnParticle(Particle.HAPPY_VILLAGER, new Location(world, c.minX(), vy, c.maxZ() + 1), 1, 0, 0, 0, 0);
                    player.spawnParticle(Particle.HAPPY_VILLAGER, new Location(world, c.maxX() + 1, vy, c.maxZ() + 1), 1, 0, 0, 0, 0);
                }
                ticks += 5;
            }
        };
        task.runTaskTimer(plugin, 0L, 5L);
        return task;
    }

    // === Helpers ===

    private List<Component> buildClaimLore(ClaimData c) {
        List<Component> lore = new ArrayList<>();
        lore.add(msg.styled("gui-claim-from", NamedTextColor.GRAY, c.minX(), c.minY(), c.minZ()));
        lore.add(msg.styled("gui-claim-to", NamedTextColor.GRAY, c.maxX(), c.maxY(), c.maxZ()));
        lore.add(msg.styled("gui-claim-area", NamedTextColor.DARK_GRAY, c.area()));
        lore.add(msg.styled("gui-claim-coop-count", NamedTextColor.DARK_GRAY, c.coopMembers().size()));
        if (c.expiresAt() > 0) {
            String dateStr = Messages.DATE_FMT.format(Instant.ofEpochMilli(c.expiresAt()));
            if (c.isExpired()) {
                lore.add(msg.styled("gui-claim-expired", NamedTextColor.RED));
            } else if (c.expiresAt() - System.currentTimeMillis() < 86400000L) {
                lore.add(msg.styled("gui-claim-expires-soon", NamedTextColor.YELLOW, dateStr));
            } else {
                lore.add(msg.styled("gui-claim-expires", NamedTextColor.GRAY, dateStr));
            }
        }
        lore.add(Component.empty());
        lore.add(msg.styled("gui-click-teleport", NamedTextColor.YELLOW));
        return lore;
    }

    private org.bukkit.inventory.ItemStack buildSettingItem(Material material, String name, int value) {
        return ItemBuilder.create(material,
                Component.text(name, NamedTextColor.WHITE).decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false),
                msg.styled("gui-value", NamedTextColor.GOLD, value));
    }
}
