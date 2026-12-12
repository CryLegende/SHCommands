package org.Cry_Legende.sHCommands;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Lecture des arguments de /st, /sbt, /sa et /sba. Rien ici ne touche à Bukkit : le découpage se teste seul.
 */
final class ArgsTitre {

    /** Une option de tête : -silent, -stay=60, -fadein=10... Un -mot suivi d'un = et d'une valeur, ou seul. */
    private static final Pattern OPTION = Pattern.compile("-[A-Za-z][A-Za-z0-9_]*(?:=.*)?");
    /** Les trois façons d'écrire un retour à la ligne : \n tapé, vrai retour à la ligne (YAML entre guillemets) et %nl%. */
    private static final Pattern RETOUR = Pattern.compile("\\\\n|\r?\n|%nl%");

    private ArgsTitre() {
    }

    /** Temps d'affichage d'un titre, en ticks (20 par seconde). Jamais négatif. */
    record Durees(int apparition, int duree, int disparition) {
        Durees {
            apparition = Math.max(0, apparition);
            duree = Math.max(0, duree);
            disparition = Math.max(0, disparition);
        }
    }

    /**
     * Ce que donnent les options de tête.
     *
     * @param durees durées après les options -fadein, -stay et -fadeout (celles par défaut pour les absentes)
     * @param suite  indice du premier argument qui n'est pas une option
     */
    record Options(Durees durees, int suite) {
    }

    /** Titre et sous-titre, bruts. Le sous-titre est vide quand rien ne suit le retour à la ligne. */
    record Parties(String titre, String sousTitre) {
    }

    /**
     * Lit les options placées avant le joueur ou le texte. -fadein, -stay et -fadeout (en ticks) règlent les durées,
     * toute autre option (-silent...) est acceptée et ignorée, comme une valeur qui n'est pas un nombre.
     */
    static Options options(String[] args, Durees defauts) {
        int apparition = defauts.apparition();
        int duree = defauts.duree();
        int disparition = defauts.disparition();
        int i = 0;
        while (i < args.length && OPTION.matcher(args[i]).matches()) {
            String option = args[i];
            int egal = option.indexOf('=');
            if (egal > 0) {
                Integer valeur = entier(option.substring(egal + 1));
                if (valeur != null) {
                    switch (option.substring(1, egal).toLowerCase(Locale.ROOT)) {
                        case "fadein" -> apparition = valeur;
                        case "stay" -> duree = valeur;
                        case "fadeout" -> disparition = valeur;
                        default -> {
                        }
                    }
                }
            }
            i++;
        }
        return new Options(new Durees(apparition, duree, disparition), i);
    }

    /**
     * Sépare le titre du sous-titre au premier retour à la ligne. Rien après lui : le titre seul. Un titre vide devant
     * un sous-titre est permis. Ce qui suit un deuxième retour à la ligne n'est pas affiché.
     */
    static Parties parties(String texte) {
        String[] morceaux = RETOUR.split(texte);
        String titre = morceaux.length > 0 ? morceaux[0] : "";
        String sousTitre = morceaux.length > 1 ? morceaux[1] : "";
        return new Parties(titre, sousTitre);
    }

    /** Texte d'une barre d'action, qui n'a qu'une ligne : chaque retour à la ligne devient une espace. */
    static String uneLigne(String texte) {
        return RETOUR.matcher(texte).replaceAll(" ");
    }

    /** Les vrais retours à la ligne deviennent %nl%, pour qu'une commande envoyée à un autre serveur tienne sur une ligne. */
    static String enUneLigne(String texte) {
        return texte.replaceAll("\r?\n", "%nl%");
    }

    private static Integer entier(String texte) {
        try {
            return Math.max(0, Integer.parseInt(texte.trim()));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
