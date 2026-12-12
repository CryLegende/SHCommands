package org.Cry_Legende.sHCommands;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Lignes de la section rappels de config.yml, envoyées l'une après l'autre en barre d'action à tous les joueurs du
 * serveur, à intervalle régulier. La minuterie tourne sur le planificateur global ; chaque envoi part ensuite sur le
 * fil du joueur.
 */
final class Rappels {

    private final SHCommands plugin;
    private ScheduledTask minuterie;

    Rappels(SHCommands plugin) {
        this.plugin = plugin;
    }

    /**
     * Relit la section rappels et relance la minuterie depuis la première ligne. Désactivée ou sans ligne : aucune
     * minuterie.
     */
    synchronized void recharger(ConfigurationSection config) {
        arreter();
        if (!config.getBoolean("rappels.actif", false)) {
            return;
        }
        List<String> lignes = List.copyOf(config.getStringList("rappels.lignes"));
        if (lignes.isEmpty()) {
            return;
        }
        long periode = Math.max(1L, config.getLong("rappels.intervalle", 300)) * 20L;
        // Une minuterie, un compteur : celui d'une minuterie arrêtée ne sert plus
        AtomicInteger suivante = new AtomicInteger();
        minuterie = Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin,
            tache -> envoyer(lignes, suivante), periode, periode);
    }

    synchronized void arreter() {
        if (minuterie != null) {
            minuterie.cancel();
            minuterie = null;
        }
    }

    private void envoyer(List<String> lignes, AtomicInteger suivante) {
        String ligne = lignes.get(Math.floorMod(suivante.getAndIncrement(), lignes.size()));
        if (ligne.isBlank()) {
            return;
        }
        for (Player joueur : Bukkit.getOnlinePlayers()) {
            Affichage.barre(plugin, joueur, ligne, 0);
        }
    }
}
