package org.Cry_Legende.sHCommands.equipe;

import org.Cry_Legende.sHCommands.SHCommands;
import org.Cry_Legende.sHCommands.commun.Commande;
import org.Cry_Legende.sHCommands.commun.Joueurs;
import org.Cry_Legende.sHCommands.commun.Objets;
import org.Cry_Legende.socle.Dons;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * /give <joueur> <objet> [quantité] [détails] et /item (/i) pour soi. Sans quantité, un seul objet. Les écritures du jeu
 * (@a, objet[composants]) partent à /minecraft:give.
 */
public final class Donner extends Commande {

    public Donner(SHCommands plugin) {
        super(plugin);
    }

    @Override
    protected void lancer(CommandSender sender, String nom, String tape, String[] args) {
        if (!peut(sender, "shcommands." + nom)) {
            return;
        }
        boolean pourSoi = nom.equals("item");
        int rang = pourSoi ? 0 : 1;
        if (!pourSoi && (args.length > 0 && args[0].startsWith("@") || args.length > 1 && args[1].indexOf('[') >= 0)) {
            Bukkit.dispatchCommand(sender, "minecraft:give " + String.join(" ", args));
            return;
        }
        if (args.length <= rang) {
            dire(sender, "equipe.donner." + (pourSoi ? "usage-item" : "usage-give"), "%commande%", tape);
            return;
        }
        Player cible;
        if (pourSoi) {
            cible = soi(sender, tape);
            if (cible == null) {
                return;
            }
        } else {
            cible = Joueurs.trouver(sender, args[0]);
            if (cible == null) {
                dire(sender, "joueurs.introuvable");
                return;
            }
        }
        Material genre = plugin.objets().trouver(args[rang]);
        if (genre == null) {
            dire(sender, "joueurs.objet-inconnu", "%nom%", args[rang]);
            return;
        }
        int quantite = 1;
        int details = rang + 1;
        if (args.length > details) {
            try {
                quantite = Integer.parseInt(args[details]);
                details++;
            } catch (NumberFormatException e) {
                // Pas un nombre : ce sont déjà les détails
            }
        }
        int maximum = plugin.pratiques().getInt("objets.quantite-maximum", 6400);
        if (quantite < 1 || quantite > maximum) {
            dire(sender, "equipe.donner.quantite", "%maximum%", String.valueOf(maximum));
            return;
        }
        ItemStack objet = new ItemStack(genre, quantite);
        String incompris = Objets.detailler(objet, args, details);
        if (incompris != null) {
            dire(sender, "equipe.donner.detail-inconnu", "%detail%", incompris);
            return;
        }
        String lisible = genre.getKey().getKey().replace('_', ' ');
        Player recoit = cible;
        int combien = quantite;
        plugin.surJoueur(recoit, () -> {
            dire(sender, pourSoi ? "equipe.donner.item" : "equipe.donner.give", "%quantite%", String.valueOf(combien),
                "%objet%", lisible, "%joueur%", recoit.getName());
            Dons.donner(recoit, objet);
        });
    }

    @Override
    protected List<String> proposer(CommandSender sender, String nom, String tape, String[] args) {
        int rang = nom.equals("item") ? 1 : 2;
        if (nom.equals("give") && args.length == 1) {
            return Joueurs.noms(sender);
        }
        if (args.length == rang) {
            String debut = args[args.length - 1].toLowerCase(Locale.ROOT);
            return List.copyOf(plugin.objets().noms(debut));
        }
        return args.length == rang + 1 ? Arrays.asList("1", "16", "64") : List.of();
    }
}
