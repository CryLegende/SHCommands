package org.Cry_Legende.sHCommands.annonces;

import org.Cry_Legende.sHCommands.SHCommands;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * /shmessageannouncer (alias /msa) : start, stop, reload, list, announce et send, chacune avec sa permission
 * ({@code shcommands.admin.annonces.<sous-commande>}, reload : {@code shcommands.admin.reload}). Tout marche depuis la
 * console.
 */
public final class AnnoncesCommande implements TabExecutor {

    private static final List<String> SOUS_COMMANDES = List.of("start", "stop", "reload", "list", "announce", "send");

    private final SHCommands plugin;
    private final Annonces annonces;

    public AnnoncesCommande(SHCommands plugin, Annonces annonces) {
        this.plugin = plugin;
        this.annonces = annonces;
    }

    /** Branche la commande ; à appeler une seule fois, au démarrage. */
    public void enregistrer() {
        PluginCommand commande = plugin.getCommand("shmessageannouncer");
        commande.setExecutor(this);
        commande.setTabCompleter(this);
    }

    private static boolean peut(CommandSender sender, String sous) {
        return sender.hasPermission(sous.equals("reload") ? "shcommands.admin.reload" : "shcommands.admin.annonces." + sous);
    }

    private String msg(String cle, String... remplacements) {
        return plugin.messages().get("annonces." + cle, remplacements);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String sous = args.length > 0 ? args[0].toLowerCase(Locale.ROOT) : "";
        if (!SOUS_COMMANDES.contains(sous)) {
            usage(sender);
            return true;
        }
        if (!peut(sender, sous)) {
            sender.sendMessage(plugin.messages().get("no-permission"));
            return true;
        }
        if (!annonces.actif() && !sous.equals("reload")) {
            sender.sendMessage(msg("inactive"));
            return true;
        }
        switch (sous) {
            case "start" -> {
                if (annonces.tourne()) {
                    sender.sendMessage(msg("already-running"));
                } else {
                    sender.sendMessage(annonces.demarrer() ? msg("started") : msg("empty-rotation"));
                }
            }
            case "stop" -> sender.sendMessage(annonces.arreter() ? msg("stopped") : msg("not-running"));
            case "reload" -> plugin.rechargerModule(sender, "annonces");
            case "list" -> liste(sender, args);
            case "announce" -> annoncer(sender, args);
            default -> envoyer(sender, args);
        }
        return true;
    }

    /** Une seule ligne d'usage, limitée aux sous-commandes que l'expéditeur peut utiliser. */
    private void usage(CommandSender sender) {
        List<String> permises = SOUS_COMMANDES.stream().filter(s -> peut(sender, s)).toList();
        sender.sendMessage(permises.isEmpty() ? plugin.messages().get("no-permission")
            : msg("usage", "%subcommands%", String.join("|", permises)));
    }

    private void liste(CommandSender sender, String[] args) {
        if (args.length < 2 || !List.of("active", "all").contains(args[1].toLowerCase(Locale.ROOT))) {
            sender.sendMessage(msg("invalid-usage", "%usage%", "list <active|all>"));
            return;
        }
        boolean actives = args[1].equalsIgnoreCase("active");
        List<String> ids = actives ? new ArrayList<>(annonces.rotationEcrite()) : new ArrayList<>(annonces.ids());
        if (!actives) {
            Collections.sort(ids);
        }
        sender.sendMessage(msg(actives ? "list-header-active" : "list-header-all"));
        if (ids.isEmpty()) {
            sender.sendMessage(msg("list-empty"));
        } else {
            ids.forEach(id -> sender.sendMessage(msg("list-entry", "%id%", id)));
        }
    }

    private void annoncer(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(msg("invalid-usage", "%usage%", "announce <id> [joueur]"));
            return;
        }
        if (annonces.annonce(args[1]) == null) {
            sender.sendMessage(msg("not-found", "%id%", args[1]));
            return;
        }
        Player parseur = null;
        if (args.length > 2) {
            parseur = Bukkit.getPlayerExact(args[2]);
            if (parseur == null) {
                parseur = Bukkit.getPlayer(args[2]);
            }
            if (parseur == null) {
                sender.sendMessage(msg("player-not-found", "%player%", args[2]));
                return;
            }
        }
        annonces.diffuser(args[1], parseur);
    }

    private void envoyer(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage(msg("invalid-usage", "%usage%", "send <joueur> <id>"));
            return;
        }
        Player cible = Bukkit.getPlayerExact(args[1]);
        if (cible == null) {
            cible = Bukkit.getPlayer(args[1]);
        }
        if (cible == null) {
            sender.sendMessage(msg("player-not-found", "%player%", args[1]));
            return;
        }
        if (annonces.annonce(args[2]) == null) {
            sender.sendMessage(msg("not-found", "%id%", args[2]));
            return;
        }
        annonces.envoyerA(cible, args[2]);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> propositions = new ArrayList<>();
        if (args.length == 1) {
            SOUS_COMMANDES.stream().filter(s -> peut(sender, s)).forEach(propositions::add);
        } else {
            String sous = args[0].toLowerCase(Locale.ROOT);
            if (!SOUS_COMMANDES.contains(sous) || !peut(sender, sous)) {
                return Collections.emptyList();
            }
            if (args.length == 2) {
                switch (sous) {
                    case "list" -> propositions.addAll(List.of("active", "all"));
                    case "send" -> Bukkit.getOnlinePlayers().forEach(p -> propositions.add(p.getName()));
                    case "announce" -> propositions.addAll(annonces.ids());
                    default -> { }
                }
            } else if (args.length == 3) {
                switch (sous) {
                    case "send" -> propositions.addAll(annonces.ids());
                    case "announce" -> Bukkit.getOnlinePlayers().forEach(p -> propositions.add(p.getName()));
                    default -> { }
                }
            }
        }
        return StringUtil.copyPartialMatches(args[args.length - 1], propositions, new ArrayList<>());
    }
}
