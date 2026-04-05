package com.advancedclaims.service;

import com.advancedclaims.domain.ClaimData;
import com.advancedclaims.domain.ClaimFlag;
import com.advancedclaims.domain.MemberPermission;
import com.advancedclaims.persistence.DatabaseManager;
import com.advancedclaims.util.SpatialUtil;

import java.util.ArrayList;
import java.util.List;

public class ClaimService {
    private final List<ClaimData> activeClaims;
    private final DatabaseManager db;

    public ClaimService(DatabaseManager db) {
        this.db = db;
        this.activeClaims = new ArrayList<>(db.loadAllClaims());
    }

    public List<ClaimData> getAllClaims() { return activeClaims; }

    public List<ClaimData> getPlayerClaims(String uuid) {
        List<ClaimData> result = new ArrayList<>();
        for (ClaimData c : activeClaims) {
            if (c.ownerUUID().equals(uuid)) result.add(c);
        }
        return result;
    }

    public ClaimData getPlayerClaim(String uuid, int oneBasedIndex) {
        List<ClaimData> claims = getPlayerClaims(uuid);
        if (oneBasedIndex < 1 || oneBasedIndex > claims.size()) return null;
        return claims.get(oneBasedIndex - 1);
    }

    public void addClaim(ClaimData claim) {
        db.saveClaim(claim);
        activeClaims.add(claim);
    }

    public boolean hasCollision(ClaimData exclude, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        for (ClaimData other : activeClaims) {
            if (other == exclude) continue;
            if (SpatialUtil.isColliding(minX, minY, minZ, maxX, maxY, maxZ, other)) return true;
        }
        return false;
    }

    public void updateBounds(ClaimData claim) {
        db.updateClaimBounds(claim.id(), claim.minX(), claim.minZ(), claim.maxX(), claim.maxZ());
    }

    public void updateExpiration(ClaimData claim) {
        db.updateClaimExpiration(claim.id(), claim.expiresAt());
    }

    public void addCoopMember(ClaimData claim, String playerUUID) {
        claim.addCoopMember(playerUUID);
        db.addCoopMember(claim.id(), playerUUID);
    }

    public void removeCoopMember(ClaimData claim, String playerUUID) {
        claim.removeCoopMember(playerUUID);
        db.removeCoopMember(claim.id(), playerUUID);
        db.deleteAllMemberPermissions(claim.id(), playerUUID);
    }

    // === Claim flags ===

    public void toggleFlag(ClaimData claim, ClaimFlag flag) {
        boolean newValue = !claim.getFlag(flag);
        claim.setFlag(flag, newValue);
        db.saveClaimFlag(claim.id(), flag, newValue);
    }

    // === Member permissions ===

    public void toggleMemberPermission(ClaimData claim, String uuid, MemberPermission perm) {
        boolean current = claim.hasMemberPermission(uuid, perm);
        claim.setMemberPermission(uuid, perm, !current);
        db.saveMemberPermission(claim.id(), uuid, perm, !current);
    }

    // === Spawn ===

    public void setSpawn(ClaimData claim, double x, double y, double z, float yaw) {
        claim.setSpawn(x, y, z, yaw);
        db.saveClaimSpawn(claim.id(), x, y, z, yaw);
    }

    // === Teleport usage ===

    public int getTeleportUsageToday(String playerUUID) {
        return db.getTeleportUsage(playerUUID, todayDate());
    }

    public void recordTeleportUsage(String playerUUID) {
        db.incrementTeleportUsage(playerUUID, todayDate());
    }

    private String todayDate() {
        return java.time.LocalDate.now().toString();
    }
}
