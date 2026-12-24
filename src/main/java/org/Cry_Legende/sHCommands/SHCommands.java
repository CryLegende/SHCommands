package org.Cry_Legende.sHCommands;

import me.clip.placeholderapi.PlaceholderAPI;
import org.Cry_Legende.sHCommands.ArgsTitre.Durees;
import org.Cry_Legende.sHCommands.annonces.Annonces;
import org.Cry_Legende.sHCommands.annonces.AnnoncesCommande;
import org.Cry_Legende.sHCommands.commandes.Commandes;
import org.Cry_Legende.sHCommands.conditions.Conditions;
import org.Cry_Legende.sHCommands.file.FileAttente;
import org.Cry_Legende.sHCommands.tirages.Tirages;
import org.Cry_Legende.sHCommands.toasts.Toasts;
import org.Cry_Legende.socle.FichierConfig;
import org.Cry_Legende.socle.NomsJeu;
import org.Cry_Legende.socle.Socle;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;

public class SHCommands extends JavaPlugin {

    private Messages messages;
    /** Catégories de la charte des sons (section sons de config.yml), relues au rechargement. */
    private volatile Sons sons;
    /** Réglages de config.yml, complétés par les options nouvelles du jar. */
    private volatile YamlConfiguration config = new YamlConfiguration();
    /** Durées par défaut de /st et /sbt (section titres de config.yml), relues au rechargement. */
    private volatile Durees dureesTitres = new Durees(20, 20, 20);
    private Accueil accueil;
    private Rappels rappels;
    private Visibilite visibilite;
    private Conditions conditions;
    private Toasts toasts;
    private Annonces annonces;
    private Commandes commandes;
    private Tirages tirages;
    private FileAttente fileAttente;

    /** Fichiers des modules, un par module : nom du module et fichier du dossier du plugin. */
    private static final List<String[]> MODULES = List.of(
        new String[] {"conditions", "conditions.yml"},
        new String[] {"toasts", "toasts.yml"},
        new String[] {"annonces", "annonces.yml"},
        new String[] {"commandes", "commandes.yml"},
        new String[] {"tirages", "tirages.yml"},
        new String[] {"file-attente", "file-attente.yml"});

    @Override
    public void onEnable() {
        Socle.demarrer(this);
        try {
            config = FichierConfig.charger(this, "config.yml");
        } catch (IOException | InvalidConfigurationException e) {
            getLogger().log(Level.SEVERE, "config.yml illisible, valeurs du jar utilisées : " + e.getMessage());
            config = jarDefaults("config.yml");
        }
        messages = new Messages(this);
        reloadSons();
        accueil = new Accueil(this);
        rappels = new Rappels(this);
        getServer().getPluginManager().registerEvents(accueil, this);
        visibilite = new Visibilite(this, messages);
        getServer().getPluginManager().registerEvents(visibilite, this);
        getCommand("hide").setExecutor(visibilite);
        reloadAffichages();
        conditions = new Conditions(this);
        toasts = new Toasts(this);
        annonces = new Annonces(this);
        commandes = new Commandes(this);
        tirages = new Tirages(this);
        fileAttente = new FileAttente(this);
        conditions.enregistrer();
        toasts.enregistrer();
        new AnnoncesCommande(this, annonces).enregistrer();
        commandes.enregistrer();
        tirages.enregistrer();
        fileAttente.enregistrer();
        for (String[] module : MODULES) {
            appliquerModule(module[0], lireModule(module[1]));
        }
        new CommandesTitres(this, messages).register();
        EasyGive easyGive = new EasyGive(this, messages);
        easyGive.register();
        AdminCommand admin = new AdminCommand(this, messages);
        this.getCommand("shcommands").setExecutor(admin);
        this.getCommand("shcommands").setTabCompleter(admin);

        this.getCommand("sm").setExecutor(new CommandExecutor() {
            @Override
            public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
                if (!sender.hasPermission("shcommands.use")) {
                    sender.sendMessage(messages.get("no-permission"));
                    return true;
                }
                if (args.length < 2) {
                    sender.sendMessage(messages.get("sm-usage"));
                    return true;
                }
                String message = String.join(" ", args).substring(args[0].length() + 1);
                Player target = Bukkit.getPlayerExact(args[0]);
                if (target == null) {
                    sender.sendMessage(messages.get("sm-player-not-found"));
                    return true;
                }
                // Placeholders d'abord : ils peuvent eux-mêmes contenir des couleurs ou des retours à la ligne
                target.sendMessage(Text.parse(placeholders(target, message), messages.raw("click-hover"), messages.raw("link-hover")));
                return true;
            }
        });

