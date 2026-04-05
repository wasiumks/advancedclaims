package com.advancedclaims.listener;

import com.advancedclaims.domain.ClaimData;
import com.advancedclaims.service.ClaimService;
import com.advancedclaims.util.Messages;
import com.advancedclaims.util.SpatialUtil;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ClaimListener implements Listener {
    private final ClaimService claims;
    private final Messages msg;
    private final Map<UUID, List<Location>> selections;

    public ClaimListener(ClaimService claims, Messages msg, Map<UUID, List<Location>> selections) {
        this.claims = claims;
        this.msg = msg;
        this.selections = selections;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (!player.hasPlayedBefore()) {
            player.getInventory().addItem(new ItemStack(Material.WOODEN_AXE));
        }
    }

    @EventHandler
    public void onSelect(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (event.getItem() != null && event.getItem().getType() == Material.WOODEN_AXE) {
            if (event.getClickedBlock() == null) return;

            selections.putIfAbsent(player.getUniqueId(), new ArrayList<>());
            List<Location> points = selections.get(player.getUniqueId());

            if (points.size() >= 2) points.clear();
            points.add(event.getClickedBlock().getLocation());
            player.sendMessage(msg.raw("claim-point-set", points.size()));
        }
    }

    @EventHandler
    public void onBreak(BlockBreakEvent event) {
        checkProtection(event.getPlayer(), event.getBlock().getLocation(), event);
    }

    @EventHandler
    public void onPlace(BlockPlaceEvent event) {
        checkProtection(event.getPlayer(), event.getBlock().getLocation(), event);
    }

    private void checkProtection(Player player, Location loc, org.bukkit.event.Cancellable event) {
        if (player.isOp()) return;
        String playerUUID = player.getUniqueId().toString();
        for (ClaimData claim : claims.getAllClaims()) {
            if (claim.isExpired()) continue;
            if (SpatialUtil.isInside(loc, claim) && !claim.canInteract(playerUUID)) {
                event.setCancelled(true);
                player.sendMessage(msg.raw("claim-protected"));
                break;
            }
        }
    }
}
