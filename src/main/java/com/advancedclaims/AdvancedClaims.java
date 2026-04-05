package com.advancedclaims;

import com.advancedclaims.command.ClaimCommand;
import com.advancedclaims.command.MenuCommand;
import com.advancedclaims.command.MoneyCommand;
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

        // Infrastructure
        String lang = getConfig().getString("settings.language", "pl");
        Messages messages = new Messages(this, lang);
        DatabaseManager db = new DatabaseManager(this, getConfig());

        // Services
        ClaimService claimService = new ClaimService(db);
        EconomyService economyService = new EconomyService(db);
        AdminService adminService = new AdminService(db, getConfig().getString("super-admin", ""));

        // GUI
        MenuGUI menuGUI = new MenuGUI(this, claimService, economyService, adminService, messages);

        // Commands
        getCommand("claim").setExecutor(new ClaimCommand(this, claimService, economyService, adminService, menuGUI, messages));
        getCommand("money").setExecutor(new MoneyCommand(economyService, messages));
        getCommand("menu").setExecutor(new MenuCommand(menuGUI, messages));

        // Listeners
        getServer().getPluginManager().registerEvents(new ClaimListener(claimService, messages, selections), this);
        getServer().getPluginManager().registerEvents(menuGUI, this);

        getLogger().info(messages.raw("plugin-enabled"));
    }

    public Map<UUID, List<Location>> getSelections() { return selections; }
    public double getClaimPrice() { return getConfig().getDouble("settings.claim-price"); }
}
