package org.Cry_Legende.sHCommands.equipe;

import net.luckperms.api.LuckPermsProvider;
import org.Cry_Legende.sHCommands.SHCommands;
import org.Cry_Legende.sHCommands.commun.Commande;
import org.Cry_Legende.sHCommands.commun.Ecart;
import org.Cry_Legende.sHCommands.commun.Joueurs;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

/** /seen <joueur> : en ligne depuis quand, ou parti depuis quand. */
public final class Vu extends Commande {

    private static final Pattern PSEUDO = Pattern.compile("[A-Za-z0-9_.*]{1,20}");

    public Vu(SHCommands plugin) {
        super(plugin);
    }

    @Override
    protected void lancer(CommandSender sender, String nom, String tape, String[] args) {
        if (!peut(sender, "shcommands.seen")) {
            return;
        }
        if (args.length == 0 || !PSEUDO.matcher(args[0]).matches()) {
            dire(sender, "equipe.vu.usage", "%commande%", tape);
            return;
        }
        Player connecte = Joueurs.trouver(sender, args[0]);
        if (connecte != null) {
            dire(sender, "equipe.vu.en-ligne", "%joueur%", connecte.getName(), "%temps%",
                Ecart.texte(messages(), System.currentTimeMillis(), connecte.getLastLogin()));
            return;
        }
        // La fiche d'un joueur parti se lit sur le disque, et son pseudo peut demander la base : hors du fil du serveur
        String pseudo = args[0];
        Bukkit.getAsyncScheduler().runNow(plugin, tache -> chercher(sender, pseudo));
    }

    private void chercher(CommandSender sender, String pseudo) {
        OfflinePlayer joueur = Bukkit.getOfflinePlayerIfCached(pseudo);
        if (joueur == null && Bukkit.getPluginManager().isPluginEnabled("LuckPerms")) {
            UUID id = LuckPermsProvider.get().getUserManager().lookupUniqueId(pseudo).join();
            if (id != null) {
                joueur = Bukkit.getOfflinePlayer(id);
            }
        }
        if (joueur == null || !joueur.hasPlayedBefore()) {
            dire(sender, "joueurs.jamais-venu", "%joueur%", pseudo);
            return;
        }
        Player connecte = joueur.getPlayer();
        // Un membre de l'équipe caché passe pour parti depuis sa connexion
        long depuis = connecte != null ? connecte.getLastLogin() : joueur.getLastSeen();
        dire(sender, "equipe.vu.hors-ligne", "%joueur%", joueur.getName() == null ? pseudo : joueur.getName(),
            "%temps%", Ecart.texte(messages(), System.currentTimeMillis(), depuis));
    }

    @Override
    protected List<String> proposer(CommandSender sender, String nom, String tape, String[] args) {
        return args.length == 1 ? Joueurs.noms(sender) : List.of();
    }
}
