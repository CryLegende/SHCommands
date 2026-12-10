package org.Cry_Legende.sHCommands;

import org.Cry_Legende.sHCommands.network.RemoteTargets;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;

/**
 * /giveall &lt;commande&gt; : lance la commande pour chaque joueur connecté (permission shcommands.giveall.command).
 * Sans commande, une ligne d'usage.
 */
final class EasyGive implements CommandExecutor {

    private final SHCommands plugin;
    private final Messages messages;
    private final GiveAll giveAll;

    EasyGive(SHCommands plugin, Messages messages, RemoteTargets remote) {
        this.plugin = plugin;
        this.messages = messages;
        this.giveAll = new GiveAll(plugin, messages, remote);
    }

    /** Enregistre la commande. */
    void register() {
        PluginCommand command = plugin.getCommand("giveall");
        command.setExecutor(this);

        // Si un autre plugin a déjà pris /giveall, la commande ne répond que sous shcommands:giveall
        Bukkit.getScheduler().runTask(plugin, () -> {
            PluginCommand owner = Bukkit.getPluginCommand("giveall");
            if (owner != null && owner.getPlugin() != plugin) {
                plugin.getLogger().warning("/giveall appartient encore à " + owner.getPlugin().getName()
                    + " : retirer ce plugin pour que SHCommands le reprenne.");
            }
        });
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(messages.get("ega.console"));
        } else if (!player.hasPermission("shcommands.giveall.command")) {
            player.sendMessage(messages.get("ega.noperm"));
        } else if (args.length < 2) {
            player.sendMessage(messages.get("ega.usage"));
        } else {
            giveAll.run(player, args);
        }
        return true;
    }
}
