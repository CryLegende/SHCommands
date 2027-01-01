package org.Cry_Legende.sHCommands.annonces;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.Cry_Legende.socle.Variables;

import java.util.List;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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

        /** %identifiant_paramètres%, comme PlaceholderAPI les reconnaît : « 50 % de 100 % » n'en est pas un. */
        private static final Pattern PLACEHOLDER = Pattern.compile("%[^%\\s_]+_[^%]*%");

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

        /**
         * Texte MiniMessage d'une ligne à placeholders pour un joueur. La valeur d'un placeholder n'apporte que des couleurs
         * (codes &amp; ou §) : ses balises s'affichent telles quelles, un pseudo ou un nom d'île ne rend rien cliquable. Un
         * placeholder sans valeur s'affiche « invalide », sauf dans une commande à cliquer.
         *
         * @param placeholders remplace les placeholders d'un texte
         */
        String evaluer(MiniMessage miniMessage, UnaryOperator<String> placeholders) {
            StringBuilder texte = new StringBuilder();
            Matcher m = PLACEHOLDER.matcher(modele);
            while (m.find()) {
                String valeur = placeholders.apply(m.group());
                m.appendReplacement(texte, "");
                if (valeur.equals(m.group())) {
                    Variables.invalide(texte, valeur);
                } else {
                    texte.append(miniMessage.escapeTags(valeur.replace('§', '&')));
                }
            }
            // « invalide » s'écrit avec des § quand aucune couleur ne vient avant lui, et MiniMessage refuse ce signe
            return CodesCouleur.enBalises(m.appendTail(texte).toString().replace('§', '&'));
        }
    }
}
