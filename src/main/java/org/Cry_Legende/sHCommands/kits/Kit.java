package org.Cry_Legende.sHCommands.kits;

import java.util.List;

/**
 * Un kit de kits.yml.
 *
 * @param nom    son nom, en minuscules
 * @param delai  secondes entre deux prises ; 0 sans délai, négatif une seule fois
 * @param lignes ses objets et ses commandes, tels qu'écrits, dans l'ordre
 */
public record Kit(String nom, long delai, List<String> lignes) {

    public enum Etat { DISPONIBLE, ATTENTE, DEJA_PRIS }

    /** Où en est un joueur qui l'a pris à cette date (0 : jamais). */
    public Etat etat(long pris, long maintenant) {
        // Une date à venir (horloge reculée, fiche retouchée) ne bloque pas
        if (pris <= 0 || pris > maintenant) {
            return Etat.DISPONIBLE;
        }
        if (delai < 0) {
            return Etat.DEJA_PRIS;
        }
        return maintenant >= pris + delai * 1000 ? Etat.DISPONIBLE : Etat.ATTENTE;
    }

    /** La date retenue entre celle de la fiche du joueur et celle reprise de l'ancien système. */
    static long prise(Long fiche, long reprise) {
        if (fiche == null) {
            return reprise;
        }
        // Négative : délai remis à zéro à cette date, ce qui a été pris avant ne compte plus
        if (fiche < 0) {
            return reprise > -fiche ? reprise : 0;
        }
        return Math.max(fiche, reprise);
    }
}
