package com.advancedclaims.domain;

import org.bukkit.Material;

public enum ClaimFlag {
    PVP("PvP", "Walka graczy na dzialce", Material.DIAMOND_SWORD, false),
    TNT_DAMAGE("TNT", "Niszczenie bloków przez TNT", Material.TNT, false),
    CREEPER_DAMAGE("Creeper", "Niszczenie bloków przez Creepery", Material.CREEPER_HEAD, false),
    MOB_COMBAT("Walka z mobami", "Walka graczy z mobami", Material.BONE, true),
    ANIMAL_SPAWNING("Spawn zwierząt", "Spawn zwierząt na działce", Material.WHEAT, true),
    VILLAGER_TRADING("Handel z villagerami", "Interakcje z villagerami", Material.EMERALD, true),
    MONSTER_SPAWNING("Spawn potworów", "Spawn potworów na działce", Material.SPAWNER, false);

    private final String displayName;
    private final String description;
    private final Material icon;
    private final boolean defaultEnabled;

    ClaimFlag(String displayName, String description, Material icon, boolean defaultEnabled) {
        this.displayName = displayName;
        this.description = description;
        this.icon = icon;
        this.defaultEnabled = defaultEnabled;
    }

    public String displayName() { return displayName; }
    public String description() { return description; }
    public Material icon() { return icon; }
    public boolean defaultEnabled() { return defaultEnabled; }
}
