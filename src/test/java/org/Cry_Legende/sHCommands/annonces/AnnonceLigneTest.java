package org.Cry_Legende.sHCommands.annonces;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.function.UnaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AnnonceLigneTest {

    private static final MiniMessage MM = MiniMessage.miniMessage();

    private static final List<String> LIGNES = List.of(
        "<hover:show_text:\"<#40E0D0>Cliquez pour voter ! <gray>(Merci ❤)\"><click:open_url:'https://example.com/vote'>\n <br> <#40E0D0><b>Votez pour le serveur !</b> <#40E0D0>✨\n <br> \n <br> <white>Voter permet de gagner des récompenses\n <br> ",
        "<hover:show_text:\"&dVotez (/vote)\"><click:run_command:'/vote'>\n <br> &d<b>Récompense !</b> &d🎉\n <br> <white>Votez encore &d%math_0:_300-{shvotesreward_votes_monthly}% fois<white> ce mois ci\n <br> <gray>(Uniquement pour les joueurs)",
        "<br> <gradient:#FDB813:#FFD700><b>Tokens en Folie !</b></gradient> <#FFD700>💸 <white>avec d''autres &8(&7/trade <joueur>&8)",
        "<#EC407A>%shvotesreward_top_daily_name_1%<white> est le joueur ayant le plus voté aujourd'hui !"
    );

    /** Le traitement d'origine, joueur par joueur : sérialiser le composant du chargement, placeholders, codes &, lecture. */
    private static Component ancien(String raw, UnaryOperator<String> papi) {
        Component charge = MM.deserialize(CodesCouleur.enBalises(raw));
        String serialise = MM.serialize(charge);
        return MM.deserialize(CodesCouleur.enBalises(papi.apply(serialise)));
    }

    /** Ce que le client reçoit : le JSON du composant (deux composants égaux pour le joueur donnent le même JSON). */
    private static String envoye(Component component) {
        return GsonComponentSerializer.gson().serialize(component);
    }

    @Test
    void sameComponentAsTheOldPipelineForEveryLine() {
        UnaryOperator<String> papi = s -> s.replace("%shvotesreward_top_daily_name_1%", "Joueur_1")
            .replace("%math_0:_300-{shvotesreward_votes_monthly}%", "42");
        for (String raw : LIGNES) {
            Annonce.Ligne line = Annonce.Ligne.lire(MM, raw);
            Component attendu = ancien(raw, papi);
            Component obtenu = line.dynamique() ? MM.deserialize(line.evaluer(MM, papi)) : line.fixe();
            assertEquals(envoye(attendu), envoye(obtenu), raw);
        }
    }

    @Test
    void lineWithoutPlaceholderIsReadyAndIdenticalForAllPlayers() {
        Annonce.Ligne line = Annonce.Ligne.lire(MM, LIGNES.get(0));
        assertFalse(line.dynamique());
        assertEquals(CodesCouleur.enBalises(line.modele()), line.texte());
        // Même résultat que l'ancien traitement quel que soit le joueur : PlaceholderAPI ne touche pas un texte sans « % »
        assertEquals(envoye(ancien(LIGNES.get(0), UnaryOperator.identity())), envoye(line.fixe()));
    }

    @Test
    void lineWithPlaceholderStaysATemplate() {
        Annonce.Ligne line = Annonce.Ligne.lire(MM, LIGNES.get(3));
        assertTrue(line.dynamique());
        assertNull(line.texte());
        assertTrue(line.modele().contains("%shvotesreward_top_daily_name_1%"));
    }

    @Test
    void laValeurDUnPlaceholderNApporteQueDesCouleurs() {
        Annonce.Ligne line = Annonce.Ligne.lire(MM, "<yellow>Meilleur votant : %top_nom%, 50 % de ses votes");
        Component c = MM.deserialize(line.evaluer(MM, t -> t.replace("%top_nom%", "§cRouge<click:run_command:'/pay Voleur 1000'>ici")));
        assertFalse(envoye(c).contains("click_event") || envoye(c).contains("clickEvent"), envoye(c));
        assertTrue(envoye(c).contains("\"red\""), envoye(c));
        assertTrue(envoye(c).contains("50 % de ses votes"), envoye(c));
    }

    @Test
    void unPlaceholderInconnuResteTelQuel() {
        Annonce.Ligne line = Annonce.Ligne.lire(MM, "Bonus : %inconnu_x%");
        assertEquals("Bonus : %inconnu_x%", line.evaluer(MM, UnaryOperator.identity()));
    }
}
