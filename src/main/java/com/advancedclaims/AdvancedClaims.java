package com.advancedclaims;

import com.advancedclaims.command.MainCommand;
import com.advancedclaims.gui.MenuGUI;
import com.advancedclaims.listener.ClaimListener;
import com.advancedclaims.persistence.DatabaseManager;
import com.advancedclaims.service.AdminService;
import com.advancedclaims.service.ClaimService;
import com.advancedclaims.service.EconomyService;
import com.advancedclaims.util.Messages;
import org.bukkit.Location;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.*;

public class AdvancedClaims extends JavaPlugin {
    private final Map<UUID, List<Location>> selections = new HashMap<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();

        String lang = getConfig().getString("settings.language", "pl");
        Messages messages = new Messages(this, lang);
        DatabaseManager db = new DatabaseManager(this, getConfig());

        ClaimService claimService = new ClaimService(db);
        EconomyService economyService = new EconomyService(db);
        AdminService adminService = new AdminService(db, getConfig().getString("super-admin", ""));

        MenuGUI menuGUI = new MenuGUI(this, claimService, economyService, adminService, messages);

        getCommand("advcl").setExecutor(new MainCommand(this, claimService, economyService, adminService, menuGUI, messages));

        getServer().getPluginManager().registerEvents(new ClaimListener(claimService, messages, selections), this);
        getServer().getPluginManager().registerEvents(menuGUI, this);

        getLogger().info(messages.raw("plugin-enabled"));
    }

    public Map<UUID, List<Location>> getSelections() { return selections; }
    public double getClaimPrice() { return getConfig().getDouble("settings.claim-price"); }
}
