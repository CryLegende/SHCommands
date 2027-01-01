package org.Cry_Legende.sHCommands.commun;

import org.Cry_Legende.socle.Proche;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

/** Retrouver un joueur connecté d'après ce qui est tapé, sans montrer ceux que l'expéditeur ne voit pas. */
public final class Joueurs {

    private Joueurs() {
    }

    public static boolean voit(CommandSender sender, Player autre) {
        return !(sender instanceof Player joueur) || joueur.equals(autre) || joueur.canSee(autre);
    }

    /** Le joueur de ce pseudo, sinon le seul dont le pseudo commence ainsi ; null si aucun ou plusieurs. */
    public static Player trouver(CommandSender sender, String nom) {
        if (nom == null || nom.isEmpty() || nom.length() > 32) {
            return null;
        }
        Player exact = Bukkit.getPlayerExact(nom);
        if (exact != null) {
            return voit(sender, exact) ? exact : null;
        }
        List<String> noms = noms(sender);
        String choisi = debut(nom, noms);
        return choisi == null ? null : Bukkit.getPlayerExact(choisi);
    }

    /** Le seul pseudo qui commence par ce qui est tapé (deux lettres au moins). */
    public static String debut(String tape, Collection<String> noms) {
        String bas = tape.toLowerCase(Locale.ROOT);
        if (bas.length() < 2) {
            return null;
        }
        String trouve = null;
        for (String nom : noms) {
            if (nom.toLowerCase(Locale.ROOT).startsWith(bas)) {
                if (trouve != null) {
                    return null;
                }
                trouve = nom;
            }
        }
        return trouve;
    }

    /** Un joueur, ou tous ceux que l'expéditeur voit avec « * » ; vide si personne. */
    public static List<Player> cibles(CommandSender sender, String nom) {
        if (nom.equals("*") || nom.equals("**")) {
            List<Player> tous = new ArrayList<>();
            for (Player joueur : Bukkit.getOnlinePlayers()) {
                if (voit(sender, joueur)) {
                    tous.add(joueur);
                }
            }
            return tous;
        }
        Player joueur = trouver(sender, nom);
        return joueur == null ? List.of() : List.of(joueur);
    }

    public static List<String> noms(CommandSender sender) {
        List<String> noms = new ArrayList<>();
        for (Player joueur : Bukkit.getOnlinePlayers()) {
            if (voit(sender, joueur)) {
                noms.add(joueur.getName());
            }
        }
        return noms;
    }

    /** Un mot d'argument avec sa faute de frappe ; le mot tapé s'il ne ressemble à aucun. */
    public static String mot(String tape, String... choix) {
        String bas = tape.toLowerCase(Locale.ROOT);
        for (String un : choix) {
            if (un.equals(bas)) {
                return un;
            }
        }
        String proche = Proche.trouver(bas, List.of(choix));
        return proche == null ? bas : proche;
    }
}
