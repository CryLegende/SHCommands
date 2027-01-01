package org.Cry_Legende.sHCommands.commun;

import org.Cry_Legende.sHCommands.Messages;
import org.Cry_Legende.sHCommands.SHCommands;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/** Ce que partagent les commandes des joueurs et de l'équipe : droits, textes et complétion. */
public abstract class Commande implements TabExecutor {

    protected final SHCommands plugin;

    protected Commande(SHCommands plugin) {
        this.plugin = plugin;
    }

    /** Branche cet exécuteur sur les commandes de plugin.yml. */
    public final void brancher(String... noms) {
        for (String nom : noms) {
            PluginCommand commande = plugin.getCommand(nom);
            commande.setExecutor(this);
            commande.setTabCompleter(this);
        }
    }

    /**
     * @param nom   la commande telle qu'elle est dans plugin.yml
     * @param tape  ce qui a été tapé (la commande ou un de ses alias), en minuscules et sans « shcommands: »
     */
    protected abstract void lancer(CommandSender sender, String nom, String tape, String[] args);

    /** Propositions pour le dernier mot tapé ; elles sont filtrées sur ses premières lettres. */
    protected List<String> proposer(CommandSender sender, String nom, String tape, String[] args) {
        return List.of();
    }

    @Override
    public final boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        lancer(sender, command.getName(), court(label), args);
        return true;
    }

    @Override
    public final List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 0) {
            return List.of();
        }
        String debut = args[args.length - 1].toLowerCase(Locale.ROOT);
        List<String> trouves = new ArrayList<>();
        for (String mot : proposer(sender, command.getName(), court(alias), args)) {
            if (mot.toLowerCase(Locale.ROOT).startsWith(debut)) {
                trouves.add(mot);
            }
        }
        return trouves;
    }

    static String court(String label) {
        String bas = label.toLowerCase(Locale.ROOT);
        int deuxPoints = bas.indexOf(':');
        return deuxPoints < 0 ? bas : bas.substring(deuxPoints + 1);
    }

    protected final Messages messages() {
        return plugin.messages();
    }

    protected final void dire(CommandSender sender, String cle, String... remplacements) {
        messages().send(sender, cle, remplacements);
    }

    /** Vrai si l'expéditeur a le droit ; sinon le refus est dit. */
    protected final boolean peut(CommandSender sender, String droit) {
        if (sender.hasPermission(droit)) {
            return true;
        }
        dire(sender, "joueurs.sans-droit");
        return false;
    }

    /** L'expéditeur si c'est un joueur ; sinon la console apprend que la commande se tape en jeu. */
    protected final Player soi(CommandSender sender, String commande) {
        if (sender instanceof Player joueur) {
            return joueur;
        }
        dire(sender, "joueurs.joueurs-seulement", "%commande%", "/" + commande);
        return null;
    }

    protected static List<String> mots(String... mots) {
        return Stream.of(mots).toList();
    }
}
