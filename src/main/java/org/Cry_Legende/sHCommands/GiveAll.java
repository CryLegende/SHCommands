package org.Cry_Legende.sHCommands;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;

/**
 * /giveall &lt;commande&gt; : la commande est exécutée par la console pour chaque joueur connecté, {@code %player%} devenant
 * son pseudo et {@code %me%} celui du staff.
 */
final class GiveAll {

    private final SHCommands plugin;
    private final Messages messages;

    GiveAll(SHCommands plugin, Messages messages) {
        this.plugin = plugin;
        this.messages = messages;
    }

    /** La commande console telle qu'elle sera lancée : sans les / de tête que la console n'attend pas. */
    static String clean(String command) {
        String line = command.trim();
        while (line.startsWith("/")) {
            line = line.substring(1).stripLeading();
        }
        return line;
    }

    /** Fil principal. {@code args} compte au moins deux éléments. */
    void run(Player staff, String[] args) {
        String typed = String.join(" ", args);
        String me = staff.getName();
        if (clean(typed).isEmpty()) {
            staff.sendMessage(messages.get("ega.usage"));
            return;
        }

        // Copie : une commande peut faire partir un joueur pendant la boucle
        List<Player> here = new ArrayList<>(Bukkit.getOnlinePlayers());
        for (Player target : here) {
            dispatch(line(typed, target.getName(), me));
        }

        staff.sendMessage(messages.get("ega.giveall", "%command%", typed));
    }

    private static String line(String typed, String player, String me) {
        return clean(typed.replace("%player%", player).replace("%me%", me));
    }

    private void dispatch(String command) {
        try {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
        } catch (RuntimeException e) {
            plugin.getLogger().log(Level.WARNING, "/giveall : échec de \"" + command + "\"", e);
        }
    }
}
