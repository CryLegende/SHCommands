package org.Cry_Legende.sHCommands;

import me.clip.placeholderapi.PlaceholderAPI;
import org.Cry_Legende.sHCommands.ArgsTitre.Durees;
import org.Cry_Legende.sHCommands.network.RemoteTargets;
import org.Cry_Legende.sHCommands.network.ShNetworkTargets;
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
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;

public class SHCommands extends JavaPlugin {

    private Messages messages;
    /** Joueurs des autres serveurs du réseau ; null sans SHNetwork. */
    private RemoteTargets remote;
    /** Catégories de la charte des sons (section sons de config.yml), relues au rechargement. */
    private volatile Sons sons;
    /** Réglages de config.yml, complétés par les options nouvelles du jar. */
    private volatile YamlConfiguration config = new YamlConfiguration();
    /** Durées par défaut de /st et /sbt (section titres de config.yml), relues au rechargement. */
    private volatile Durees dureesTitres = new Durees(20, 20, 20);
    private Accueil accueil;
    private Rappels rappels;

    @Override
    public void onEnable() {
        try {
            config = FichierConfig.charger(this, "config.yml");
        } catch (IOException | InvalidConfigurationException e) {
            getLogger().log(Level.SEVERE, "config.yml illisible, valeurs du jar utilisées : " + e.getMessage());
            config = jarDefaults("config.yml");
        }
        messages = new Messages(this);
        reloadSons();
        enableNetwork();
        accueil = new Accueil(this);
        rappels = new Rappels(this);
        getServer().getPluginManager().registerEvents(accueil, this);
        reloadAffichages();
        new CommandesTitres(this, messages, remote).register();
        EasyGive easyGive = new EasyGive(this, messages, remote);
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
                    if (remote == null || !remote.relay(args[0], name -> "sm " + name + " " + message)) {
                        sender.sendMessage(messages.get("sm-player-not-found"));
                    }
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
                if (remote != null) {
                    remote.broadcast(name -> "sm " + name + " " + message);
                }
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
                boolean here = target != null;
                if (!here && (remote == null || !remote.knows(args[0]))) {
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
                if (!here) {
                    // Le son est contrôlé ici, joué par le serveur du joueur
                    String rest = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
                    if (!remote.relay(args[0], name -> "ps " + name + " " + rest)) {
                        sender.sendMessage(messages.get("ps-player-not-found"));
                    }
                    return true;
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
    }

    /** Durées par défaut d'un titre envoyé par /st ou /sbt sans -fadein, -stay ni -fadeout. */
    Durees dureesTitres() {
        return dureesTitres;
    }

    /**
     * Passe en mode réseau si SHNetwork est installé et 'reseau.actif' est vrai. La classe qui touche à SHNetwork
     * n'est résolue qu'ici : sans lui, rien n'est chargé et les commandes restent locales.
     */
    private void enableNetwork() {
        if (!getConfig().getBoolean("reseau.actif", true)) return;
        if (!Bukkit.getPluginManager().isPluginEnabled("SHNetwork")) return;
        try {
            remote = ShNetworkTargets.open();
            getLogger().info("SHNetwork détecté : /sm, /st, /sa, /ps et /giveall atteignent les joueurs de tout le réseau.");
        } catch (RuntimeException | LinkageError e) {
            remote = null;
            getLogger().log(Level.SEVERE, "SHNetwork présent mais inutilisable, commandes locales à ce serveur : " + e);
        }
    }

    /** Placeholders PlaceholderAPI du joueur, si le plugin est là. À appeler sur le fil du joueur. */
    static String placeholders(Player player, String text) {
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
