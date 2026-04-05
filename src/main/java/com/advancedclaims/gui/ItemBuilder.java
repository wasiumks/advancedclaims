package com.advancedclaims.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;
import java.util.List;

public final class ItemBuilder {

    private ItemBuilder() {}

    public static ItemStack create(Material material, Component displayName, Component... lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(displayName);
        if (lore.length > 0) meta.lore(Arrays.asList(lore));
        item.setItemMeta(meta);
        return item;
    }

    public static ItemStack create(Material material, Component displayName, List<Component> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(displayName);
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }

    public static ItemStack button(Material material, String label, NamedTextColor color) {
        return create(material, Component.text(label, color).decoration(TextDecoration.ITALIC, false));
    }

    public static int inventorySize(int itemCount) {
        int size = Math.max(9, (int) Math.ceil(itemCount / 9.0) * 9);
        return Math.min(size, 54);
    }
}
