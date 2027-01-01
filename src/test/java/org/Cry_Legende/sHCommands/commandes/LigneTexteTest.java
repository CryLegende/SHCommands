package org.Cry_Legende.sHCommands.commandes;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LigneTexteTest {

    private static final Logger LOG = Logger.getLogger("test");

    private static String texte(Component c) {
        return PlainTextComponentSerializer.plainText().serialize(c);
    }

    @Test
    void texteSimpleAvecCodesEtPlaceholders() {
        LigneTexte ligne = LigneTexte.parse("&7Ping : &e%player_ping% ms", LOG, "test");
        assertEquals("Ping : 42 ms", texte(ligne.render(t -> t.replace("%player_ping%", "42"), t -> t)));
    }

    @Test
    void jsonCliquableGardeSonUrlAvecPlaceholder() {
        LigneTexte ligne = LigneTexte.parse(
            "[{\"text\":\"&7Ta page : skyhand.fr/joueur/%player_name%\",\"click_event\":{\"action\":\"open_url\",\"url\":\"https://skyhand.fr/joueur/%player_name%\"}}]",
            LOG, "test");
        Component rendu = ligne.render(t -> t.replace("%player_name%", "Cry"), t -> t.replace("%player_name%", "Cry"));
        assertTrue(texte(rendu).contains("skyhand.fr/joueur/Cry"));
        assertTrue(rendu.toString().contains("https://skyhand.fr/joueur/Cry"));
    }

    @Test
    void ligneVideEnvoieUneLigneBlanche() {
        assertEquals("", texte(LigneTexte.parse("", LOG, "test").render(t -> t, t -> t)));
    }

    @Test
    void codesRendusParUnPlaceholderPassentParLeMemeConvertisseur() {
        LigneTexte ligne = LigneTexte.parse("%x%", LOG, "test");
        assertEquals("rouge", texte(ligne.render(t -> "§crouge", t -> t)));
    }
}
