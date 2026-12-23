package org.Cry_Legende.sHCommands.file;

import java.util.ArrayDeque;
import java.util.Queue;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Des demandes finies dans l'ordre où elles arrivent. Certaines attendent de savoir si leur joueur est déjà venu, ce qui se
 * lit hors du fil principal : elles retiennent celles d'après jusqu'à leur réponse.
 *
 * @param <T> une demande
 */
final class Demandes<T> {

    private static final class Place<T> {
        final T demande;
        /** null tant que la réponse n'est pas arrivée. */
        volatile Boolean dejaVenu;

        Place(T demande, Boolean dejaVenu) {
            this.demande = demande;
            this.dejaVenu = dejaVenu;
        }
    }

    private final Queue<Place<T>> places = new ArrayDeque<>();
    private final BiConsumer<T, Boolean> finir;

    /** @param finir la fin d'une demande, avec « le joueur est déjà venu » ; appelée par {@link #ajouter} et {@link #avancer} */
    Demandes(BiConsumer<T, Boolean> finir) {
        this.finir = finir;
    }

    /** Une demande dont le joueur est connu : finie tout de suite si aucune n'attend devant elle. */
    synchronized void ajouter(T demande) {
        places.add(new Place<>(demande, true));
        avancer();
    }

    /** Une demande qui attend sa réponse : à donner à ce qui est rendu, puis {@link #avancer}. */
    synchronized Consumer<Boolean> attendre(T demande) {
        Place<T> place = new Place<>(demande, null);
        places.add(place);
        return dejaVenu -> place.dejaVenu = dejaVenu;
    }

    /** Finit les demandes du début de la file qui ont leur réponse. Une fin en erreur n'arrête pas les suivantes. */
    synchronized void avancer() {
        RuntimeException erreur = null;
        while (!places.isEmpty() && places.peek().dejaVenu != null) {
            Place<T> place = places.poll();
            try {
                finir.accept(place.demande, place.dejaVenu);
            } catch (RuntimeException e) {
                if (erreur == null) {
                    erreur = e;
                } else {
                    erreur.addSuppressed(e);
                }
            }
        }
        if (erreur != null) {
            throw erreur;
        }
    }

    /** À l'arrêt : les demandes qui restent sont finies autrement, sans attendre leur réponse (« lire » la donne sur place). */
    synchronized void terminer(Predicate<T> lire, BiConsumer<T, Boolean> fin) {
        Place<T> place;
        while ((place = places.poll()) != null) {
            Boolean dejaVenu = place.dejaVenu;
            fin.accept(place.demande, dejaVenu != null ? dejaVenu : lire.test(place.demande));
        }
    }
}
