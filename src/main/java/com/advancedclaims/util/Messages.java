package com.advancedclaims.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public class Messages {
    public static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm").withZone(ZoneId.systemDefault());

    private final YamlConfiguration messages;

    public Messages(JavaPlugin plugin, String lang) {
        String fileName = "messages_" + lang + ".yml";

        plugin.saveResource("messages_pl.yml", false);
        plugin.saveResource("messages_en.yml", false);

        File file = new File(plugin.getDataFolder(), fileName);
        if (file.exists()) {
            messages = YamlConfiguration.loadConfiguration(file);
        } else {
            InputStream stream = plugin.getResource(fileName);
            if (stream != null) {
                messages = YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));
            } else {
                plugin.getLogger().warning("Missing " + fileName + ", falling back to messages_pl.yml");
                messages = YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), "messages_pl.yml"));
            }
        }
    }

    public String raw(String key, Object... args) {
        String msg = messages.getString(key, key);
        for (int i = 0; i < args.length; i++) {
            msg = msg.replace("{" + i + "}", String.valueOf(args[i]));
        }
        return msg;
    }

    public Component get(String key, NamedTextColor color, Object... args) {
        return Component.text(raw(key, args), color);
    }

    public Component styled(String key, NamedTextColor color, Object... args) {
        return get(key, color, args).decoration(TextDecoration.ITALIC, false);
    }

    public Component title(String key, Object... args) {
        return Component.text(raw(key, args));
    }
}
