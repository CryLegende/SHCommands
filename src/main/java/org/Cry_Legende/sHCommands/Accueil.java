package org.Cry_Legende.sHCommands;

import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.Cry_Legende.sHCommands.ArgsTitre.Durees;
import org.Cry_Legende.socle.Couleurs;
import org.Cry_Legende.socle.Variables;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;

import java.io.File;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Titre, barre d'action et message montrés à un joueur qui se connecte (section accueil de config.yml). Le délai se compte en
 * ticks après la connexion ; un joueur jamais venu sur ce serveur peut avoir ses propres textes, et celui qui était là quand
 * le serveur a redémarré n'est pas accueilli une deuxième fois : il n'est pas parti.
 */
final class Accueil implements Listener {

    /** Réglages de la section accueil, lus d'un coup : un rechargement les remplace tous ensemble. */
    record Reglages(boolean titreActif, String titre, String sousTitre, String premierTitre, String premierSousTitre,
                    long delaiTitre, Durees durees,
                    boolean barreActive, String barre, String premiereBarre, long delaiBarre, boolean apresRedemarrage,
                    boolean messageActif, String messageFichier) {
    }

    private static final long DEMARRAGE = ManagementFactory.getRuntimeMXBean().getStartTime();
    /** Temps le plus long entre le départ des joueurs et le lancement du serveur suivant. */
    private static final long ARRET_MAX = 120_000L;

    private final SHCommands plugin;
    private static final LegacyComponentSerializer LECTEUR = LegacyComponentSerializer.builder()
        .character('§').hexColors().useUnusualXRepeatedCharacterHexFormat().extractUrls().build();

    private volatile Reglages reglages = lire(new YamlConfiguration());
    private volatile List<String> message = List.of();
    /** En train de se connecter, présents juste avant le redémarrage. */
    private final Set<UUID> deRetour = ConcurrentHashMap.newKeySet();

    Accueil(SHCommands plugin) {
        this.plugin = plugin;
    }

    /** Relit la section accueil et le fichier du message. */
    void recharger(ConfigurationSection config) {
        Reglages lus = lire(config);
        reglages = lus;
        message = lus.messageActif() ? lignes(new File(plugin.getDataFolder(), lus.messageFichier())) : List.of();
    }

    private List<String> lignes(File fichier) {
        if (!fichier.isFile()) {
            plugin.getLogger().warning("Message d'accueil : " + fichier.getName() + " introuvable, rien n'est envoyé.");
            return List.of();
        }
        try {
            List<String> lues = Files.readAllLines(fichier.toPath(), StandardCharsets.UTF_8);
            // La marque d'encodage qu'ajoutent certains éditeurs ne s'affiche pas
            if (!lues.isEmpty() && lues.getFirst().startsWith("\uFEFF")) {
                lues.set(0, lues.getFirst().substring(1));
            }
            return List.copyOf(lues);
        } catch (IOException e) {
            plugin.getLogger().warning("Message d'accueil : " + fichier.getName() + " illisible (" + e.getMessage() + ").");
            return List.of();
        }
    }

    /** Envoie le message d'accueil : codes &, {PLAYER}, placeholders, adresses cliquables. */
    private void envoyer(Player joueur, List<String> lignes) {
        for (String ligne : lignes) {
            String texte = Variables.afficher(joueur, ligne.replace("{PLAYER}", joueur.getName()));
            joueur.sendMessage(LECTEUR.deserialize(Couleurs.codes(texte)));
        }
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
            config.getLong("accueil.barre.delai", 60),
            config.getBoolean("accueil.apres-redemarrage", false),
            config.getBoolean("accueil.message.actif", false),
            config.getString("accueil.message.fichier", "motd.txt"));
    }

    /** Vu sur ce serveur jusqu'à son arrêt : parti juste avant que celui-ci soit lancé. */
    static boolean etaitLa(long vu, long demarrage) {
        return demarrage >= vu && demarrage - vu < ARRET_MAX;
    }

    /** La fiche du joueur se lit ici, hors du fil du serveur : une fois connecté, il compte comme vu à l'instant. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void avant(AsyncPlayerPreLoginEvent event) {
        UUID id = event.getUniqueId();
        deRetour.remove(id);
        if (event.getLoginResult() == AsyncPlayerPreLoginEvent.Result.ALLOWED && etaitLa(Bukkit.getOfflinePlayer(id).getLastSeen(), DEMARRAGE)) {
            deRetour.add(id);
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player joueur = event.getPlayer();
        Reglages r = reglages;
        if (deRetour.remove(joueur.getUniqueId()) && !r.apresRedemarrage()) {
            return;
        }
        boolean premiere = !joueur.hasPlayedBefore();

        List<String> lignes = message;
        if (!lignes.isEmpty() && joueur.hasPermission("shcommands.motd")) {
            // Au tick suivant : après les messages que d'autres envoient à la connexion même
            joueur.getScheduler().execute(plugin, () -> envoyer(joueur, lignes), null, 1L);
        }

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
