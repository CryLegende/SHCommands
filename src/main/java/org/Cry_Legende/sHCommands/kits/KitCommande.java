package org.Cry_Legende.sHCommands.kits;

import org.Cry_Legende.sHCommands.SHCommands;
import org.Cry_Legende.sHCommands.commun.Commande;
import org.Cry_Legende.sHCommands.commun.Joueurs;
import org.Cry_Legende.socle.Proche;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** /kit [nom] [joueur] et /kits : la liste des kits, ou un kit. */
public final class KitCommande extends Commande {

    private final Kits kits;

    public KitCommande(SHCommands plugin, Kits kits) {
        super(plugin);
        this.kits = kits;
    }

    @Override
    protected void lancer(CommandSender sender, String nom, String tape, String[] args) {
        if (!peut(sender, "shcommands.kit")) {
            return;
        }
        if (args.length == 0) {
            if (sender instanceof Player joueur) {
                plugin.surJoueur(joueur, () -> lister(joueur));
            } else {
                dire(sender, "kits.liste", "%kits%", String.join(", ", kits.tous().keySet()));
            }
            return;
        }
        // Un menu ou la console nomme parfois plusieurs kits d'un coup : « a,b »
        List<Kit> demandes = new ArrayList<>();
        for (String mot : args[0].split(",")) {
            Kit kit = kits.kit(mot);
            if (kit == null) {
                inconnu(sender, mot, tape, args);
                return;
            }
            demandes.add(kit);
        }
        boolean autre = args.length > 1 && (!(sender instanceof Player) || sender.hasPermission("shcommands.kit.others"));
        if (autre) {
            Player cible = Joueurs.trouver(sender, args[1]);
            if (cible == null) {
                dire(sender, "joueurs.introuvable");
                return;
            }
            plugin.surJoueur(cible, () -> demandes.forEach(kit -> {
                if (sender instanceof Player) {
                    // Un joueur de l'équipe qui offre un kit doit l'avoir lui-même
                    if (!sender.hasPermission(Kits.droit(kit))) {
                        dire(sender, "kits.autre-grade");
                        return;
                    }
                }
                kits.donner(sender, cible, kit);
            }));
            return;
        }
        Player joueur = soi(sender, tape);
        if (joueur != null) {
            plugin.surJoueur(joueur, () -> demandes.forEach(kit -> kits.prendre(joueur, kit)));
        }
    }

    /** Une faute de frappe avec une seule réponse proche est comprise ; sinon les noms proches sont proposés. */
    private void inconnu(CommandSender sender, String mot, String tape, String[] args) {
        List<String> noms = permis(sender);
        String proche = Proche.trouver(mot, noms);
        if (proche != null && sender instanceof Player joueur && args.length == 1) {
            // Redit comme si le joueur l'avait tapé : le menu du kit, s'il y en a un, s'ouvre
            plugin.surJoueur(joueur, () -> joueur.chat("/" + tape + " " + proche));
            return;
        }
        dire(sender, "kits.inconnu");
        List<String> proposes = Proche.proposer(mot, noms, 3);
        if (!proposes.isEmpty()) {
            dire(sender, "kits.proposition", "%kits%", String.join(", ", proposes));
        }
    }

    private List<String> permis(CommandSender sender) {
        return kits.tous().values().stream()
            .filter(kit -> !(sender instanceof Player) || sender.hasPermission(Kits.droit(kit)))
            .map(Kit::nom).toList();
    }

    /** Les kits du joueur ; ceux qu'il doit encore attendre sont barrés. */
    private void lister(Player joueur) {
        List<String> noms = new ArrayList<>();
        for (Kit kit : kits.tous().values()) {
            if (!joueur.hasPermission(Kits.droit(kit))) {
                continue;
            }
            String nom = kit.nom().substring(0, 1).toUpperCase(Locale.ROOT) + kit.nom().substring(1);
            noms.add(kits.etat(joueur, kit) == Kit.Etat.DISPONIBLE ? nom
                : messages().get("kits.en-attente", "%kit%", nom));
        }
        if (noms.isEmpty()) {
            dire(joueur, "kits.aucun");
        } else {
            dire(joueur, "kits.liste", "%kits%", String.join(messages().get("kits.separateur"), noms));
        }
    }

    @Override
    protected List<String> proposer(CommandSender sender, String nom, String tape, String[] args) {
        if (args.length == 1) {
            return permis(sender);
        }
        return args.length == 2 && sender.hasPermission("shcommands.kit.others") ? Joueurs.noms(sender) : List.of();
    }
}
