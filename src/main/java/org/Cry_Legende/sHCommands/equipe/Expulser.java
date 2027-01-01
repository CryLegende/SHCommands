package org.Cry_Legende.sHCommands.equipe;

import org.Cry_Legende.sHCommands.SHCommands;
import org.Cry_Legende.sHCommands.commun.Joueurs;
import org.Cry_Legende.socle.Couleurs;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Arrays;

/** /shcommands kick <joueur> <message> : expulse avec le texte donné tel quel, pour les menus. */
public final class Expulser {

    private Expulser() {
    }

    public static void lancer(SHCommands plugin, CommandSender sender, String[] args) {
        if (args.length < 3) {
            plugin.messages().send(sender, "equipe.expulsion.usage");
            return;
        }
        Player cible = Joueurs.trouver(sender, args[1]);
        if (cible == null) {
            plugin.messages().send(sender, "joueurs.introuvable");
            return;
        }
        String message = String.join(" ", Arrays.copyOfRange(args, 2, args.length))
            .replace("\\n", "\n").replace('|', '\n');
        plugin.surJoueur(cible, () -> cible.kick(Couleurs.composant(message)));
    }
}
