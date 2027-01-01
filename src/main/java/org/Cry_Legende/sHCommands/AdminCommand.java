package org.Cry_Legende.sHCommands;

import org.Cry_Legende.sHCommands.equipe.Expulser;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * /shcommands : administration du plugin. reload relit config.yml, messages.yml et les fichiers des modules
 * (shcommands.admin.reload) ; list montre les commandes personnalisées chargées (shcommands.admin.list) ; kit crée et
 * modifie les kits (shcommands.admin.kits) ; kick expulse un joueur avec un texte donné (shcommands.kick).
 */
final class AdminCommand implements TabExecutor {

    private static final List<String> SOUS_COMMANDES = List.of("reload", "list", "kit", "kick");

    private final SHCommands plugin;
    private final Messages messages;

    AdminCommand(SHCommands plugin, Messages messages) {
        this.plugin = plugin;
        this.messages = messages;
    }

    private static boolean peut(CommandSender sender, String sous) {
        return sender.hasPermission(switch (sous) {
            case "kit" -> "shcommands.admin.kits";
            case "kick" -> "shcommands.kick";
            default -> "shcommands.admin." + sous;
        });
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        List<String> permises = SOUS_COMMANDES.stream().filter(s -> peut(sender, s)).toList();
        if (permises.isEmpty()) {
            sender.sendMessage(messages.get("no-permission"));
            return true;
        }
        String sous = args.length > 0 ? args[0].toLowerCase(Locale.ROOT) : "";
        if (sous.equals("reload") && permises.contains("reload")) {
            // Les fichiers sont lus tous d'abord : si l'un est invalide, rien n'est remplacé
            plugin.rechargerFichiers(sender, List.of());
        } else if (sous.equals("list") && permises.contains("list")) {
            plugin.commandes().liste(sender);
        } else if (sous.equals("kit") && permises.contains("kit")) {
            plugin.kitAdmin().lancer(sender, Arrays.copyOfRange(args, 1, args.length));
        } else if (sous.equals("kick") && permises.contains("kick")) {
            Expulser.lancer(plugin, sender, args);
        } else {
            sender.sendMessage(messages.get("admin-usage", "%subcommands%", String.join("|", permises)));
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 1 && args[0].equalsIgnoreCase("kit") && peut(sender, "kit")) {
            return filtrer(plugin.kitAdmin().proposer(Arrays.copyOfRange(args, 1, args.length)), args[args.length - 1]);
        }
        if (args.length != 1) {
            return args.length > 1 && args[0].equalsIgnoreCase("kick") ? null : List.of();
        }
        String saisi = args[0].toLowerCase(Locale.ROOT);
        return SOUS_COMMANDES.stream().filter(s -> peut(sender, s) && s.startsWith(saisi)).toList();
    }

    private static List<String> filtrer(List<String> mots, String debut) {
        if (mots == null) {
            return null;
        }
        String bas = debut.toLowerCase(Locale.ROOT);
        return mots.stream().filter(m -> m.startsWith(bas)).toList();
    }
}
