package com.advancedclaims.command;

import com.advancedclaims.gui.MenuGUI;
import com.advancedclaims.util.Messages;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class MenuCommand implements CommandExecutor {
    private final MenuGUI menuGUI;
    private final Messages msg;

    public MenuCommand(MenuGUI menuGUI, Messages msg) {
        this.menuGUI = menuGUI;
        this.msg = msg;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) return true;

        if (args.length == 2 && args[0].equalsIgnoreCase("show")) {
            try {
                menuGUI.toggleClaimBorder(player, Integer.parseInt(args[1]));
            } catch (NumberFormatException e) {
                player.sendMessage(msg.get("menu-show-usage", NamedTextColor.RED));
            }
            return true;
        }

        menuGUI.openMenu(player);
        return true;
    }
}
