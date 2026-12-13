package org.Cry_Legende.sHCommands.annonces;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;

import java.util.List;

/** Une annonce : ses lignes, préparées une fois au chargement de annonces.yml. */
record Annonce(String id, List<Ligne> lignes) {

    /**
     * Une ligne au format MiniMessage. Sans placeholder ({@code %...%}), le texte final et son composant sont prêts
     * dès le chargement et identiques pour tous les joueurs ; avec placeholders, seul le modèle est connu et chaque
     * joueur voit sa propre évaluation.
     *
     * @param modele modèle MiniMessage, codes &amp; déjà traduits
     * @param texte  texte final d'une ligne sans placeholder, null sinon
     * @param fixe   composant de {@code texte}, null si la ligne a des placeholders
     */
    record Ligne(String modele, String texte, Component fixe) {

        /** Prépare une ligne : codes &amp; en balises, ligne relue sous sa forme canonique, composant tout de suite sans placeholder. */
        static Ligne lire(MiniMessage miniMessage, String brute) {
            String modele = miniMessage.serialize(miniMessage.deserialize(CodesCouleur.enBalises(brute)));
            if (modele.indexOf('%') >= 0) {
                return new Ligne(modele, null, null);
            }
            String texte = CodesCouleur.enBalises(modele);
            return new Ligne(modele, texte, miniMessage.deserialize(texte));
        }

        /** Vrai si la ligne doit être évaluée pour chaque joueur. */
        boolean dynamique() {
            return fixe == null;
        }
    }
}
