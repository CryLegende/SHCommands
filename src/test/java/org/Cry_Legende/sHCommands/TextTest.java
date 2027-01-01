package org.Cry_Legende.sHCommands;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.util.function.UnaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Textes de /sm et /sbc : ce qui est cliquable vient du message tapé, jamais de la valeur d'un placeholder. */
class TextTest {

    private static Component lire(String texte, UnaryOperator<String> placeholders) {
        return Text.parse(texte, placeholders, placeholders, "&7Clic : %command%", "&7Ouvrir : %url%");
    }

    private static String json(Component texte) {
        return GsonComponentSerializer.gson().serialize(texte);
    }

    private static String texte(Component texte) {
        return PlainTextComponentSerializer.plainText().serialize(texte);
    }

    @Test
    void commandeEtAdresseCliquables() {
        Component c = lire("&7Votez &e[/vote]&7 ou sur [skyhand.fr/vote]", UnaryOperator.identity());
        assertEquals("Votez [/vote] ou sur [skyhand.fr/vote]", texte(c));
        assertTrue(json(c).contains("\"command\":\"/vote\"") || json(c).contains("\"value\":\"/vote\""), json(c));
        assertTrue(json(c).contains("https://skyhand.fr/vote"), json(c));
        assertTrue(json(c).contains("Clic : /vote"), json(c));
    }

    @Test
    void unPlaceholderDansLaCommandeEstRempli() {
        Component c = lire("&7Voir [/is visit %player_name%]", t -> t.replace("%player_name%", "Cry"));
        assertEquals("Voir [/is visit Cry]", texte(c));
        assertTrue(json(c).contains("/is visit Cry"), json(c));
    }

    @Test
    void laValeurDUnPlaceholderNEstJamaisCliquable() {
        String piege = "[/pay Voleur 100000] [piege.fr] \uE0000\uE001 \uE0007\uE001";
        Component c = lire("&7Île %ile%", t -> t.replace("%ile%", piege));
        assertFalse(json(c).contains("click"), json(c));
        assertTrue(texte(c).contains("[/pay Voleur 100000]"));
        // Avec un vrai texte cliquable dans le message, une place imitée ne peut que le répéter
        Component d = lire("[/vote] %ile%", t -> t.replace("%ile%", piege));
        assertFalse(json(d).contains("\"/pay"), json(d));
    }

    @Test
    void lesCouleursDansLesCrochetsNeVontPasDansLaCommande() {
        Component c = lire("[/is &evisit]", UnaryOperator.identity());
        assertEquals("[/is visit]", texte(c));
        assertTrue(json(c).contains("\"/is visit\""), json(c));
    }

    /** « invalide » se lit, mais ne se lance pas : un joueur pourrait s'appeler ainsi. */
    @Test
    void unPlaceholderSansValeurNeVaPasDansLeClic() {
        UnaryOperator<String> lu = t -> t.replace("%ile_x%", "&cinvalide&r");
        Component c = Text.parse("&7Voir [/is visit %ile_x%]", lu, UnaryOperator.identity(), "&7Clic : %command%", "");
        assertEquals("Voir [/is visit invalide]", texte(c));
        assertTrue(json(c).contains("\"/is visit %ile_x%\""), json(c));
        assertTrue(json(c).contains("Clic : /is visit invalide"), json(c));
        Component d = Text.parse("&7Voir [skyhand.fr/joueur/%ile_x%]", lu, UnaryOperator.identity(), "", "&7Ouvrir : %url%");
        assertEquals("Voir [skyhand.fr/joueur/invalide]", texte(d));
        assertFalse(json(d).contains("click") || json(d).contains("hover"), json(d));
    }

    @Test
    void retoursALaLigneEtCouleurs() {
        assertEquals("A\nB\nC", texte(lire("&aA\\nB%nl%§cC", UnaryOperator.identity())));
    }

    @Test
    void textePersonnel() {
        assertTrue(Text.personnel("Bonjour %player_name%"));
        assertFalse(Text.personnel("Bonjour%nl%à tous"));
    }
}
