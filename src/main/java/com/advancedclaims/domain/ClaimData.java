package com.advancedclaims.domain;

import java.util.ArrayList;
import java.util.List;

public class ClaimData {
    private final String id;
    private final String ownerUUID;
    private int minX, minY, minZ, maxX, maxY, maxZ;
    private long expiresAt;
    private final List<String> coopMembers;

    public ClaimData(String id, String ownerUUID, int minX, int minY, int minZ, int maxX, int maxY, int maxZ, long expiresAt) {
        this.id = id;
        this.ownerUUID = ownerUUID;
        this.minX = minX; this.minY = minY; this.minZ = minZ;
        this.maxX = maxX; this.maxY = maxY; this.maxZ = maxZ;
        this.expiresAt = expiresAt;
        this.coopMembers = new ArrayList<>();
    }

    public String id() { return id; }
    public String ownerUUID() { return ownerUUID; }
    public int minX() { return minX; }
    public int minY() { return minY; }
    public int minZ() { return minZ; }
    public int maxX() { return maxX; }
    public int maxY() { return maxY; }
    public int maxZ() { return maxZ; }
    public long expiresAt() { return expiresAt; }
    public List<String> coopMembers() { return coopMembers; }

    public int sizeX() { return maxX - minX + 1; }
    public int sizeZ() { return maxZ - minZ + 1; }
    public int area() { return sizeX() * sizeZ(); }

    public void setMinX(int v) { minX = v; }
    public void setMinZ(int v) { minZ = v; }
    public void setMaxX(int v) { maxX = v; }
    public void setMaxZ(int v) { maxZ = v; }
    public void setExpiresAt(long v) { expiresAt = v; }

    public void addCoopMember(String uuid) { if (!coopMembers.contains(uuid)) coopMembers.add(uuid); }
    public void removeCoopMember(String uuid) { coopMembers.remove(uuid); }
    public boolean isCoopMember(String uuid) { return coopMembers.contains(uuid); }
    public boolean isExpired() { return expiresAt > 0 && System.currentTimeMillis() > expiresAt; }

    public boolean canInteract(String playerUUID) {
        return ownerUUID.equals(playerUUID) || isCoopMember(playerUUID);
    }
}
