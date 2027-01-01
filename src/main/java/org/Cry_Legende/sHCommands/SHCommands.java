package org.Cry_Legende.sHCommands;

import net.kyori.adventure.text.Component;
import org.Cry_Legende.sHCommands.ArgsTitre.Durees;
import org.Cry_Legende.sHCommands.annonces.Annonces;
import org.Cry_Legende.sHCommands.annonces.AnnoncesCommande;
import org.Cry_Legende.sHCommands.commandes.Commandes;
import org.Cry_Legende.sHCommands.commun.Objets;
import org.Cry_Legende.sHCommands.equipe.Coffres;
import org.Cry_Legende.sHCommands.equipe.Donner;
import org.Cry_Legende.sHCommands.equipe.ModeDeJeu;
import org.Cry_Legende.sHCommands.equipe.Temps;
import org.Cry_Legende.sHCommands.equipe.Vu;
import org.Cry_Legende.sHCommands.jeu.Combat;
import org.Cry_Legende.sHCommands.jeu.Menu;
import org.Cry_Legende.sHCommands.jeu.Panneaux;
import org.Cry_Legende.sHCommands.jeu.ServeurPlein;
import org.Cry_Legende.sHCommands.joueurs.Chapeau;
import org.Cry_Legende.sHCommands.joueurs.Condenser;
import org.Cry_Legende.sHCommands.joueurs.Etablis;
import org.Cry_Legende.sHCommands.joueurs.Personnel;
import org.Cry_Legende.sHCommands.joueurs.Reparation;
import org.Cry_Legende.sHCommands.joueurs.Soins;
import org.Cry_Legende.sHCommands.joueurs.Vitesse;
import org.Cry_Legende.sHCommands.kits.KitAdmin;
import org.Cry_Legende.sHCommands.kits.KitCommande;
import org.Cry_Legende.sHCommands.kits.Kits;
import org.Cry_Legende.sHCommands.kits.Variables;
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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.UnaryOperator;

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
    /** Réglages de pratiques.yml : soins, vitesse, réparation, objets. */
    private volatile YamlConfiguration pratiques = new YamlConfiguration();
    private final Objets objets = new Objets();
    private Kits kits;
    private KitAdmin kitAdmin;
    private Coffres coffres;
    private Variables variablesDesKits;

    /** Fichiers des modules, un par module : nom du module et fichier du dossier du plugin. */
    private static final List<String[]> MODULES = List.of(
        new String[] {"pratiques", "pratiques.yml"},
        new String[] {"kits", "kits.yml"},
        new String[] {"conditions", "conditions.yml"},
        new String[] {"toasts", "toasts.yml"},
        new String[] {"annonces", "annonces.yml"},
        new String[] {"commandes", "commandes.yml"},
        new String[] {"tirages", "tirages.yml"},
        new String[] {"file-attente", "file-attente.yml"});

    @Override
    public void onEnable() {
        Socle.demarrer(this);
        config = auDemarrage("config.yml");
        messages = new Messages(auDemarrage("messages.yml"));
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
        enregistrerLesCommandesPratiques();
        for (String[] module : MODULES) {
            appliquerModule(module[0], auDemarrage(module[1]));
        }
        kits.charger();
        new CommandesTitres(this, messages).register();
        getCommand("giveall").setExecutor(new GiveAll(this, messages));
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
                target.sendMessage(message(target, message, messages.raw("click-hover"), messages.raw("link-hover")));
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
                // Sans placeholder, le même texte pour tous : préparé une seule fois
                Component commun = Text.personnel(message) ? null : Text.parse(message, UnaryOperator.identity(), UnaryOperator.identity(), hover, linkHover);
                for (Player player : Bukkit.getOnlinePlayers()) {
                    player.sendMessage(commun != null ? commun : message(player, message, hover, linkHover));
                }
                // Copie dans la console, comme une annonce classique
                Bukkit.getConsoleSender().sendMessage(Text.parse(message, UnaryOperator.identity(), UnaryOperator.identity(), "", ""));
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
                float volume = 1.0f;
                float pitch = 1.0f;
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

                if (args.length > 2) {
                    volume = nombre(args[2]);
                    if (Float.isNaN(volume)) {
                        sender.sendMessage(messages.get("ps-invalid-volume"));
                        return true;
                    }
                }
                if (args.length > 3) {
                    pitch = nombre(args[3]);
                    if (Float.isNaN(pitch)) {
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

    /** Les commandes du quotidien, celles de l'équipe, les kits et ce qui les entoure en jeu. */
    private void enregistrerLesCommandesPratiques() {
        var evenements = getServer().getPluginManager();
        new Etablis(this).brancher("craft", "anvil", "stonecutter", "grindstone", "trash");
        new Soins(this).brancher("heal", "feed", "ext");
        new Reparation(this).brancher("repair");
        Condenser condenser = new Condenser(this);
        condenser.brancher("condense");
        evenements.registerEvents(condenser, this);
        Vitesse vitesse = new Vitesse(this);
        vitesse.brancher("speed");
        evenements.registerEvents(vitesse, this);
        Chapeau chapeau = new Chapeau(this);
        chapeau.brancher("hat");
        evenements.registerEvents(chapeau, this);
        new Personnel(this).brancher("ptime", "pweather");
        coffres = new Coffres(this);
        coffres.brancher("enderchest", "invsee");
        evenements.registerEvents(coffres, this);
        new ModeDeJeu(this).brancher("gamemode");
        new Donner(this).brancher("item", "give");
        new Vu(this).brancher("seen");
        new Temps(this).brancher("time");
        kits = new Kits(this);
        kitAdmin = new KitAdmin(this, kits);
        new KitCommande(this, kits).brancher("kit");
        if (evenements.getPlugin("PlaceholderAPI") != null) {
            variablesDesKits = new Variables(this, kits);
            variablesDesKits.register();
        }
        evenements.registerEvents(new ServeurPlein(this), this);
        evenements.registerEvents(new Panneaux(), this);
        evenements.registerEvents(new Combat(this), this);
        evenements.registerEvents(new Menu(this, droitsDuMenu()), this);
    }

    private static Map<String, String> droitsDuMenu() {
        Map<String, String> droits = new LinkedHashMap<>();
        for (String nom : List.of("craft", "anvil", "stonecutter", "grindstone", "trash", "heal", "feed", "ext",
            "repair", "condense", "speed", "hat", "ptime", "pweather", "enderchest", "invsee", "gamemode", "item",
            "give", "seen", "time", "kit")) {
            droits.put(nom, "shcommands." + nom);
        }
        return droits;
    }

    @Override
    public void onDisable() {
        if (coffres != null) {
            coffres.arreter();
        }
        if (variablesDesKits != null) {
            variablesDesKits.unregister();
        }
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

    /** Un volume ou une hauteur tapés, NaN si ce n'est pas un nombre fini. */
    private static float nombre(String texte) {
        try {
            float valeur = Float.parseFloat(texte);
            return Float.isFinite(valeur) ? valeur : Float.NaN;
        } catch (NumberFormatException e) {
            return Float.NaN;
        }
    }

    /** Réglages de pratiques.yml. */
    public YamlConfiguration pratiques() {
        return pratiques;
    }

    /** Les noms d'objets tapés dans /give, /item et /condense. */
    public Objets objets() {
        return objets;
    }

    KitAdmin kitAdmin() {
        return kitAdmin;
    }

    /** Lance la tâche sur le fil qui tient le joueur : tout de suite s'il est déjà là. */
    public void surJoueur(Player joueur, Runnable tache) {
        if (Bukkit.isOwnedByCurrentRegion(joueur)) {
            tache.run();
        } else {
            joueur.getScheduler().execute(this, tache, null, 1L);
        }
    }

    public Conditions conditions() {
        return conditions;
    }

    /** Textes de messages.yml. */
    public Messages messages() {
        return messages;
    }

    /**
     * Un fichier du plugin, créé depuis le jar s'il manque et complété par ses options nouvelles. Le contenu est celui du
     * serveur : une clé qui lui manque ne reprend jamais l'exemple du jar.
     */
    private YamlConfiguration lire(String fichier) throws IOException, InvalidConfigurationException {
        YamlConfiguration lu = FichierConfig.charger(this, fichier, contenus(fichier));
        return sansExemples(lu, fichier);
    }

    private static YamlConfiguration sansExemples(YamlConfiguration lu, String fichier) {
        if (lu.getDefaults() instanceof YamlConfiguration defauts) {
            for (String cle : contenus(fichier)) {
                defauts.set(cle, null);
            }
        }
        return lu;
    }

    /** Un fichier lu au démarrage ; illisible : les réglages du jar, sans ses exemples d'annonces, de commandes ni de tirages. */
    private YamlConfiguration auDemarrage(String fichier) {
        try {
            return lire(fichier);
        } catch (IOException | InvalidConfigurationException e) {
            getLogger().severe(e.getMessage() + ". Réglages d'origine en attendant : corriger puis /shcommands reload.");
            YamlConfiguration vide = new YamlConfiguration();
            InputStream jar = getResource(fichier);
            if (jar != null) {
                vide.setDefaults(YamlConfiguration.loadConfiguration(new InputStreamReader(jar, StandardCharsets.UTF_8)));
            }
            return sansExemples(vide, fichier);
        }
    }

    /** Sections de contenu d'un fichier : les exemples du jar n'y sont jamais recopiés. */
    private static String[] contenus(String fichier) {
        return switch (fichier) {
            case "annonces.yml" -> new String[] {"interval_announcement_list", "announcements", "conditions"};
            case "tirages.yml" -> new String[] {"listes"};
            case "commandes.yml" -> new String[] {"commands-list"};
            case "pratiques.yml" -> new String[] {"alias-objets"};
            case "kits.yml" -> new String[] {"kits"};
            default -> new String[0];
        };
    }

    private void appliquerModule(String module, YamlConfiguration config) {
        switch (module) {
            case "pratiques" -> {
                pratiques = config;
                objets.recharger(config.getConfigurationSection("alias-objets"), getLogger());
            }
            case "kits" -> kits.recharger(config);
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
     * Lit tous les fichiers demandés, puis les applique. Un fichier illisible ne change rien et la réponse donne son nom,
     * la ligne et ce qui ne va pas.
     *
     * @param modules noms des modules à relire, avec messages.yml ; vide pour tous, avec config.yml aussi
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

    private void rechargerFichiersGlobal(CommandSender sender, List<String> modules) {
        boolean tout = modules.isEmpty();
        Map<String, YamlConfiguration> lus = new LinkedHashMap<>();
        String fichier = "messages.yml";
        try {
            lus.put(fichier, lire(fichier));
            if (tout) {
                fichier = "config.yml";
                lus.put(fichier, lire(fichier));
            }
            for (String[] module : MODULES) {
                if (tout || modules.contains(module[0])) {
                    fichier = module[1];
                    lus.put(fichier, lire(fichier));
                }
            }
        } catch (IOException | InvalidConfigurationException e) {
            // La cause dit la même chose sans le nom du fichier, que la réponse donne déjà
            Throwable cause = e.getCause() instanceof InvalidConfigurationException ? e.getCause() : e;
            getLogger().warning("Rechargement refusé, configuration précédente gardée (" + fichier + " : " + cause.getMessage() + ").");
            sender.sendMessage(messages.get("admin-reload-error", "%file%", fichier, "%error%", String.valueOf(cause.getMessage())));
            return;
        }
        messages.appliquer(lus.get("messages.yml"));
        if (tout) {
            config = lus.get("config.yml");
            reloadSons();
            reloadAffichages();
        }
        for (String[] module : MODULES) {
            YamlConfiguration lu = lus.get(module[1]);
            if (lu != null) {
                appliquerModule(module[0], lu);
            }
        }
        sender.sendMessage(messages.get("admin-reloaded"));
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

    /** Message de /sm ou /sbc pour ce joueur. */
    private static Component message(Player player, String text, String hover, String linkHover) {
        return Text.parse(text, t -> org.Cry_Legende.socle.Variables.afficher(player, t), t -> placeholders(player, t), hover, linkHover);
    }

    /**
     * Placeholders PlaceholderAPI du joueur, si le plugin est là. À appeler sur le fil du joueur. Pour une condition, un clic ou une
     * valeur à lire, où un placeholder sans valeur reste tel quel : un texte à montrer passe par {@code Variables.afficher} du socle.
     */
    public static String placeholders(Player player, String text) {
        if (text.indexOf('%') < 0 || Bukkit.getPluginManager().getPlugin("PlaceholderAPI") == null) {
            return text;
        }
        return org.Cry_Legende.socle.Variables.lire(player, text);
    }

    /** Son lu en commande : ancien nom (ENTITY_PLAYER_LEVELUP) ou clé (minecraft:entity.player.levelup) ; null si inconnu. */
    static Sound sound(String raw) {
        return NomsJeu.son(raw, null, null);
    }
}
