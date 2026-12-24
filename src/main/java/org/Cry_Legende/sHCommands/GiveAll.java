package org.Cry_Legende.sHCommands;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.logging.Level;

/**
 * /giveall &lt;commande&gt; : la commande est exécutée par la console pour chaque joueur connecté, {@code %player%} devenant
 * son pseudo et {@code %me%} celui du staff (permission shcommands.giveall.command).
 */
final class GiveAll implements CommandExecutor {

    private final SHCommands plugin;
    private final Messages messages;

    GiveAll(SHCommands plugin, Messages messages) {
        this.plugin = plugin;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player staff)) {
            sender.sendMessage(messages.get("ega.console"));
        } else if (!staff.hasPermission("shcommands.giveall.command")) {
            staff.sendMessage(messages.get("ega.noperm"));
        } else if (args.length < 2 || clean(String.join(" ", args)).isEmpty()) {
            staff.sendMessage(messages.get("ega.usage"));
        } else {
            lancer(staff, String.join(" ", args));
        }
        return true;
    }

    private void lancer(Player staff, String typed) {
        String me = staff.getName();
        // Copie : une commande peut faire partir un joueur pendant la boucle
        for (Player target : new ArrayList<>(Bukkit.getOnlinePlayers())) {
            String ligne = clean(typed.replace("%player%", target.getName()).replace("%me%", me));
            try {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), ligne);
            } catch (RuntimeException e) {
                plugin.getLogger().log(Level.WARNING, "/giveall : échec de \"" + ligne + "\"", e);
            }
        }
        staff.sendMessage(messages.get("ega.giveall", "%command%", typed));
    }

    /** La commande console telle qu'elle sera lancée : sans les / de tête que la console n'attend pas. */
    static String clean(String command) {
        String line = command.trim();
        while (line.startsWith("/")) {
            line = line.substring(1).stripLeading();
        }
        return line;
    }
}
