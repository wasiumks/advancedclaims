package com.advancedclaims.command;

import com.advancedclaims.service.EconomyService;
import com.advancedclaims.util.Messages;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class MoneyCommand implements CommandExecutor {
    private final EconomyService economy;
    private final Messages msg;

    public MoneyCommand(EconomyService economy, Messages msg) {
        this.economy = economy;
        this.msg = msg;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(msg.get("player-only", NamedTextColor.RED));
                return true;
            }
            player.sendMessage(msg.get("money-balance", NamedTextColor.GOLD, economy.getBalance(player.getUniqueId())));
            return true;
        }

        if (!sender.isOp()) {
            sender.sendMessage(msg.get("money-no-permission", NamedTextColor.RED));
            return true;
        }

        if (args.length == 3 && args[0].equalsIgnoreCase("add")) {
            Player target = Bukkit.getPlayer(args[1]);
            if (target == null) { sender.sendMessage(msg.get("player-not-online", NamedTextColor.RED)); return true; }
            try {
                double amount = Double.parseDouble(args[2]);
                economy.add(target.getUniqueId(), amount);
                sender.sendMessage(msg.get("money-added", NamedTextColor.GREEN, amount, target.getName()));
                target.sendMessage(msg.get("money-added-target", NamedTextColor.GREEN, amount));
            } catch (NumberFormatException e) { sender.sendMessage(msg.get("number-error", NamedTextColor.RED)); }
            return true;
        }

        if (args.length == 3 && args[0].equalsIgnoreCase("set")) {
            Player target = Bukkit.getPlayer(args[1]);
            if (target == null) { sender.sendMessage(msg.get("player-not-online", NamedTextColor.RED)); return true; }
            try {
                double amount = Double.parseDouble(args[2]);
                economy.set(target.getUniqueId(), amount);
                sender.sendMessage(msg.get("money-set", NamedTextColor.GREEN, target.getName(), amount));
                target.sendMessage(msg.get("money-set-target", NamedTextColor.GOLD, amount));
            } catch (NumberFormatException e) { sender.sendMessage(msg.get("number-error", NamedTextColor.RED)); }
            return true;
        }

        sender.sendMessage(msg.get("money-usage", NamedTextColor.YELLOW));
        return true;
    }
}
