package org.Cry_Legende.sHCommands.annonces;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.Cry_Legende.sHCommands.NomsJeu;
import org.Cry_Legende.sHCommands.SHCommands;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.logging.Level;

/**
 * Les annonces automatiques : du texte MiniMessage (codes &amp; admis) envoyé à tous les joueurs à intervalle régulier,
 * avec un son et les placeholders de PlaceholderAPI évalués pour chaque joueur. Le minuteur tourne sur le planificateur
 * global ; chaque envoi part ensuite sur le fil du joueur, là où ses placeholders sont évalués.
 */
public final class Annonces {

    private final SHCommands plugin;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();
    // Remplacés d'un bloc à chaque chargement : jamais lus à moitié remplis, d'où qu'on les lise
    private volatile Map<String, Annonce> annonces = Map.of();
    private volatile List<String> rotation = List.of();
    private volatile List<String> rotationEcrite = List.of();
    /** Condition d'envoi de certaines annonces (section conditions) : l'annonce ne part qu'aux joueurs pour qui elle est vraie. */
    private volatile Map<String, String> conditions = Map.of();
    /** Conditions illisibles déjà signalées en console : une ligne par condition, pas une par joueur et par tour. */
    private final Set<String> erreursSignalees = ConcurrentHashMap.newKeySet();
    private volatile boolean actif;
    private volatile boolean demarrageAuto;
    private volatile boolean aleatoire;
    private volatile int intervalle = 300;
    /** Son joué avec chaque annonce ; null = aucun. */
    private volatile Sound son;
    private ScheduledTask minuterie;

    public Annonces(SHCommands plugin) {
        this.plugin = plugin;
    }

    /** Relit annonces.yml : annonces préparées une fois, rotation, son, puis minuterie relancée si elle doit tourner. */
    public synchronized void recharger(ConfigurationSection config) {
        arreterMinuterie();
        actif = config.getBoolean("actif", true);
        demarrageAuto = config.getBoolean("announcer_enabled", true);
        aleatoire = config.getBoolean("announcer_random", false);
        intervalle = config.getInt("announce_interval", 300);
        son = lireSon(config);

        Map<String, Annonce> lues = new LinkedHashMap<>();
        ConfigurationSection section = config.getConfigurationSection("announcements");
        if (section != null) {
            for (String id : section.getKeys(false)) {
                List<Annonce.Ligne> lignes = new ArrayList<>();
                for (String brute : section.getStringList(id)) {
                    lignes.add(Annonce.Ligne.lire(miniMessage, brute));
                }
                lues.put(id, new Annonce(id, List.copyOf(lignes)));
            }
        }
        annonces = Collections.unmodifiableMap(lues);

        Map<String, String> lesConditions = new LinkedHashMap<>();
        ConfigurationSection sectionConditions = config.getConfigurationSection("conditions");
        if (sectionConditions != null) {
            for (String id : sectionConditions.getKeys(false)) {
                String condition = sectionConditions.getString(id, "");
                if (condition == null || condition.isBlank()) {
                    continue;
                }
                if (!lues.containsKey(id)) {
                    plugin.getLogger().warning("annonces.yml : conditions." + id + " ne correspond à aucune annonce de announcements, ignorée.");
                    continue;
                }
                lesConditions.put(id, condition.strip());
            }
        }
        conditions = Collections.unmodifiableMap(lesConditions);
        erreursSignalees.clear();

        // Un nom de la rotation sans annonce serait un trou silencieux d'un intervalle entier : il est sauté et signalé
        rotationEcrite = List.copyOf(config.getStringList("interval_announcement_list"));
        List<String> valides = new ArrayList<>();
        for (String id : rotationEcrite) {
            if (lues.containsKey(id)) {
                valides.add(id);
            } else {
                plugin.getLogger().warning("annonces.yml : « " + id + " » est dans interval_announcement_list sans être défini dans announcements, sauté.");
            }
        }
        rotation = List.copyOf(valides);
        if (actif) {
            plugin.getLogger().info("Annonces : " + lues.size() + " annonce(s), " + valides.size() + " dans la rotation"
                + (lesConditions.isEmpty() ? "." : ", " + lesConditions.size() + " avec une condition d'envoi."));
        }
        if (actif && demarrageAuto) {
            demarrer();
        }
    }

    private Sound lireSon(ConfigurationSection config) {
        String brut = config.getString("sound.sound_name", "");
        if (!config.getBoolean("sound.enabled", false) || brut == null || brut.isBlank() || brut.strip().equalsIgnoreCase("none")) {
            return null;
        }
        org.bukkit.Sound nom = NomsJeu.son(brut, plugin.getLogger(), "annonces.yml sound.sound_name");
        if (nom == null) {
            return null;
        }
        return Sound.sound(nom, Sound.Source.MASTER, (float) config.getDouble("sound.volume", 0.5), (float) config.getDouble("sound.pitch", 1.2));
    }

    boolean actif() {
        return actif;
    }

    // ---- minuterie ----

