package com.advancedclaims.domain;

import org.bukkit.Material;

public enum MemberPermission {
    BLOCK_PERMISSIONS("Bloki", "Niszczenie i stawianie bloków", Material.GRASS_BLOCK),
    ENTITY_INTERACTIONS("Interakcje z bytami", "Interakcje z bytami", Material.ARMOR_STAND),
    CONTAINER_ACCESS("Kontenery", "Dostęp do skrzyń i pojemników", Material.CHEST),
    DOOR_ACCESS("Drzwi", "Otwieranie drzwi i furtek", Material.OAK_DOOR),
    WORKSTATION_USAGE("Stacje robocze", "Crafting, piec, kowadło itp.", Material.CRAFTING_TABLE),
    REDSTONE_USAGE("Redstone", "Przyciski, dźwignie, redstone", Material.REDSTONE),
    LIQUID_MANAGEMENT("Płyny", "Stawianie i zbieranie płynów", Material.WATER_BUCKET),
    INTERACTION_RIGHTS("Interakcje", "Ogólne interakcje na działce", Material.OAK_SIGN);

    private final String displayName;
    private final String description;
    private final Material icon;

    MemberPermission(String displayName, String description, Material icon) {
        this.displayName = displayName;
        this.description = description;
        this.icon = icon;
    }

    public String displayName() { return displayName; }
    public String description() { return description; }
    public Material icon() { return icon; }
}
