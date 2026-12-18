package org.Cry_Legende.sHCommands.tirages;

import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.logging.Logger;

/**
 * Les listes de tirage de tirages.yml. Une instance ne change plus après sa lecture : un rechargement en lit une
 * nouvelle et la remplace d'un coup, donc un tirage lancé depuis n'importe quel fil voit toujours des listes complètes.
 */
final class Listes {

    static final String JOUEUR = "{joueur}";
    private static final Set<String> RESERVES = Set.of("info", "reload");

    static final Listes VIDE = new Listes(Map.of(), 0);

    /** Un lot : son poids et ses commandes, dans l'ordre. */
    record Lot(int poids, List<String> commandes) {
    }

    /**
     * Une liste : tous ses lots (ceux de poids 0 compris, pour info) et le poids cumulé des lots tirables, pour un
     * tirage par recherche dichotomique.
     */
    record Liste(String nom, List<Lot> lots, List<Lot> tirables, long[] cumul, boolean veutJoueur) {

        long total() {
            return cumul.length == 0 ? 0 : cumul[cumul.length - 1];
        }

        /** Un lot au hasard selon les poids, null si aucun lot n'a de poids. */
        Lot tirer() {
            if (cumul.length == 0) {
                return null;
            }
            return tirer(ThreadLocalRandom.current().nextLong(total()) + 1);
        }

        /** Le lot qui porte le rang {@code r} (de 1 au poids total) du cumul des poids. */
        Lot tirer(long r) {
            int i = Arrays.binarySearch(cumul, r);
            return tirables.get(i >= 0 ? i : -i - 1);
        }
    }

    private final Map<String, Liste> parNom;
    private final int avertissements;

    private Listes(Map<String, Liste> parNom, int avertissements) {
        this.parNom = parNom;
        this.avertissements = avertissements;
    }

    Liste trouver(String nom) {
        return parNom.get(nom.toLowerCase(Locale.ROOT));
    }

    Collection<Liste> toutes() {
        return parNom.values();
    }

    int nombreDeLots() {
        int n = 0;
        for (Liste l : parNom.values()) {
            n += l.lots().size();
        }
        return n;
    }

    /** Lots ou listes ignorés à la lecture (détail dans la console). */
    int avertissements() {
        return avertissements;
    }

    /** Lit la section « listes ». Un lot mal écrit est ignoré avec un avertissement, le reste est chargé. */
    static Listes lire(ConfigurationSection section, Logger log) {
        if (section == null) {
            return VIDE;
        }
        Map<String, Liste> parNom = new LinkedHashMap<>();
        int avertissements = 0;
        for (String nom : section.getKeys(false)) {
            String cle = nom.toLowerCase(Locale.ROOT);
            if (RESERVES.contains(cle)) {
                log.warning("tirages.yml : liste « " + nom + " » ignorée, ce nom est celui d'une sous-commande.");
                avertissements++;
                continue;
            }
            if (parNom.containsKey(cle)) {
                log.warning("tirages.yml : liste « " + nom + " » ignorée, une liste du même nom existe déjà (majuscules mises à part).");
                avertissements++;
                continue;
            }
            List<?> brut = section.getList(nom);
            if (brut == null) {
                log.warning("tirages.yml : liste « " + nom + " » ignorée, ce n'est pas une liste de lots.");
                avertissements++;
                continue;
            }
            List<Lot> lots = new ArrayList<>(brut.size());
            for (int i = 0; i < brut.size(); i++) {
                Lot lot = lot(brut.get(i));
                if (lot == null) {
                    log.warning("tirages.yml : liste « " + nom + " », lot n°" + (i + 1)
                        + " ignoré, il faut un « poids » entier positif ou nul et des « commandes ».");
                    avertissements++;
                } else {
                    lots.add(lot);
                }
            }
            parNom.put(cle, liste(nom, lots));
        }
        return new Listes(Collections.unmodifiableMap(parNom), avertissements);
    }

    private static Liste liste(String nom, List<Lot> lots) {
        List<Lot> tirables = new ArrayList<>(lots.size());
        boolean veutJoueur = false;
        for (Lot lot : lots) {
            if (lot.poids() > 0) {
                tirables.add(lot);
            }
            for (String c : lot.commandes()) {
                veutJoueur |= c.contains(JOUEUR);
            }
        }
        long[] cumul = new long[tirables.size()];
        long somme = 0;
        for (int i = 0; i < cumul.length; i++) {
            somme += tirables.get(i).poids();
            cumul[i] = somme;
        }
        return new Liste(nom, List.copyOf(lots), List.copyOf(tirables), cumul, veutJoueur);
    }

    private static Lot lot(Object brut) {
        if (!(brut instanceof Map<?, ?> m) || !(m.get("poids") instanceof Number p)) {
            return null;
        }
        long poids = p.longValue();
        if (poids < 0 || poids > Integer.MAX_VALUE || p.doubleValue() != poids) {
            return null;
        }
        List<String> commandes = new ArrayList<>();
        Object c = m.get("commandes");
        if (c instanceof String s) {
            ajouter(commandes, s);
        } else if (c instanceof List<?> liste) {
            for (Object o : liste) {
                if (o != null) {
                    ajouter(commandes, o.toString());
                }
            }
        }
        return commandes.isEmpty() ? null : new Lot((int) poids, List.copyOf(commandes));
    }

    private static void ajouter(List<String> commandes, String commande) {
        String c = commande.strip();
        if (c.startsWith("/")) {
            c = c.substring(1);
        }
        if (!c.isEmpty()) {
            commandes.add(c);
        }
    }
}
