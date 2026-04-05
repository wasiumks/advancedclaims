package com.advancedclaims.command;

import com.advancedclaims.AdvancedClaims;
import com.advancedclaims.domain.ClaimData;
import com.advancedclaims.gui.MenuGUI;
import com.advancedclaims.service.AdminService;
import com.advancedclaims.service.ClaimService;
import com.advancedclaims.service.EconomyService;
import com.advancedclaims.util.Messages;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class ClaimCommand implements CommandExecutor {
    private final AdvancedClaims plugin;
    private final ClaimService claims;
    private final EconomyService economy;
    private final AdminService adminService;
    private final MenuGUI menuGUI;
    private final Messages msg;

    public ClaimCommand(AdvancedClaims plugin, ClaimService claims, EconomyService economy, AdminService adminService, MenuGUI menuGUI, Messages msg) {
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

        if (args.length == 0) return handleCreate(player);

        switch (args[0].toLowerCase()) {
            case "expand" -> handleExpand(player, args);
            case "coop" -> handleCoop(player, args);
            case "extend" -> handleExtend(player, args);
            case "admin" -> {
                if (!adminService.isAdmin(player.getUniqueId().toString())) {
                    player.sendMessage(msg.get("no-permission-admin", NamedTextColor.RED));
                } else {
                    menuGUI.openAdminSettings(player);
                }
            }
            default -> player.sendMessage(msg.get("claim-usage", NamedTextColor.YELLOW));
        }
        return true;
    }

    private boolean handleCreate(Player player) {
        List<org.bukkit.Location> points = plugin.getSelections().get(player.getUniqueId());
        if (points == null || points.size() < 2) {
            player.sendMessage(msg.get("claim-select-two-points", NamedTextColor.RED));
            return true;
        }

        double price = plugin.getClaimPrice();
        if (!economy.canAfford(player.getUniqueId(), price)) {
            player.sendMessage(msg.get("claim-no-money", NamedTextColor.RED, price));
            return true;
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
            return true;
        }

        int durationDays = plugin.getConfig().getInt("settings.claim-duration-days", 30);
        long expiresAt = System.currentTimeMillis() + (durationDays * 86400000L);
        ClaimData newClaim = new ClaimData(UUID.randomUUID().toString(), player.getUniqueId().toString(),
                minX, minY, minZ, maxX, maxY, maxZ, expiresAt);

        claims.addClaim(newClaim);
        economy.deduct(player.getUniqueId(), price);

        player.sendMessage(msg.get("claim-bought", NamedTextColor.GREEN, Messages.DATE_FMT.format(Instant.ofEpochMilli(expiresAt))));
        points.clear();
        return true;
    }

    private void handleExpand(Player player, String[] args) {
        if (args.length < 4) { player.sendMessage(msg.get("expand-usage", NamedTextColor.YELLOW)); return; }

        int nr, blocks;
        try { nr = Integer.parseInt(args[1]); blocks = Integer.parseInt(args[3]); }
        catch (NumberFormatException e) { player.sendMessage(msg.get("expand-invalid-numbers", NamedTextColor.RED)); return; }
        if (blocks <= 0) { player.sendMessage(msg.get("expand-positive-blocks", NamedTextColor.RED)); return; }

        String direction = args[2].toLowerCase();
        if (!List.of("north", "south", "east", "west").contains(direction)) {
            player.sendMessage(msg.get("expand-invalid-direction", NamedTextColor.RED)); return;
        }

        ClaimData claim = claims.getPlayerClaim(player.getUniqueId().toString(), nr);
        if (claim == null) { player.sendMessage(msg.get("claim-not-found", NamedTextColor.RED, nr)); return; }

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
        if (args.length < 4) { player.sendMessage(msg.get("coop-usage", NamedTextColor.YELLOW)); return; }

        String action = args[1].toLowerCase();
        if (!action.equals("add") && !action.equals("remove")) {
            player.sendMessage(msg.get("coop-usage", NamedTextColor.YELLOW)); return;
        }

        int nr;
        try { nr = Integer.parseInt(args[2]); }
        catch (NumberFormatException e) { player.sendMessage(msg.get("coop-claim-number-error", NamedTextColor.RED)); return; }

        ClaimData claim = claims.getPlayerClaim(player.getUniqueId().toString(), nr);
        if (claim == null) { player.sendMessage(msg.get("claim-not-found", NamedTextColor.RED, nr)); return; }

        Player target = Bukkit.getPlayer(args[3]);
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
        if (args.length < 2) { player.sendMessage(msg.get("extend-usage", NamedTextColor.YELLOW)); return; }

        int nr;
        try { nr = Integer.parseInt(args[1]); }
        catch (NumberFormatException e) { player.sendMessage(msg.get("extend-number-error", NamedTextColor.RED)); return; }

        ClaimData claim = claims.getPlayerClaim(player.getUniqueId().toString(), nr);
        if (claim == null) { player.sendMessage(msg.get("claim-not-found", NamedTextColor.RED, nr)); return; }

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
}