        this.getCommand("sbc").setExecutor(new CommandExecutor() {
            @Override
            public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
                if (!sender.hasPermission("shcommands.broadcast")) {
                    sender.sendMessage(messages.get("no-permission"));
                    return true;
                }
                if (args.length == 0) {
                    sender.sendMessage(messages.get("sbc-usage"));
                    return true;
                }
                String message = String.join(" ", args);
                String hover = messages.raw("click-hover");
                String linkHover = messages.raw("link-hover");
                for (Player player : Bukkit.getOnlinePlayers()) {
                    player.sendMessage(Text.parse(placeholders(player, message), hover, linkHover));
                }
                // Copie dans la console, comme une annonce classique
                Bukkit.getConsoleSender().sendMessage(Text.parse(message, "", ""));
                return true;
            }
        });

        this.getCommand("ps").setExecutor(new CommandExecutor() {
            @Override
            public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
                if (!sender.hasPermission("shcommands.use")) {
                    sender.sendMessage(messages.get("no-permission"));
                    return true;
                }
                if (args.length < 2) {
                    sender.sendMessage(messages.get("ps-usage"));
                    return true;
                }
                Player target = Bukkit.getPlayerExact(args[0]);
                if (target == null) {
                    sender.sendMessage(messages.get("ps-player-not-found"));
                    return true;
                }
                // Une catégorie de la charte (recompense, refus...) ou un son : le volume et le pitch de la commande priment
                Sound sound;
                float volume = 1.0f; // Paramètre par défaut pour le volume
                float pitch = 1.0f;  // Paramètre par défaut pour le pitch
                Sons.Tone tone = sons.get(args[1]);
                if (tone != null) {
                    sound = tone.sound();
                    volume = tone.volume();
                    pitch = tone.pitch();
                } else {
                    sound = sound(args[1]);
                    if (sound == null) {
                        sender.sendMessage(messages.get("ps-invalid-sound"));
                        return true;
                    }
                }

                if (args.length > 2) { // Argument pour le volume
                    try {
                        volume = Float.parseFloat(args[2]);
                    } catch (NumberFormatException e) {
                        sender.sendMessage(messages.get("ps-invalid-volume"));
                        return true;
                    }
                }
                if (args.length > 3) { // Argument pour le pitch
                    try {
                        pitch = Float.parseFloat(args[3]);
                    } catch (NumberFormatException e) {
                        sender.sendMessage(messages.get("ps-invalid-pitch"));
                        return true;
                    }
                }
                // Une catégorie sans son dans la config ne joue rien
                if (sound != null) {
                    target.playSound(target.getLocation(), sound, volume, pitch);
                }
                return true;
            }
        });
        this.getCommand("ps").setTabCompleter((sender, command, alias, args) -> {
            if (!sender.hasPermission("shcommands.use")) {
                return List.of();
            }
            if (args.length == 1) {
                return null; // pseudos des joueurs
            }
            if (args.length != 2) {
                return List.of();
            }
            // Catégories de la charte d'abord, puis les sons du jeu qui commencent par ce qui est tapé
            String typed = args[1].toLowerCase(Locale.ROOT);
            List<String> found = new ArrayList<>();
            for (String name : sons.names()) {
                if (name.startsWith(typed)) {
                    found.add(name);
                }
            }
            if (!typed.isEmpty()) {
                String prefix = typed.startsWith("minecraft:") ? typed.substring("minecraft:".length()) : typed;
                int sounds = 0;
                for (NamespacedKey soundKey : (Iterable<NamespacedKey>) Registry.SOUND_EVENT.keyStream()::iterator) {
                    String key = soundKey.getKey();
                    if (key.startsWith(prefix)) {
                        found.add(key);
                        if (++sounds >= 40) {
                            break;
                        }
                    }
                }
            }
            return found;
        });
    }

    @Override
    public void onDisable() {
        if (rappels != null) {
            rappels.arreter();
        }
        if (conditions != null) {
            conditions.arreter();
        }
        if (annonces != null) {
            annonces.arreterTout();
        }
        if (commandes != null) {
            commandes.arreter();
        }
        if (fileAttente != null) {
            fileAttente.arreter();
        }
    }

    /** Textes de messages.yml. */
    public Conditions conditions() {
        return conditions;
    }

    public Messages messages() {
        return messages;
    }

    /** Un fichier de module, complété par les options nouvelles du jar ; illisible : les valeurs du jar. */
    private YamlConfiguration lireModule(String fichier) {
        try {
            YamlConfiguration config = FichierConfig.charger(this, fichier, contenus(fichier));
            // Le contenu est celui du serveur : une clé qui lui manque ne reprend jamais l'exemple du jar
            if (config.getDefaults() instanceof YamlConfiguration defauts) {
                for (String cle : contenus(fichier)) {
                    defauts.set(cle, null);
                }
            }
            return config;
        } catch (IOException | InvalidConfigurationException e) {
            getLogger().log(Level.SEVERE, fichier + " illisible, valeurs du jar utilisées : " + e.getMessage());
            return jarDefaults(fichier);
        }
    }

    /** Sections de contenu d'un fichier de module : les exemples du jar n'y sont jamais recopiés. */
    private static String[] contenus(String fichier) {
        return switch (fichier) {
            case "annonces.yml" -> new String[] {"interval_announcement_list", "announcements", "conditions"};
            case "tirages.yml" -> new String[] {"listes"};
            case "commandes.yml" -> new String[] {"commands-list"};
            default -> new String[0];
        };
    }

    private void appliquerModule(String module, YamlConfiguration config) {
        switch (module) {
            case "conditions" -> conditions.recharger(config);
            case "toasts" -> toasts.recharger(config);
            case "annonces" -> annonces.recharger(config);
            case "commandes" -> commandes.recharger(config);
            case "tirages" -> tirages.recharger(config);
            case "file-attente" -> fileAttente.recharger(config);
            default -> { }
        }
    }

    /**
     * Valide tous les fichiers {@code noms} (config.yml et messages.yml compris quand {@code tout}), puis les applique.
     * Un fichier invalide ne change rien et la réponse donne le fichier et l'erreur.
     *
     * @param modules noms des modules à relire ; vide pour tous, avec config.yml et messages.yml
     */
    void rechargerFichiers(CommandSender sender, List<String> modules) {
        surGlobal(() -> rechargerFichiersGlobal(sender, modules));
    }

    /** Lance la tâche sur le fil global : la table des commandes et les minuteries ne se touchent que de là. */
    public void surGlobal(Runnable tache) {
        if (Bukkit.isGlobalTickThread()) {
            tache.run();
        } else {
            Bukkit.getGlobalRegionScheduler().execute(this, tache);
        }
    }

    private boolean rechargerFichiersGlobal(CommandSender sender, List<String> modules) {
        boolean tout = modules.isEmpty();
        List<String> fichiers = new ArrayList<>(List.of("messages.yml"));
        if (tout) {
            fichiers.add("config.yml");
        }
        for (String[] module : MODULES) {
            if (tout || modules.contains(module[0])) {
                fichiers.add(module[1]);
            }
        }
        for (String nom : fichiers) {
            File fichier = new File(getDataFolder(), nom);
            if (!fichier.exists()) {
                continue;
            }
            try {
                new YamlConfiguration().load(fichier);
            } catch (IOException | InvalidConfigurationException e) {
                Throwable cause = e.getCause() != null ? e.getCause() : e;
                String texte = String.valueOf(cause.getMessage()).replaceAll("\\s+", " ").trim();
                if (texte.length() > 200) {
                    texte = texte.substring(0, 200) + "...";
                }
                getLogger().warning("Rechargement refusé, configuration précédente gardée (" + nom + " : " + texte + ").");
                sender.sendMessage(messages.get("admin-reload-error", "%file%", nom, "%error%", texte));
                return false;
            }
        }
        if (tout) {
            try {
                reloadConfigFile();
            } catch (IOException | InvalidConfigurationException e) {
                getLogger().warning("Rechargement refusé, configuration précédente gardée (config.yml : " + e.getMessage() + ").");
                sender.sendMessage(messages.get("admin-reload-error", "%file%", "config.yml", "%error%", String.valueOf(e.getMessage())));
                return false;
            }
            reloadSons();
            reloadAffichages();
        }
        messages.reload();
        for (String[] module : MODULES) {
            if (tout || modules.contains(module[0])) {
                appliquerModule(module[0], lireModule(module[1]));
            }
        }
        sender.sendMessage(messages.get("admin-reloaded"));
        return true;
    }

    /** Relit un seul module ({@code /ccmd reload}, {@code /shtoast reload}, {@code /msa reload}, {@code /rc reload}, {@code /qc reload}...). */
    public void rechargerModule(CommandSender sender, String module) {
        rechargerFichiers(sender, List.of(module));
    }

    /** Commandes personnalisées chargées, pour /shcommands list. */
    Commandes commandes() {
        return commandes;
    }

    @Override
    public FileConfiguration getConfig() {
        return config;
    }

    /** Relit config.yml, complété par les options nouvelles du jar ; l'ancien reste en place sur une erreur. */
    void reloadConfigFile() throws IOException, InvalidConfigurationException {
        config = FichierConfig.charger(this, "config.yml");
    }

    /** Fichier vide dont les valeurs par défaut sont celles du jar, quand le fichier du serveur est illisible. */
    YamlConfiguration jarDefaults(String name) {
        YamlConfiguration empty = new YamlConfiguration();
        InputStream in = getResource(name);
        if (in != null) {
            empty.setDefaults(YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8)));
        }
        return empty;
    }

    /** Relit la section sons de config.yml (catégories de la charte jouées par /ps). */
    void reloadSons() {
        sons = Sons.load(getConfig(), getLogger());
    }

    /**
     * Relit les sections titres (durées par défaut de /st et /sbt), accueil (titre et barre d'action à la connexion) et
     * rappels (lignes en barre d'action à intervalle régulier, minuterie relancée depuis la première ligne).
     */
    void reloadAffichages() {
        FileConfiguration c = getConfig();
        dureesTitres = new Durees(c.getInt("titres.apparition", 20), c.getInt("titres.duree", 20),
            c.getInt("titres.disparition", 20));
        accueil.recharger(c);
        rappels.recharger(c);
        visibilite.recharger(c);
    }

    /** Durées par défaut d'un titre envoyé par /st ou /sbt sans -fadein, -stay ni -fadeout. */
    Durees dureesTitres() {
        return dureesTitres;
    }

    /** Placeholders PlaceholderAPI du joueur, si le plugin est là. À appeler sur le fil du joueur. */
    public static String placeholders(Player player, String text) {
        if (text.indexOf('%') < 0 || Bukkit.getPluginManager().getPlugin("PlaceholderAPI") == null) {
            return text;
        }
        return PlaceholderAPI.setPlaceholders(player, text);
    }

    /** Son lu en commande : ancien nom (ENTITY_PLAYER_LEVELUP) ou clé (minecraft:entity.player.levelup) ; null si inconnu. */
    static Sound sound(String raw) {
        return NomsJeu.son(raw, null, null);
    }
}
