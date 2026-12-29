package org.Cry_Legende.sHCommands.commandes;

import org.Cry_Legende.sHCommands.SHCommands;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginIdentifiableCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;
import java.util.logging.Level;

/**
 * Une commande de commands-list : envoie son texte avec les placeholders du joueur visé.
 * Elle dit à quel plugin elle appartient : sans cela, Essentials ne la voit pas comme le remplaçant d'une commande de ses
 * disabled-commands, et rend le nom (/ping) à celle du serveur juste après le démarrage.
 */
final class CommandePerso extends Command implements PluginIdentifiableCommand {

    private final SHCommands plugin;
    private final SpecCommande spec;

    CommandePerso(SHCommands plugin, SpecCommande spec) {
        super(spec.name());
        this.plugin = plugin;
        this.spec = spec;
        // Bukkit retire de cette liste les alias déjà pris, elle doit donc être modifiable
        setAliases(new ArrayList<>(spec.aliases()));
        setPermission(spec.permission());
    }

    @Override
    public @NotNull Plugin getPlugin() {
        return plugin;
    }

    SpecCommande spec() {
        return spec;
    }

    @Override
    public boolean execute(@NotNull CommandSender sender, @NotNull String label, String @NotNull [] args) {
        if (spec.debug()) {
            plugin.getLogger().info("[Debug] /" + label + " par " + sender.getName() + ", " + args.length + " argument(s)");
        }

        String permission = getPermission();
        if (permission != null && !sender.hasPermission(permission)) {
            plugin.messages().send(sender, "no-permission");
            return true;
        }

        Player cible = cible(sender, args);
        if (cible == null) {
            return true;
        }
        if (spec.debug()) {
            plugin.getLogger().info("[Debug] /" + label + " : placeholders de " + cible.getName());
        }

        UnaryOperator<String> remplacer = texte -> texte.indexOf('%') < 0 ? texte : SHCommands.placeholders(cible, texte);
        for (LigneTexte ligne : spec.lines(cible != sender)) {
            try {
                sender.sendMessage(ligne.render(remplacer));
            } catch (RuntimeException e) {
                plugin.getLogger().log(Level.WARNING, "/" + label + " : ligne ignorée (" + e + ")");
            }
        }
        return true;
    }

    /** Le joueur dont on lit les placeholders, ou null après avoir répondu à l'exécutant. */
    private Player cible(CommandSender sender, String[] args) {
        if (spec.target() && args.length > 0) {
            Player cible = Bukkit.getPlayer(args[0]);
            // Un joueur masqué (vanish) pour l'exécutant est traité comme déconnecté
            if (cible == null || (sender instanceof Player voyeur && !voyeur.canSee(cible))) {
                plugin.messages().send(sender, "commandes.offline-player", "%target%", args[0].replace("&", ""));
                return null;
            }
            return cible;
        }
        if (sender instanceof Player joueur) {
            return joueur;
        }
        plugin.messages().send(sender, "commandes.console-needs-player");
        return null;
    }

    @Override
    public @NotNull List<String> tabComplete(@NotNull CommandSender sender, @NotNull String alias, String @NotNull [] args) {
        if (!spec.target() || args.length != 1) {
            return List.of();
        }
        List<String> noms = new ArrayList<>();
        for (Player joueur : Bukkit.getOnlinePlayers()) {
            boolean visible = !(sender instanceof Player voyeur) || voyeur.canSee(joueur);
            if (visible && joueur.getName().regionMatches(true, 0, args[0], 0, args[0].length())) {
                noms.add(joueur.getName());
            }
        }
        return noms;
    }
}
