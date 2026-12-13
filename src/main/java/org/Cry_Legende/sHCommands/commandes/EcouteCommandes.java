package org.Cry_Legende.sHCommands.commandes;

import io.papermc.paper.event.server.ServerResourcesReloadedEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandSendEvent;
import org.bukkit.event.server.ServerLoadEvent;

import java.util.Set;

/** Auto-complétion des commandes avec register à false, et reprise des noms que d'autres plugins ont pris. */
final class EcouteCommandes implements Listener {

    private final RegistreCommandes registre;

    EcouteCommandes(RegistreCommandes registre) {
        this.registre = registre;
    }

    @EventHandler
    public void onCommandSend(PlayerCommandSendEvent event) {
        Set<String> cachees = registre.cachees();
        if (!cachees.isEmpty()) {
            event.getCommands().removeAll(cachees);
        }
    }

    /** Démarrage du serveur (après les commandes Brigadier des plugins) ou /reload. */
    @EventHandler
    public void onServerLoad(ServerLoadEvent event) {
        registre.reprendre();
    }

    /** Rechargement des datapacks : le serveur recrée ses commandes et celles des plugins Paper. */
    @EventHandler
    public void onResourcesReloaded(ServerResourcesReloadedEvent event) {
        registre.reprendre();
    }
}
