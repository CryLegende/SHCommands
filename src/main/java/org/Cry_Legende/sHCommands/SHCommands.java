package org.Cry_Legende.sHCommands;

import me.clip.placeholderapi.PlaceholderAPI;
import org.Cry_Legende.sHCommands.network.RemoteTargets;
import org.Cry_Legende.sHCommands.network.ShNetworkTargets;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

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

    @Override
    public void onEnable() {
        saveDefaultConfig();
        messages = new Messages(this);
        reloadSons();
        enableNetwork();
        EasyGive easyGive = new EasyGive(this, messages, remote);
        easyGive.register();
        AdminCommand admin = new AdminCommand(this, messages, easyGive);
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
                for (Sound sound : Registry.SOUND_EVENT) {
                    String key = sound.getKey().getKey();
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

    /** Relit la section sons de config.yml (catégories de la charte jouées par /ps). */
    void reloadSons() {
        sons = Sons.load(getConfig(), getLogger());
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
            getLogger().info("SHNetwork détecté : /sm, /ps et /giveall atteignent les joueurs de tout le réseau.");
        } catch (RuntimeException | LinkageError e) {
            remote = null;
            getLogger().log(Level.SEVERE, "SHNetwork présent mais inutilisable, commandes locales à ce serveur : " + e);
        }
    }

    /** Placeholders PlaceholderAPI du joueur, si le plugin est là. */
    private static String placeholders(Player player, String text) {
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") == null) {
            return text;
        }
        return PlaceholderAPI.setPlaceholders(player, text);
    }

    /** Son lu en commande : ancien nom (ENTITY_PLAYER_LEVELUP) ou clé (minecraft:entity.player.levelup). */
    static Sound sound(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String s = raw.trim();
        if (s.indexOf(':') >= 0 || s.indexOf('.') >= 0) {
            NamespacedKey key = NamespacedKey.fromString(s.toLowerCase(Locale.ROOT));
            return key == null ? null : Registry.SOUND_EVENT.get(key);
        }
        try {
            return (Sound) Sound.class.getField(s.toUpperCase(Locale.ROOT)).get(null);
        } catch (ReflectiveOperationException | ClassCastException e) {
            return null;
        }
    }
}
