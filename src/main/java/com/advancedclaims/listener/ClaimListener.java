package com.advancedclaims.listener;

import com.advancedclaims.domain.ClaimData;
import com.advancedclaims.domain.ClaimFlag;
import com.advancedclaims.domain.MemberPermission;
import com.advancedclaims.service.ClaimService;
import com.advancedclaims.util.Messages;
import com.advancedclaims.util.SpatialUtil;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.entity.Creeper;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Animals;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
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
        if (!event.getPlayer().hasPlayedBefore()) {
            event.getPlayer().getInventory().addItem(new ItemStack(Material.WOODEN_AXE));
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

    // === Block protection with member permissions ===

    @EventHandler
    public void onBreak(BlockBreakEvent event) {
        ClaimData claim = getClaimAt(event.getBlock().getLocation());
        if (claim == null || claim.isExpired()) return;
        Player player = event.getPlayer();
        if (player.isOp() || claim.ownerUUID().equals(player.getUniqueId().toString())) return;

        String uuid = player.getUniqueId().toString();
        if (claim.isCoopMember(uuid) && claim.hasMemberPermission(uuid, MemberPermission.BLOCK_PERMISSIONS)) return;

        event.setCancelled(true);
        player.sendMessage(msg.raw("claim-protected"));
    }

    @EventHandler
    public void onPlace(BlockPlaceEvent event) {
        ClaimData claim = getClaimAt(event.getBlock().getLocation());
        if (claim == null || claim.isExpired()) return;
        Player player = event.getPlayer();
        if (player.isOp() || claim.ownerUUID().equals(player.getUniqueId().toString())) return;

        String uuid = player.getUniqueId().toString();
        if (claim.isCoopMember(uuid) && claim.hasMemberPermission(uuid, MemberPermission.BLOCK_PERMISSIONS)) return;

        event.setCancelled(true);
        player.sendMessage(msg.raw("claim-protected"));
    }

    // === Player interactions (doors, containers, workstations, redstone, general) ===

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getClickedBlock() == null) return;
        ClaimData claim = getClaimAt(event.getClickedBlock().getLocation());
        if (claim == null || claim.isExpired()) return;
        Player player = event.getPlayer();
        if (player.isOp() || claim.ownerUUID().equals(player.getUniqueId().toString())) return;
        // Don't block axe selection
        if (event.getItem() != null && event.getItem().getType() == Material.WOODEN_AXE) return;

        String uuid = player.getUniqueId().toString();
        if (!claim.isCoopMember(uuid)) { event.setCancelled(true); return; }

        Material block = event.getClickedBlock().getType();
        MemberPermission needed = getRequiredPermission(block);
        if (needed != null && !claim.hasMemberPermission(uuid, needed)) {
            event.setCancelled(true);
        }
    }

    // === Entity interactions (villagers) ===

    @EventHandler
    public void onEntityInteract(PlayerInteractEntityEvent event) {
        ClaimData claim = getClaimAt(event.getRightClicked().getLocation());
        if (claim == null || claim.isExpired()) return;

        // Villager trading flag
        if (event.getRightClicked() instanceof Villager && !claim.getFlag(ClaimFlag.VILLAGER_TRADING)) {
            event.setCancelled(true);
            return;
        }

        Player player = event.getPlayer();
        if (player.isOp() || claim.ownerUUID().equals(player.getUniqueId().toString())) return;

        String uuid = player.getUniqueId().toString();
        if (!claim.isCoopMember(uuid) || !claim.hasMemberPermission(uuid, MemberPermission.ENTITY_INTERACTIONS)) {
            event.setCancelled(true);
        }
    }

    // === PvP flag ===

    @EventHandler
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player attacker)) return;
        ClaimData claim = getClaimAt(event.getEntity().getLocation());
        if (claim == null || claim.isExpired()) return;

        if (event.getEntity() instanceof Player) {
            if (!claim.getFlag(ClaimFlag.PVP)) event.setCancelled(true);
        } else if (event.getEntity() instanceof Monster || event.getEntity() instanceof Animals) {
            if (!claim.getFlag(ClaimFlag.MOB_COMBAT)) event.setCancelled(true);
        }
    }

    // === Explosions (TNT, Creeper) ===

    @EventHandler
    public void onExplode(EntityExplodeEvent event) {
        event.blockList().removeIf(block -> {
            ClaimData claim = getClaimAt(block.getLocation());
            if (claim == null || claim.isExpired()) return false;
            if (event.getEntity() instanceof Creeper) return !claim.getFlag(ClaimFlag.CREEPER_DAMAGE);
            return !claim.getFlag(ClaimFlag.TNT_DAMAGE);
        });
    }

    // === Spawning flags ===

    @EventHandler
    public void onCreatureSpawn(CreatureSpawnEvent event) {
        if (event.getSpawnReason() == CreatureSpawnEvent.SpawnReason.CUSTOM
                || event.getSpawnReason() == CreatureSpawnEvent.SpawnReason.COMMAND) return;

        ClaimData claim = getClaimAt(event.getLocation());
        if (claim == null || claim.isExpired()) return;

        if (event.getEntity() instanceof Animals && !claim.getFlag(ClaimFlag.ANIMAL_SPAWNING)) {
            event.setCancelled(true);
        } else if (event.getEntity() instanceof Monster && !claim.getFlag(ClaimFlag.MONSTER_SPAWNING)) {
            event.setCancelled(true);
        }
    }

    // === Helpers ===

    private ClaimData getClaimAt(Location loc) {
        for (ClaimData claim : claims.getAllClaims()) {
            if (!claim.isExpired() && SpatialUtil.isInside(loc, claim)) return claim;
        }
        return null;
    }

    private MemberPermission getRequiredPermission(Material block) {
        if (Tag.DOORS.isTagged(block) || Tag.FENCE_GATES.isTagged(block) || Tag.TRAPDOORS.isTagged(block))
            return MemberPermission.DOOR_ACCESS;
        if (block == Material.CHEST || block == Material.TRAPPED_CHEST || block == Material.BARREL
                || block == Material.HOPPER || block == Material.DROPPER || block == Material.DISPENSER
                || block.name().contains("SHULKER_BOX"))
            return MemberPermission.CONTAINER_ACCESS;
        if (block == Material.CRAFTING_TABLE || block == Material.FURNACE || block == Material.BLAST_FURNACE
                || block == Material.SMOKER || block == Material.ANVIL || block == Material.CHIPPED_ANVIL
                || block == Material.DAMAGED_ANVIL || block == Material.ENCHANTING_TABLE
                || block == Material.BREWING_STAND || block == Material.GRINDSTONE
                || block == Material.LOOM || block == Material.STONECUTTER || block == Material.SMITHING_TABLE
                || block == Material.CARTOGRAPHY_TABLE)
            return MemberPermission.WORKSTATION_USAGE;
        if (Tag.BUTTONS.isTagged(block) || block == Material.LEVER
                || block == Material.REPEATER || block == Material.COMPARATOR
                || block == Material.DAYLIGHT_DETECTOR)
            return MemberPermission.REDSTONE_USAGE;
        return MemberPermission.INTERACTION_RIGHTS;
    }
}
