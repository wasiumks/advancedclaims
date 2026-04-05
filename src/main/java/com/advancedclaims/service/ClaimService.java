package com.advancedclaims.service;

import com.advancedclaims.domain.ClaimData;
import com.advancedclaims.persistence.DatabaseManager;
import com.advancedclaims.util.SpatialUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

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
    }
}
