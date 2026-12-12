package org.Cry_Legende.sHCommands;

import org.Cry_Legende.sHCommands.ArgsTitre.Durees;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

/**
 * Titre et barre d'action montrés à un joueur qui se connecte (section accueil de config.yml). Le délai se compte en
 * ticks après la connexion ; un joueur jamais venu sur ce serveur peut avoir ses propres textes.
 */
final class Accueil implements Listener {

    /** Réglages de la section accueil, lus d'un coup : un rechargement les remplace tous ensemble. */
    record Reglages(boolean titreActif, String titre, String sousTitre, String premierTitre, String premierSousTitre,
                    long delaiTitre, Durees durees,
                    boolean barreActive, String barre, String premiereBarre, long delaiBarre) {
    }

    private final SHCommands plugin;
    private volatile Reglages reglages = lire(new YamlConfiguration());

    Accueil(SHCommands plugin) {
        this.plugin = plugin;
    }

    /** Relit la section accueil. */
    void recharger(ConfigurationSection config) {
        reglages = lire(config);
    }

    static Reglages lire(ConfigurationSection config) {
        return new Reglages(
            config.getBoolean("accueil.titre.actif", false),
            config.getString("accueil.titre.titre", ""),
            config.getString("accueil.titre.sous-titre", ""),
            config.getString("accueil.titre.premiere-connexion.titre", ""),
            config.getString("accueil.titre.premiere-connexion.sous-titre", ""),
            config.getLong("accueil.titre.delai", 20),
            new Durees(config.getInt("accueil.titre.apparition", 20),
                config.getInt("accueil.titre.duree", 40),
                config.getInt("accueil.titre.disparition", 20)),
            config.getBoolean("accueil.barre.actif", false),
            config.getString("accueil.barre.texte", ""),
            config.getString("accueil.barre.premiere-connexion", ""),
            config.getLong("accueil.barre.delai", 60));
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player joueur = event.getPlayer();
        Reglages r = reglages;
        boolean premiere = !joueur.hasPlayedBefore();

        if (r.titreActif()) {
            // Les textes de première connexion remplacent les normaux, sauf s'ils sont tous les deux vides
            boolean propres = premiere && !(r.premierTitre().isBlank() && r.premierSousTitre().isBlank());
            String titre = propres ? r.premierTitre() : r.titre();
            String sousTitre = propres ? r.premierSousTitre() : r.sousTitre();
            if (!(titre.isBlank() && sousTitre.isBlank())) {
                Affichage.titre(plugin, joueur, titre, sousTitre, r.durees(), r.delaiTitre());
            }
        }
        if (r.barreActive()) {
            String texte = premiere && !r.premiereBarre().isBlank() ? r.premiereBarre() : r.barre();
            if (!texte.isBlank()) {
                Affichage.barre(plugin, joueur, texte, r.delaiBarre());
            }
        }
    }
}
