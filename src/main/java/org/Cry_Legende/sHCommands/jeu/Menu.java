package org.Cry_Legende.sHCommands.jeu;

import org.bukkit.command.PluginIdentifiableCommand;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandSendEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Map;

/** La complétion de / ne propose à un joueur que les commandes dont il a le droit. */
public final class Menu implements Listener {

    private final JavaPlugin plugin;
    /** Commande de plugin.yml vers le droit qui l'ouvre ; les kits et /ec s'ajoutent par leurs droits. */
    private final Map<String, String> droits;

    public Menu(JavaPlugin plugin, Map<String, String> droits) {
        this.plugin = plugin;
        this.droits = droits;
    }

    @EventHandler
    public void onListe(PlayerCommandSendEvent event) {
        Player joueur = event.getPlayer();
        event.getCommands().removeIf(nom -> {
            var commande = plugin.getServer().getCommandMap().getCommand(nom);
            if (!(commande instanceof PluginIdentifiableCommand a) || a.getPlugin() != plugin) {
                return false;
            }
            String droit = droits.get(commande.getName());
            return droit != null && !joueur.hasPermission(droit);
        });
    }
}
