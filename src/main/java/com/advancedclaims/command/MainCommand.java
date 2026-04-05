package com.advancedclaims.command;

import com.advancedclaims.AdvancedClaims;
import com.advancedclaims.domain.ClaimData;
import com.advancedclaims.gui.MenuGUI;
import com.advancedclaims.service.AdminService;
import com.advancedclaims.service.ClaimService;
import com.advancedclaims.service.EconomyService;
import com.advancedclaims.util.Messages;
import com.advancedclaims.util.SpatialUtil;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

public class MainCommand implements CommandExecutor {
    private final AdvancedClaims plugin;
    private final ClaimService claims;
    private final EconomyService economy;
    private final AdminService adminService;
    private final MenuGUI menuGUI;
    private final Messages msg;

    public MainCommand(AdvancedClaims plugin, ClaimService claims, EconomyService economy, AdminService adminService, MenuGUI menuGUI, Messages msg) {
        this.plugin = plugin;
        this.claims = claims;
        this.economy = economy;
        this.adminService = adminService;
        this.menuGUI = menuGUI;
        this.msg = msg;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) return true;

        if (args.length == 0) {
            menuGUI.openMenu(player);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "claim" -> handleClaim(player, subArgs(args));
            case "money" -> handleMoney(sender, subArgs(args));
            case "show" -> handleShow(player, subArgs(args));
            case "admin" -> handleAdmin(player, subArgs(args));
            case "help" -> showHelp(player);
            default -> player.sendMessage(msg.get("claim-usage", NamedTextColor.YELLOW));
        }
        return true;
    }

    private String[] subArgs(String[] args) {
        return args.length > 1 ? Arrays.copyOfRange(args, 1, args.length) : new String[0];
    }

    // ===================== /advcl claim ... =====================

    private void handleClaim(Player player, String[] args) {
        if (args.length == 0) {
            handleCreate(player);
            return;
        }
        switch (args[0].toLowerCase()) {
            case "expand" -> handleExpand(player, args);
            case "coop" -> handleCoop(player, args);
            case "extend" -> handleExtend(player, args);
            case "sethome" -> handleSetHome(player, args);
            case "tp" -> handleTeleport(player, args);
            case "flag" -> handleFlag(player, args);
            case "perm" -> handlePerm(player, args);
            default -> player.sendMessage(msg.get("claim-usage", NamedTextColor.YELLOW));
        }
    }

    private void handleCreate(Player player) {
        List<org.bukkit.Location> points = plugin.getSelections().get(player.getUniqueId());
        if (points == null || points.size() < 2) {
            player.sendMessage(msg.get("claim-select-two-points", NamedTextColor.RED));
            return;
        }

        double price = plugin.getClaimPrice();
        if (!economy.canAfford(player.getUniqueId(), price)) {
            player.sendMessage(msg.get("claim-no-money", NamedTextColor.RED, price));
            return;
        }

        int minX = Math.min(points.get(0).getBlockX(), points.get(1).getBlockX());
        int minY = Math.min(points.get(0).getBlockY(), points.get(1).getBlockY()) - 20;
        int minZ = Math.min(points.get(0).getBlockZ(), points.get(1).getBlockZ());
        int maxX = Math.max(points.get(0).getBlockX(), points.get(1).getBlockX());
        int maxY = Math.max(points.get(0).getBlockY(), points.get(1).getBlockY()) + 50;
        int maxZ = Math.max(points.get(0).getBlockZ(), points.get(1).getBlockZ());

        int sizeX = maxX - minX + 1, sizeZ = maxZ - minZ + 1;
        int limitX = plugin.getConfig().getInt("settings.max-claim-size-x", 100);
        int limitZ = plugin.getConfig().getInt("settings.max-claim-size-z", 100);
        if (sizeX > limitX || sizeZ > limitZ) {
            player.sendMessage(msg.get("claim-too-large", NamedTextColor.RED, limitX, limitZ, sizeX, sizeZ));
            return;
        }

        int durationDays = plugin.getConfig().getInt("settings.claim-duration-days", 30);
        long expiresAt = System.currentTimeMillis() + (durationDays * 86400000L);
        ClaimData newClaim = new ClaimData(UUID.randomUUID().toString(), player.getUniqueId().toString(),
                minX, minY, minZ, maxX, maxY, maxZ, expiresAt);

        claims.addClaim(newClaim);
        economy.deduct(player.getUniqueId(), price);
        player.sendMessage(msg.get("claim-bought", NamedTextColor.GREEN, Messages.DATE_FMT.format(Instant.ofEpochMilli(expiresAt))));
        points.clear();
    }

    private void handleExpand(Player player, String[] args) {
        // args: [expand, <nr>, <direction>, <blocks>] but "expand" already consumed, so args = [<nr>, <direction>, <blocks>]
        if (args.length < 3) { player.sendMessage(msg.get("expand-usage", NamedTextColor.YELLOW)); return; }

        int nr, blocks;
        try { nr = Integer.parseInt(args[0]); blocks = Integer.parseInt(args[2]); }
        catch (NumberFormatException e) { player.sendMessage(msg.get("expand-invalid-numbers", NamedTextColor.RED)); return; }
        if (blocks <= 0) { player.sendMessage(msg.get("expand-positive-blocks", NamedTextColor.RED)); return; }

        String direction = args[1].toLowerCase();
        if (!List.of("north", "south", "east", "west").contains(direction)) {
            player.sendMessage(msg.get("expand-invalid-direction", NamedTextColor.RED)); return;
        }

        ClaimData claim = getClaim(player, nr);
        if (claim == null) return;

        double cost = blocks * plugin.getConfig().getDouble("settings.expand-price-per-block", 10.0);
        if (!economy.canAfford(player.getUniqueId(), cost)) {
            player.sendMessage(msg.get("expand-no-money", NamedTextColor.RED, cost)); return;
        }

        int newMinX = claim.minX(), newMinZ = claim.minZ(), newMaxX = claim.maxX(), newMaxZ = claim.maxZ();
        switch (direction) {
            case "north" -> newMinZ -= blocks;
            case "south" -> newMaxZ += blocks;
            case "west" -> newMinX -= blocks;
            case "east" -> newMaxX += blocks;
        }

        int limitX = plugin.getConfig().getInt("settings.max-claim-size-x", 100);
        int limitZ = plugin.getConfig().getInt("settings.max-claim-size-z", 100);
        if (newMaxX - newMinX + 1 > limitX || newMaxZ - newMinZ + 1 > limitZ) {
            player.sendMessage(msg.get("expand-exceeds-limit", NamedTextColor.RED, limitX, limitZ)); return;
        }
        if (claims.hasCollision(claim, newMinX, claim.minY(), newMinZ, newMaxX, claim.maxY(), newMaxZ)) {
            player.sendMessage(msg.get("expand-collision", NamedTextColor.RED)); return;
        }

        claim.setMinX(newMinX); claim.setMinZ(newMinZ);
        claim.setMaxX(newMaxX); claim.setMaxZ(newMaxZ);
        claims.updateBounds(claim);
        economy.deduct(player.getUniqueId(), cost);
        player.sendMessage(msg.get("expand-success", NamedTextColor.GREEN, nr, blocks, direction, cost));
    }

    private void handleCoop(Player player, String[] args) {
        // args: [add/remove, <nr>, <player>]
        if (args.length < 3) { player.sendMessage(msg.get("coop-usage", NamedTextColor.YELLOW)); return; }

        String action = args[0].toLowerCase();
        if (!action.equals("add") && !action.equals("remove")) {
            player.sendMessage(msg.get("coop-usage", NamedTextColor.YELLOW)); return;
        }

        int nr;
        try { nr = Integer.parseInt(args[1]); }
        catch (NumberFormatException e) { player.sendMessage(msg.get("coop-claim-number-error", NamedTextColor.RED)); return; }

        ClaimData claim = getClaim(player, nr);
        if (claim == null) return;

        Player target = Bukkit.getPlayer(args[2]);
        if (target == null) { player.sendMessage(msg.get("player-not-online", NamedTextColor.RED)); return; }
        String targetUUID = target.getUniqueId().toString();

        if (action.equals("add")) {
            if (claim.isCoopMember(targetUUID)) { player.sendMessage(msg.get("coop-already-added", NamedTextColor.RED)); return; }
            claims.addCoopMember(claim, targetUUID);
            player.sendMessage(msg.get("coop-added", NamedTextColor.GREEN, target.getName(), nr));
            target.sendMessage(msg.get("coop-added-target", NamedTextColor.GREEN, player.getName()));
        } else {
            if (!claim.isCoopMember(targetUUID)) { player.sendMessage(msg.get("coop-not-member", NamedTextColor.RED)); return; }
            claims.removeCoopMember(claim, targetUUID);
            player.sendMessage(msg.get("coop-removed", NamedTextColor.GREEN, target.getName(), nr));
            target.sendMessage(msg.get("coop-removed-target", NamedTextColor.YELLOW, player.getName()));
        }
    }

    private void handleExtend(Player player, String[] args) {
        // args: [<nr>]
        if (args.length < 1) { player.sendMessage(msg.get("extend-usage", NamedTextColor.YELLOW)); return; }

        int nr;
        try { nr = Integer.parseInt(args[0]); }
        catch (NumberFormatException e) { player.sendMessage(msg.get("extend-number-error", NamedTextColor.RED)); return; }

        ClaimData claim = getClaim(player, nr);
        if (claim == null) return;

        double price = plugin.getConfig().getDouble("settings.extend-price", 200.0);
        if (!economy.canAfford(player.getUniqueId(), price)) {
            player.sendMessage(msg.get("extend-no-money", NamedTextColor.RED, price)); return;
        }

        long durationMillis = plugin.getConfig().getInt("settings.claim-duration-days", 30) * 86400000L;
        long base = claim.isExpired() ? System.currentTimeMillis() : claim.expiresAt();
        claim.setExpiresAt(base + durationMillis);
        claims.updateExpiration(claim);
        economy.deduct(player.getUniqueId(), price);
        player.sendMessage(msg.get("extend-success", NamedTextColor.GREEN, nr, Messages.DATE_FMT.format(Instant.ofEpochMilli(claim.expiresAt()))));
    }

    private void handleSetHome(Player player, String[] args) {
        // args: [<nr>]
        if (args.length < 1) { player.sendMessage(msg.get("sethome-usage", NamedTextColor.YELLOW)); return; }

        int nr;
        try { nr = Integer.parseInt(args[0]); }
        catch (NumberFormatException e) { player.sendMessage(msg.get("extend-number-error", NamedTextColor.RED)); return; }

        ClaimData claim = getClaim(player, nr);
        if (claim == null) return;

        if (!SpatialUtil.isInside(player.getLocation(), claim)) {
            player.sendMessage(msg.get("sethome-not-inside", NamedTextColor.RED));
            return;
        }

        claims.setSpawn(claim, player.getLocation().getX(), player.getLocation().getY(), player.getLocation().getZ(), player.getLocation().getYaw());
        player.sendMessage(msg.get("sethome-success", NamedTextColor.GREEN, nr));
    }

    // /advcl claim tp <nr>
    private void handleTeleport(Player player, String[] args) {
        if (args.length < 1) { player.sendMessage(msg.get("cmd-tp-usage", NamedTextColor.YELLOW)); return; }

        int nr;
        try { nr = Integer.parseInt(args[0]); }
        catch (NumberFormatException e) { player.sendMessage(msg.get("extend-number-error", NamedTextColor.RED)); return; }

        ClaimData claim = getClaim(player, nr);
        if (claim == null) return;

        if (!claim.hasSpawn()) { player.sendMessage(msg.get("teleport-no-spawn", NamedTextColor.RED)); return; }

        double tpPrice = plugin.getConfig().getDouble("settings.teleport-price", 50.0);
        int dailyLimit = plugin.getConfig().getInt("settings.teleport-daily-limit", 5);
        int usedToday = claims.getTeleportUsageToday(player.getUniqueId().toString());

        if (usedToday >= dailyLimit) { player.sendMessage(msg.get("teleport-daily-limit", NamedTextColor.RED, usedToday, dailyLimit)); return; }
        if (!economy.canAfford(player.getUniqueId(), tpPrice)) { player.sendMessage(msg.get("teleport-no-money", NamedTextColor.RED, tpPrice)); return; }

        economy.deduct(player.getUniqueId(), tpPrice);
        claims.recordTeleportUsage(player.getUniqueId().toString());
        player.teleport(new Location(player.getWorld(), claim.spawnX(), claim.spawnY(), claim.spawnZ(), claim.spawnYaw(), 0));
        player.sendMessage(msg.get("teleport-success", NamedTextColor.GREEN, tpPrice, usedToday + 1, dailyLimit));
    }

    // /advcl claim flag <nr> <flag>
    private void handleFlag(Player player, String[] args) {
        if (args.length < 2) { player.sendMessage(msg.get("cmd-flag-usage", NamedTextColor.YELLOW)); return; }

        int nr;
        try { nr = Integer.parseInt(args[0]); }
        catch (NumberFormatException e) { player.sendMessage(msg.get("extend-number-error", NamedTextColor.RED)); return; }

        ClaimData claim = getClaim(player, nr);
        if (claim == null) return;

        com.advancedclaims.domain.ClaimFlag flag;
        try { flag = com.advancedclaims.domain.ClaimFlag.valueOf(args[1].toUpperCase()); }
        catch (IllegalArgumentException e) {
            StringBuilder valid = new StringBuilder();
            for (com.advancedclaims.domain.ClaimFlag f : com.advancedclaims.domain.ClaimFlag.values()) {
                if (valid.length() > 0) valid.append(", ");
                valid.append(f.name().toLowerCase());
            }
            player.sendMessage(msg.get("cmd-flag-invalid", NamedTextColor.RED, valid.toString()));
            return;
        }

        claims.toggleFlag(claim, flag);
        boolean newValue = claim.getFlag(flag);
        player.sendMessage(msg.get("cmd-flag-toggled", newValue ? NamedTextColor.GREEN : NamedTextColor.RED, flag.displayName(), newValue ? msg.raw("gui-flag-enabled") : msg.raw("gui-flag-disabled")));
    }

    // /advcl claim perm <nr> <player> <permission>
    private void handlePerm(Player player, String[] args) {
        if (args.length < 3) { player.sendMessage(msg.get("cmd-perm-usage", NamedTextColor.YELLOW)); return; }

        int nr;
        try { nr = Integer.parseInt(args[0]); }
        catch (NumberFormatException e) { player.sendMessage(msg.get("extend-number-error", NamedTextColor.RED)); return; }

        ClaimData claim = getClaim(player, nr);
        if (claim == null) return;

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) { player.sendMessage(msg.get("player-not-online", NamedTextColor.RED)); return; }
        String targetUUID = target.getUniqueId().toString();

        if (!claim.isCoopMember(targetUUID)) { player.sendMessage(msg.get("coop-not-member", NamedTextColor.RED)); return; }

        com.advancedclaims.domain.MemberPermission perm;
        try { perm = com.advancedclaims.domain.MemberPermission.valueOf(args[2].toUpperCase()); }
        catch (IllegalArgumentException e) {
            StringBuilder valid = new StringBuilder();
            for (com.advancedclaims.domain.MemberPermission p : com.advancedclaims.domain.MemberPermission.values()) {
                if (valid.length() > 0) valid.append(", ");
                valid.append(p.name().toLowerCase());
            }
            player.sendMessage(msg.get("cmd-perm-invalid", NamedTextColor.RED, valid.toString()));
            return;
        }

        claims.toggleMemberPermission(claim, targetUUID, perm);
        boolean newValue = claim.hasMemberPermission(targetUUID, perm);
        player.sendMessage(msg.get("cmd-perm-toggled", newValue ? NamedTextColor.GREEN : NamedTextColor.RED, perm.displayName(), target.getName(), newValue ? msg.raw("gui-perm-granted") : msg.raw("gui-perm-denied")));
    }

    // ===================== /advcl money ... =====================

    private void handleMoney(CommandSender sender, String[] args) {
        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(msg.get("player-only", NamedTextColor.RED));
                return;
            }
            player.sendMessage(msg.get("money-balance", NamedTextColor.GOLD, economy.getBalance(player.getUniqueId())));
            return;
        }

        if (!sender.isOp()) {
            sender.sendMessage(msg.get("money-no-permission", NamedTextColor.RED));
            return;
        }

        if (args.length == 3 && args[0].equalsIgnoreCase("add")) {
            Player target = Bukkit.getPlayer(args[1]);
            if (target == null) { sender.sendMessage(msg.get("player-not-online", NamedTextColor.RED)); return; }
            try {
                double amount = Double.parseDouble(args[2]);
                economy.add(target.getUniqueId(), amount);
                sender.sendMessage(msg.get("money-added", NamedTextColor.GREEN, amount, target.getName()));
                target.sendMessage(msg.get("money-added-target", NamedTextColor.GREEN, amount));
            } catch (NumberFormatException e) { sender.sendMessage(msg.get("number-error", NamedTextColor.RED)); }
            return;
        }

        if (args.length == 3 && args[0].equalsIgnoreCase("set")) {
            Player target = Bukkit.getPlayer(args[1]);
            if (target == null) { sender.sendMessage(msg.get("player-not-online", NamedTextColor.RED)); return; }
            try {
                double amount = Double.parseDouble(args[2]);
                economy.set(target.getUniqueId(), amount);
                sender.sendMessage(msg.get("money-set", NamedTextColor.GREEN, target.getName(), amount));
                target.sendMessage(msg.get("money-set-target", NamedTextColor.GOLD, amount));
            } catch (NumberFormatException e) { sender.sendMessage(msg.get("number-error", NamedTextColor.RED)); }
            return;
        }

        sender.sendMessage(msg.get("money-usage", NamedTextColor.YELLOW));
    }

    // ===================== /advcl show <nr> =====================

    private void handleShow(Player player, String[] args) {
        if (args.length < 1) { player.sendMessage(msg.get("menu-show-usage", NamedTextColor.RED)); return; }
        try {
            menuGUI.toggleClaimBorder(player, Integer.parseInt(args[0]));
        } catch (NumberFormatException e) {
            player.sendMessage(msg.get("menu-show-usage", NamedTextColor.RED));
        }
    }

    // ===================== /advcl admin ... =====================

    public void handleAdmin(Player player, String[] args) {
        if (!adminService.isAdmin(player.getUniqueId().toString())) {
            player.sendMessage(msg.get("no-permission-admin", NamedTextColor.RED));
            return;
        }

        if (args.length == 0) { menuGUI.openAdminSettings(player); return; }

        String action = args[0].toLowerCase();

        if (action.equals("maxsize")) {
            if (args.length < 3) { player.sendMessage(msg.get("cmd-maxsize-usage", NamedTextColor.YELLOW)); return; }
            try {
                int x = Integer.parseInt(args[1]);
                int z = Integer.parseInt(args[2]);
                if (x < 10 || z < 10) { player.sendMessage(msg.get("cmd-maxsize-min", NamedTextColor.RED)); return; }
                plugin.getConfig().set("settings.max-claim-size-x", x);
                plugin.getConfig().set("settings.max-claim-size-z", z);
                plugin.saveConfig();
                player.sendMessage(msg.get("cmd-maxsize-set", NamedTextColor.GREEN, x, z));
            } catch (NumberFormatException e) { player.sendMessage(msg.get("number-error", NamedTextColor.RED)); }
            return;
        }

        if ((!action.equals("add") && !action.equals("remove")) || args.length < 2) {
            player.sendMessage(msg.get("admin-usage", NamedTextColor.YELLOW));
            return;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) { player.sendMessage(msg.get("player-not-online", NamedTextColor.RED)); return; }
        String targetUUID = target.getUniqueId().toString();

        if (action.equals("add")) {
            if (adminService.isAdmin(targetUUID)) { player.sendMessage(msg.get("admin-already", NamedTextColor.RED, target.getName())); return; }
            adminService.addAdmin(targetUUID);
            player.sendMessage(msg.get("gui-admin-added", NamedTextColor.GREEN, target.getName()));
        } else {
            if (!adminService.isAdmin(targetUUID)) { player.sendMessage(msg.get("admin-not-found", NamedTextColor.RED, target.getName())); return; }
            adminService.removeAdmin(targetUUID);
            player.sendMessage(msg.get("gui-admin-removed", NamedTextColor.YELLOW, target.getName()));
        }
    }

    // ===================== /advcl help =====================

    private void showHelp(Player player) {
        String[] keys = {"help-header", "help-claim", "help-expand", "help-coop", "help-extend",
                "help-sethome", "help-tp", "help-flag", "help-perm", "help-admin", "help-money", "help-advcl"};
        for (String key : keys) {
            player.sendMessage(msg.get(key, NamedTextColor.GOLD));
        }
    }

    // ===================== Helpers =====================

    private ClaimData getClaim(Player player, int nr) {
        ClaimData claim = claims.getPlayerClaim(player.getUniqueId().toString(), nr);
        if (claim == null) player.sendMessage(msg.get("claim-not-found", NamedTextColor.RED, nr));
        return claim;
    }
}
