package com.advancedclaims.gui;

import com.advancedclaims.AdvancedClaims;
import com.advancedclaims.domain.ClaimData;
import com.advancedclaims.domain.ClaimFlag;
import com.advancedclaims.domain.MemberPermission;
import com.advancedclaims.service.AdminService;
import com.advancedclaims.service.ClaimService;
import com.advancedclaims.service.EconomyService;
import com.advancedclaims.util.Messages;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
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
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitRunnable;

import java.time.Instant;
import java.util.*;

public class MenuGUI implements Listener {
    private final AdvancedClaims plugin;
    private final ClaimService claims;
    private final EconomyService economy;
    private final AdminService adminService;
    private final Messages msg;
    private final Map<String, BukkitRunnable> activeParticleTasks = new HashMap<>();
    // Track which claim a player is viewing in sub-menus
    private final Map<UUID, ClaimData> viewingClaim = new HashMap<>();
    private final Map<UUID, String> viewingMember = new HashMap<>();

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
        inv.setItem(3, ItemBuilder.create(Material.PAPER, msg.styled("gui-balance", NamedTextColor.GOLD, economy.getBalance(player.getUniqueId()))));
        inv.setItem(5, ItemBuilder.create(Material.GRASS_BLOCK, msg.styled("gui-my-claims", NamedTextColor.GREEN)));
        player.openInventory(inv);
    }

    public void openClaimsList(Player player) {
        List<ClaimData> playerClaims = claims.getPlayerClaims(player.getUniqueId().toString());
        Inventory inv = Bukkit.createInventory(null, ItemBuilder.inventorySize(playerClaims.size()), msg.title("gui-title-claims"));
        for (int i = 0; i < playerClaims.size() && i < 54; i++) {
            inv.setItem(i, ItemBuilder.create(Material.MAP, msg.styled("gui-claim-name", NamedTextColor.AQUA, i + 1), buildClaimLore(playerClaims.get(i))));
        }
        player.openInventory(inv);
    }

    private void openClaimAction(Player player, ClaimData claim, int claimIndex) {
        viewingClaim.put(player.getUniqueId(), claim);
        Inventory inv = Bukkit.createInventory(null, 9, msg.title("gui-title-claim-action", claimIndex));
        inv.setItem(2, ItemBuilder.create(Material.ENDER_PEARL, msg.styled("gui-action-teleport", NamedTextColor.GREEN)));
        inv.setItem(4, ItemBuilder.create(Material.COMPARATOR, msg.styled("gui-action-settings", NamedTextColor.GOLD)));
        inv.setItem(6, ItemBuilder.create(Material.PLAYER_HEAD, msg.styled("gui-action-members", NamedTextColor.AQUA)));
        inv.setItem(0, ItemBuilder.create(Material.ARROW, msg.styled("gui-action-back", NamedTextColor.GRAY)));
        player.openInventory(inv);
    }

    private void openClaimSettings(Player player, ClaimData claim) {
        viewingClaim.put(player.getUniqueId(), claim);
        Inventory inv = Bukkit.createInventory(null, 27, msg.title("gui-title-claim-settings"));

        inv.setItem(0, ItemBuilder.create(Material.ARROW, msg.styled("gui-action-back", NamedTextColor.GRAY)));

        ClaimFlag[] flags = ClaimFlag.values();
        for (int i = 0; i < flags.length; i++) {
            ClaimFlag flag = flags[i];
            boolean enabled = claim.getFlag(flag);
            List<Component> lore = new ArrayList<>();
            lore.add(msg.styled(flagDescKey(flag), NamedTextColor.GRAY));
            lore.add(Component.empty());
            lore.add(enabled
                    ? msg.styled("gui-flag-enabled", NamedTextColor.GREEN)
                    : msg.styled("gui-flag-disabled", NamedTextColor.RED));
            lore.add(msg.styled("gui-flag-click-toggle", NamedTextColor.YELLOW));
            inv.setItem(9 + i, ItemBuilder.create(flag.icon(), msg.styled(flagNameKey(flag), enabled ? NamedTextColor.GREEN : NamedTextColor.RED), lore));
        }
        player.openInventory(inv);
    }

    private void openMembersList(Player player, ClaimData claim) {
        viewingClaim.put(player.getUniqueId(), claim);
        List<String> members = claim.coopMembers();
        Inventory inv = Bukkit.createInventory(null, ItemBuilder.inventorySize(members.size() + 1), msg.title("gui-title-members"));

        inv.setItem(0, ItemBuilder.create(Material.ARROW, msg.styled("gui-action-back", NamedTextColor.GRAY)));

        for (int i = 0; i < members.size() && i < 53; i++) {
            String uuid = members.get(i);
            OfflinePlayer op = Bukkit.getOfflinePlayer(UUID.fromString(uuid));
            String name = op.getName() != null ? op.getName() : uuid.substring(0, 8);
            List<Component> lore = new ArrayList<>();
            lore.add(msg.styled("gui-member-manage-perms", NamedTextColor.GRAY));
            inv.setItem(i + 1, buildPlayerHead(name, lore));
        }
        player.openInventory(inv);
    }

    private void openMemberPermissions(Player player, ClaimData claim, String memberUUID) {
        viewingClaim.put(player.getUniqueId(), claim);
        viewingMember.put(player.getUniqueId(), memberUUID);

        OfflinePlayer op = Bukkit.getOfflinePlayer(UUID.fromString(memberUUID));
        String name = op.getName() != null ? op.getName() : memberUUID.substring(0, 8);
        Inventory inv = Bukkit.createInventory(null, 27, msg.title("gui-title-manage-member", name));

        // Row 0: back + member head + remove
        inv.setItem(0, ItemBuilder.create(Material.ARROW, msg.styled("gui-action-back", NamedTextColor.GRAY)));
        inv.setItem(4, buildPlayerHead(name, List.of(msg.styled("gui-member-manage-perms", NamedTextColor.GRAY))));
        inv.setItem(8, ItemBuilder.create(Material.BARRIER,
                msg.styled("gui-remove-member", NamedTextColor.RED),
                msg.styled("gui-remove-member-desc", NamedTextColor.GRAY)));

        // Row 1: permission toggles
        MemberPermission[] perms = MemberPermission.values();
        for (int i = 0; i < perms.length; i++) {
            MemberPermission perm = perms[i];
            boolean granted = claim.hasMemberPermission(memberUUID, perm);
            List<Component> lore = new ArrayList<>();
            lore.add(msg.styled(permDescKey(perm), NamedTextColor.GRAY));
            lore.add(Component.empty());
            lore.add(granted
                    ? msg.styled("gui-perm-granted", NamedTextColor.GREEN)
                    : msg.styled("gui-perm-denied", NamedTextColor.RED));
            lore.add(msg.styled("gui-perm-click-toggle", NamedTextColor.YELLOW));
            inv.setItem(9 + i, ItemBuilder.create(perm.icon(), msg.styled(permNameKey(perm), granted ? NamedTextColor.GREEN : NamedTextColor.RED), lore));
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
            inv.setItem(18 + i, buildPlayerHead(name, List.of(msg.styled("gui-click-remove", NamedTextColor.RED))));
        }
        player.openInventory(inv);
    }

    // === Click Router ===

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        String title = titleString(event);
        if (title == null) return;

        if (title.equals(msg.raw("gui-title-main"))) handleMainClick(event);
        else if (title.equals(msg.raw("gui-title-admin"))) handleAdminClick(event);
        else if (title.equals(msg.raw("gui-title-claims"))) handleClaimsClick(event);
        else if (title.startsWith(msg.raw("gui-title-claim-action").replace("{0}", "").trim())) handleClaimActionClick(event);
        else if (title.equals(msg.raw("gui-title-claim-settings"))) handleClaimSettingsClick(event);
        else if (title.equals(msg.raw("gui-title-members"))) handleMembersClick(event);
        else if (title.startsWith(msg.raw("gui-title-manage-member").replace("{0}", "").trim())) handleMemberPermsClick(event);
    }

    private String titleString(InventoryClickEvent event) {
        Component titleComp = event.getView().title();
        if (titleComp instanceof net.kyori.adventure.text.TextComponent tc) return tc.content();
        return null;
    }

    // === Click Handlers ===

    private void handleMainClick(InventoryClickEvent event) {
        event.setCancelled(true);
        if (event.getCurrentItem() == null) return;
        if (event.getCurrentItem().getType() == Material.GRASS_BLOCK) openClaimsList((Player) event.getWhoClicked());
    }

    private void handleClaimsClick(InventoryClickEvent event) {
        event.setCancelled(true);
        if (event.getCurrentItem() == null || event.getCurrentItem().getType() != Material.MAP) return;
        Player player = (Player) event.getWhoClicked();
        List<ClaimData> playerClaims = claims.getPlayerClaims(player.getUniqueId().toString());
        int slot = event.getSlot();
        if (slot >= 0 && slot < playerClaims.size()) {
            openClaimAction(player, playerClaims.get(slot), slot + 1);
        }
    }

    private void handleClaimActionClick(InventoryClickEvent event) {
        event.setCancelled(true);
        if (event.getCurrentItem() == null) return;
        Player player = (Player) event.getWhoClicked();
        ClaimData claim = viewingClaim.get(player.getUniqueId());
        if (claim == null) return;

        switch (event.getCurrentItem().getType()) {
            case ENDER_PEARL -> {
                if (!claim.hasSpawn()) {
                    player.sendMessage(msg.get("teleport-no-spawn", NamedTextColor.RED));
                    return;
                }
                double tpPrice = plugin.getConfig().getDouble("settings.teleport-price", 50.0);
                int dailyLimit = plugin.getConfig().getInt("settings.teleport-daily-limit", 5);
                int usedToday = claims.getTeleportUsageToday(player.getUniqueId().toString());

                if (usedToday >= dailyLimit) {
                    player.sendMessage(msg.get("teleport-daily-limit", NamedTextColor.RED, usedToday, dailyLimit));
                    return;
                }
                if (!economy.canAfford(player.getUniqueId(), tpPrice)) {
                    player.sendMessage(msg.get("teleport-no-money", NamedTextColor.RED, tpPrice));
                    return;
                }

                economy.deduct(player.getUniqueId(), tpPrice);
                claims.recordTeleportUsage(player.getUniqueId().toString());
                Location tp = new Location(player.getWorld(), claim.spawnX(), claim.spawnY(), claim.spawnZ(), claim.spawnYaw(), 0);
                player.closeInventory();
                player.teleport(tp);
                player.sendMessage(msg.get("teleport-success", NamedTextColor.GREEN, tpPrice, usedToday + 1, dailyLimit));
                showClaimBorder(player, claim);
            }
            case COMPARATOR -> openClaimSettings(player, claim);
            case PLAYER_HEAD -> openMembersList(player, claim);
            case ARROW -> openClaimsList(player);
            default -> {}
        }
    }

    private void handleClaimSettingsClick(InventoryClickEvent event) {
        event.setCancelled(true);
        if (event.getCurrentItem() == null) return;
        Player player = (Player) event.getWhoClicked();
        ClaimData claim = viewingClaim.get(player.getUniqueId());
        if (claim == null) return;

        if (event.getCurrentItem().getType() == Material.ARROW) {
            openClaimsList(player);
            return;
        }

        int slot = event.getSlot();
        ClaimFlag[] flags = ClaimFlag.values();
        if (slot >= 9 && slot - 9 < flags.length) {
            claims.toggleFlag(claim, flags[slot - 9]);
            openClaimSettings(player, claim);
        }
    }

    private void handleMembersClick(InventoryClickEvent event) {
        event.setCancelled(true);
        if (event.getCurrentItem() == null) return;
        Player player = (Player) event.getWhoClicked();
        ClaimData claim = viewingClaim.get(player.getUniqueId());
        if (claim == null) return;

        if (event.getCurrentItem().getType() == Material.ARROW) {
            openClaimsList(player);
            return;
        }

        if (event.getCurrentItem().getType() == Material.PLAYER_HEAD && event.getSlot() > 0) {
            int index = event.getSlot() - 1;
            if (index < claim.coopMembers().size()) {
                openMemberPermissions(player, claim, claim.coopMembers().get(index));
            }
        }
    }

    private void handleMemberPermsClick(InventoryClickEvent event) {
        event.setCancelled(true);
        if (event.getCurrentItem() == null) return;
        Player player = (Player) event.getWhoClicked();
        ClaimData claim = viewingClaim.get(player.getUniqueId());
        String memberUUID = viewingMember.get(player.getUniqueId());
        if (claim == null || memberUUID == null) return;

        Material type = event.getCurrentItem().getType();
        int slot = event.getSlot();

        if (type == Material.ARROW) {
            openMembersList(player, claim);
            return;
        }

        if (type == Material.BARRIER) {
            claims.removeCoopMember(claim, memberUUID);
            openMembersList(player, claim);
            return;
        }

        MemberPermission[] perms = MemberPermission.values();
        if (slot >= 9 && slot - 9 < perms.length) {
            claims.toggleMemberPermission(claim, memberUUID, perms[slot - 9]);
            openMemberPermissions(player, claim, memberUUID);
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
        activeParticleTasks.put(key, spawnBorderParticles(player, c, -1));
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
                double step = 0.5;
                for (double x = c.minX(); x <= c.maxX() + 1; x += step) {
                    double y1 = world.getHighestBlockYAt((int) x, c.minZ()) + 1.0;
                    double y2 = world.getHighestBlockYAt((int) x, c.maxZ()) + 1.0;
                    player.spawnParticle(Particle.HAPPY_VILLAGER, new Location(world, x, y1, c.minZ()), 1, 0, 0, 0, 0);
                    player.spawnParticle(Particle.HAPPY_VILLAGER, new Location(world, x, y2, c.maxZ() + 1), 1, 0, 0, 0, 0);
                }
                for (double z = c.minZ(); z <= c.maxZ() + 1; z += step) {
                    double y1 = world.getHighestBlockYAt(c.minX(), (int) z) + 1.0;
                    double y2 = world.getHighestBlockYAt(c.maxX(), (int) z) + 1.0;
                    player.spawnParticle(Particle.HAPPY_VILLAGER, new Location(world, c.minX(), y1, z), 1, 0, 0, 0, 0);
                    player.spawnParticle(Particle.HAPPY_VILLAGER, new Location(world, c.maxX() + 1, y2, z), 1, 0, 0, 0, 0);
                }
                for (int i = 0; i < 4; i++) {
                    int cx = (i < 2) ? c.minX() : c.maxX() + 1;
                    int cz = (i % 2 == 0) ? c.minZ() : c.maxZ() + 1;
                    double groundY = world.getHighestBlockYAt(cx, cz) + 1.0;
                    for (double vy = groundY; vy <= groundY + 5; vy += step)
                        player.spawnParticle(Particle.HAPPY_VILLAGER, new Location(world, cx, vy, cz), 1, 0, 0, 0, 0);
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
            if (c.isExpired()) lore.add(msg.styled("gui-claim-expired", NamedTextColor.RED));
            else if (c.expiresAt() - System.currentTimeMillis() < 86400000L) lore.add(msg.styled("gui-claim-expires-soon", NamedTextColor.YELLOW, dateStr));
            else lore.add(msg.styled("gui-claim-expires", NamedTextColor.GRAY, dateStr));
        }
        return lore;
    }

    private ItemStack buildSettingItem(Material material, String name, int value) {
        return ItemBuilder.create(material,
                Component.text(name, NamedTextColor.WHITE).decoration(TextDecoration.ITALIC, false),
                msg.styled("gui-value", NamedTextColor.GOLD, value));
    }

    private ItemStack buildPlayerHead(String name, List<Component> lore) {
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        ItemMeta meta = head.getItemMeta();
        meta.displayName(Component.text(name, NamedTextColor.AQUA).decoration(TextDecoration.ITALIC, false));
        meta.lore(lore);
        head.setItemMeta(meta);
        return head;
    }

    private String flagNameKey(ClaimFlag flag) {
        return switch (flag) {
            case PVP -> "gui-flag-pvp";
            case TNT_DAMAGE -> "gui-flag-tnt";
            case CREEPER_DAMAGE -> "gui-flag-creeper";
            case MOB_COMBAT -> "gui-flag-mob-combat";
            case ANIMAL_SPAWNING -> "gui-flag-animal-spawning";
            case VILLAGER_TRADING -> "gui-flag-villager-trading";
            case MONSTER_SPAWNING -> "gui-flag-monster-spawning";
        };
    }

    private String flagDescKey(ClaimFlag flag) {
        return flagNameKey(flag) + "-desc";
    }

    private String permNameKey(MemberPermission perm) {
        return switch (perm) {
            case BLOCK_PERMISSIONS -> "gui-perm-block";
            case ENTITY_INTERACTIONS -> "gui-perm-entity";
            case CONTAINER_ACCESS -> "gui-perm-container";
            case DOOR_ACCESS -> "gui-perm-door";
            case WORKSTATION_USAGE -> "gui-perm-workstation";
            case REDSTONE_USAGE -> "gui-perm-redstone";
            case LIQUID_MANAGEMENT -> "gui-perm-liquid";
            case INTERACTION_RIGHTS -> "gui-perm-interaction";
        };
    }

    private String permDescKey(MemberPermission perm) {
        return permNameKey(perm) + "-desc";
    }
}