    /** Lance la rotation depuis la première annonce ; sans effet si elle tourne déjà. */
    synchronized boolean demarrer() {
        if (minuterie != null) {
            return false;
        }
        if (rotation.isEmpty()) {
            plugin.getLogger().warning("annonces.yml : la rotation est vide, les annonces automatiques ne démarrent pas.");
            return false;
        }
        long periode = Math.max(1, intervalle) * 20L;
        int[] suivante = {0};
        minuterie = Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, tache -> tour(suivante), periode, periode);
        return true;
    }

    synchronized boolean arreter() {
        return arreterMinuterie();
    }

    private boolean arreterMinuterie() {
        if (minuterie == null) {
            return false;
        }
        minuterie.cancel();
        minuterie = null;
        return true;
    }

    synchronized boolean tourne() {
        return minuterie != null;
    }

    public synchronized void arreterTout() {
        arreterMinuterie();
    }

    /** Un tour de la rotation : l'annonce suivante pour tout le serveur, sauf s'il est vide. */
    private void tour(int[] suivante) {
        if (Bukkit.getOnlinePlayers().isEmpty()) {
            return;
        }
        List<String> liste = rotation;
        if (liste.isEmpty()) {
            return;
        }
        String id;
        if (aleatoire) {
            id = liste.get(ThreadLocalRandom.current().nextInt(liste.size()));
        } else {
            if (suivante[0] >= liste.size()) {
                suivante[0] = 0;
            }
            id = liste.get(suivante[0]++);
        }
        diffuser(id, null);
    }

    // ---- envoi ----

    Annonce annonce(String id) {
        return annonces.get(id);
    }

    Set<String> ids() {
        return annonces.keySet();
    }

    List<String> rotationEcrite() {
        return rotationEcrite;
    }

    /**
     * Envoie l'annonce à tous les joueurs de ce serveur, chacun avec ses propres placeholders, ou avec ceux de
     * {@code parseur} s'il est donné (évaluée alors une seule fois). L'envoi à un joueur part sur son fil ; une
     * évaluation qui échoue pour l'un ne coupe pas les autres. Une annonce qui a une condition d'envoi ne part
     * qu'aux joueurs pour qui elle est vraie (toujours évaluée avec les placeholders de chaque joueur).
     */
    void diffuser(String id, Player parseur) {
        Annonce annonce = annonces.get(id);
        if (annonce == null) {
            return;
        }
        // Texte évalué -> composant : deux joueurs qui voient la même ligne partagent le même composant
        Map<String, Component> evalues = new ConcurrentHashMap<>();
        List<Component> commun = parseur != null ? composants(annonce, parseur, evalues) : null;
        for (Player joueur : List.copyOf(Bukkit.getOnlinePlayers())) {
            chez(joueur, id, () -> {
                if (pourLui(id, joueur)) {
                    envoyer(joueur, commun != null ? commun : composants(annonce, joueur, evalues));
                }
            });
        }
    }

    /**
     * Vrai si l'annonce peut partir à ce joueur : pas de condition d'envoi, ou condition vraie pour lui. Une condition
     * illisible n'envoie rien et est signalée une fois en console.
     */
    private boolean pourLui(String id, Player joueur) {
        String condition = conditions.get(id);
        if (condition == null) {
            return true;
        }
        try {
            return plugin.conditions().verifier(condition, joueur);
        } catch (RuntimeException e) {
            if (erreursSignalees.add(id)) {
                plugin.getLogger().warning("annonces.yml : condition de « " + id + " » illisible, l'annonce n'est envoyée à personne : " + e.getMessage());
            }
            return false;
        }
    }

    /** Envoie l'annonce à un seul joueur, avec ses placeholders, sans regarder sa condition d'envoi (envoi demandé à la main). */
    void envoyerA(Player joueur, String id) {
        Annonce annonce = annonces.get(id);
        if (annonce != null) {
            chez(joueur, id, () -> envoyer(joueur, composants(annonce, joueur, new ConcurrentHashMap<>())));
        }
    }

    /** Composants de l'annonce pour un joueur : les lignes fixes telles quelles, les autres évaluées. */
    private List<Component> composants(Annonce annonce, Player parseur, Map<String, Component> evalues) {
        List<Component> resultat = new ArrayList<>(annonce.lignes().size());
        for (Annonce.Ligne ligne : annonce.lignes()) {
            if (!ligne.dynamique()) {
                resultat.add(ligne.fixe());
                continue;
            }
            String texte = CodesCouleur.enBalises(SHCommands.placeholders(parseur, ligne.modele()));
            resultat.add(evalues.computeIfAbsent(texte, miniMessage::deserialize));
        }
        return resultat;
    }

    private void envoyer(Audience audience, List<Component> lignes) {
        for (Component ligne : lignes) {
            audience.sendMessage(ligne);
        }
        Sound joue = son;
        if (joue != null) {
            audience.playSound(joue);
        }
    }

    /** Lance la tâche sur le fil du joueur ; une erreur ne coupe pas l'envoi aux autres. */
    private void chez(Player joueur, String id, Runnable tache) {
        joueur.getScheduler().run(plugin, t -> {
            if (!joueur.isOnline()) {
                return;
            }
            try {
                tache.run();
            } catch (RuntimeException e) {
                plugin.getLogger().log(Level.WARNING, "Annonce « " + id + " » : envoi impossible à " + joueur.getName(), e);
            }
        }, null);
    }
}
