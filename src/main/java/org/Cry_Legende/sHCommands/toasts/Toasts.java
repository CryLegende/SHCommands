package org.Cry_Legende.sHCommands.toasts;

import org.Cry_Legende.sHCommands.SHCommands;
import org.Cry_Legende.socle.NomsJeu;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabExecutor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;

/**
 * /shtoast : une notification de type progrès (le « toast » du coin de l'écran) pour un joueur ou pour tout le serveur.
 * <pre>/shtoast &lt;item&gt; &lt;TASK|GOAL|CHALLENGE&gt; &lt;joueur|global&gt; &lt;message&gt;</pre>
 * Le dessin du toast passe par PacketEvents ({@link ToastPaquets}), chargé seulement quand le module est allumé.
 */
public final class Toasts implements TabExecutor {

    private static final String DROIT = "shcommands.toast";
    private static final String DROIT_RELOAD = "shcommands.admin.reload";
    private static final List<String> CADRES = List.of("TASK", "GOAL", "CHALLENGE");

    private final SHCommands plugin;
    private volatile boolean actif;

    public Toasts(SHCommands plugin) {
        this.plugin = plugin;
    }

    /** Branche la commande ; à appeler une seule fois, au démarrage. */
    public void enregistrer() {
        PluginCommand commande = plugin.getCommand("shtoast");
        commande.setExecutor(this);
        commande.setTabCompleter(this);
    }

    /** Relit toasts.yml. Sans PacketEvents, le module reste éteint et le dit une fois. */
    public void recharger(ConfigurationSection config) {
        boolean voulu = config.getBoolean("actif", true);
        if (voulu && !Bukkit.getPluginManager().isPluginEnabled("packetevents")) {
            plugin.getLogger().warning("toasts.yml : PacketEvents n'est pas installé, /shtoast reste éteint.");
            voulu = false;
        }
        actif = voulu;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission(DROIT_RELOAD)) {
                sender.sendMessage(plugin.messages().get("no-permission"));
            } else {
                plugin.rechargerModule(sender, "toasts");
            }
            return true;
        }
        if (!sender.hasPermission(DROIT)) {
            // Seul le droit de recharger : la ligne d'usage ne montre que cette forme
            sender.sendMessage(sender.hasPermission(DROIT_RELOAD) ? usage(sender) : plugin.messages().get("no-permission"));
            return true;
        }
        if (!actif) {
            sender.sendMessage(plugin.messages().get("toast.unavailable"));
            return true;
        }
        if (args.length < 4) {
            sender.sendMessage(usage(sender));
            return true;
        }

        Material materiau = NomsJeu.materiau(args[0], null, null);
        if (materiau == null || !materiau.isItem()) {
            sender.sendMessage(plugin.messages().get("toast.invalid-item", "%item%", args[0]));
            return true;
        }
        String cadre = args[1].toUpperCase(Locale.ROOT);
        if (!CADRES.contains(cadre) || !ToastPaquets.cadreConnu(cadre)) {
            sender.sendMessage(plugin.messages().get("toast.invalid-type", "%type%", cadre));
            return true;
        }
        String message = String.join(" ", Arrays.copyOfRange(args, 3, args.length));

        List<Player> joueurs = new ArrayList<>();
        if (args[2].equalsIgnoreCase("global")) {
            if (Bukkit.getOnlinePlayers().isEmpty()) {
                sender.sendMessage(plugin.messages().get("toast.nobody-online"));
                return true;
            }
            joueurs.addAll(Bukkit.getOnlinePlayers());
        } else {
            Player joueur = Bukkit.getPlayerExact(args[2]);
            if (joueur == null) {
                joueur = Bukkit.getPlayer(args[2]);
            }
            if (joueur == null) {
                sender.sendMessage(plugin.messages().get("toast.player-not-found", "%player%", args[2]));
                return true;
            }
            joueurs.add(joueur);
        }

        try {
            ToastPaquets.envoyer(plugin, joueurs, materiau, cadre, message);
            // Depuis la console (récompenses, quêtes), seules les erreurs s'affichent
            if (sender instanceof Player) {
                sender.sendMessage(plugin.messages().get("toast.sent"));
            }
        } catch (Throwable t) {
            sender.sendMessage(plugin.messages().get("toast.internal-error"));
            plugin.getLogger().log(Level.SEVERE, "Toast : erreur à l'envoi", t);
        }
        return true;
    }

    /** Les formes de la commande que l'expéditeur a le droit d'utiliser, sur une seule ligne. */
    private String usage(CommandSender sender) {
        List<String> formes = new ArrayList<>();
        if (sender.hasPermission(DROIT)) {
            formes.add(plugin.messages().get("toast.usage-send"));
        }
        if (sender.hasPermission(DROIT_RELOAD)) {
            formes.add(plugin.messages().get("toast.usage-reload"));
        }
        return plugin.messages().get("toast.usage", "%commands%", String.join(plugin.messages().get("toast.usage-separator"), formes));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        boolean envoi = sender.hasPermission(DROIT);
        boolean reload = sender.hasPermission(DROIT_RELOAD);
        if (!envoi && !reload) {
            return Collections.emptyList();
        }
        String saisi = args[args.length - 1].toLowerCase(Locale.ROOT);
        List<String> propositions = new ArrayList<>();
        if (args.length == 1) {
            if (reload) {
                propositions.add("reload");
            }
            if (envoi) {
                for (Material materiau : Material.values()) {
                    if (materiau.isItem()) {
                        propositions.add(materiau.name().toLowerCase(Locale.ROOT));
                    }
                }
            }
        } else if (envoi && args.length == 2) {
            CADRES.forEach(c -> propositions.add(c.toLowerCase(Locale.ROOT)));
        } else if (envoi && args.length == 3) {
            propositions.add("global");
            Bukkit.getOnlinePlayers().forEach(p -> propositions.add(p.getName()));
        }
        propositions.removeIf(p -> !p.toLowerCase(Locale.ROOT).startsWith(saisi));
        Collections.sort(propositions);
        return propositions;
    }
}
