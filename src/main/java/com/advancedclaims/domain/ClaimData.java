package com.advancedclaims.domain;

import java.util.*;

public class ClaimData {
    private final String id;
    private final String ownerUUID;
    private int minX, minY, minZ, maxX, maxY, maxZ;
    private long expiresAt;
    private double spawnX, spawnY, spawnZ;
    private float spawnYaw;
    private boolean hasSpawn;
    private final List<String> coopMembers;
    private final EnumMap<ClaimFlag, Boolean> flags;
    private final Map<String, EnumSet<MemberPermission>> memberPerms;

    public ClaimData(String id, String ownerUUID, int minX, int minY, int minZ, int maxX, int maxY, int maxZ, long expiresAt) {
        this.id = id;
        this.ownerUUID = ownerUUID;
        this.minX = minX; this.minY = minY; this.minZ = minZ;
        this.maxX = maxX; this.maxY = maxY; this.maxZ = maxZ;
        this.expiresAt = expiresAt;
        this.coopMembers = new ArrayList<>();
        this.flags = new EnumMap<>(ClaimFlag.class);
        this.memberPerms = new HashMap<>();
        for (ClaimFlag flag : ClaimFlag.values()) {
            flags.put(flag, flag.defaultEnabled());
        }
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

    // === Coop members ===
    public void addCoopMember(String uuid) {
        if (!coopMembers.contains(uuid)) {
            coopMembers.add(uuid);
            memberPerms.put(uuid, EnumSet.allOf(MemberPermission.class));
        }
    }
    public void removeCoopMember(String uuid) {
        coopMembers.remove(uuid);
        memberPerms.remove(uuid);
    }
    public boolean isCoopMember(String uuid) { return coopMembers.contains(uuid); }
    public boolean isExpired() { return expiresAt > 0 && System.currentTimeMillis() > expiresAt; }

    public boolean canInteract(String playerUUID) {
        return ownerUUID.equals(playerUUID) || isCoopMember(playerUUID);
    }

    // === Spawn point ===
    public boolean hasSpawn() { return hasSpawn; }
    public double spawnX() { return spawnX; }
    public double spawnY() { return spawnY; }
    public double spawnZ() { return spawnZ; }
    public float spawnYaw() { return spawnYaw; }

    public void setSpawn(double x, double y, double z, float yaw) {
        this.spawnX = x; this.spawnY = y; this.spawnZ = z;
        this.spawnYaw = yaw; this.hasSpawn = true;
    }

    // === Claim flags ===
    public boolean getFlag(ClaimFlag flag) { return flags.getOrDefault(flag, flag.defaultEnabled()); }
    public void setFlag(ClaimFlag flag, boolean value) { flags.put(flag, value); }
    public EnumMap<ClaimFlag, Boolean> getFlags() { return flags; }

    // === Member permissions ===
    public boolean hasMemberPermission(String uuid, MemberPermission perm) {
        EnumSet<MemberPermission> perms = memberPerms.get(uuid);
        return perms != null && perms.contains(perm);
    }

    public void setMemberPermission(String uuid, MemberPermission perm, boolean granted) {
        EnumSet<MemberPermission> perms = memberPerms.computeIfAbsent(uuid, k -> EnumSet.noneOf(MemberPermission.class));
        if (granted) perms.add(perm); else perms.remove(perm);
    }

    public EnumSet<MemberPermission> getMemberPermissions(String uuid) {
        return memberPerms.getOrDefault(uuid, EnumSet.noneOf(MemberPermission.class));
    }

    public void setAllMemberPermissions(String uuid, EnumSet<MemberPermission> perms) {
        memberPerms.put(uuid, perms);
    }
}
