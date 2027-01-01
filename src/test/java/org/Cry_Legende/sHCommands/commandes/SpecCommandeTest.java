package org.Cry_Legende.sHCommands.commandes;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.command.PluginIdentifiableCommand;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpecCommandeTest {

    private static SpecCommande lire(boolean avecTexteCible) {
        YamlConfiguration section = new YamlConfiguration();
        section.set("message", List.of("Votre ping"));
        if (avecTexteCible) {
            section.set("message-target", List.of("Le ping de"));
        }
        return SpecCommande.parse("ping", section, Logger.getLogger("test"));
    }

    private static String premiere(List<LigneTexte> lignes) {
        return PlainTextComponentSerializer.plainText().serialize(lignes.getFirst().render(t -> t, t -> t));
    }

    @Test
    void unAutreJoueurViseALeTexteQuiParleDeLui() {
        assertEquals("Votre ping", premiere(lire(true).lines(false)));
        assertEquals("Le ping de", premiere(lire(true).lines(true)));
    }

    @Test
    void sansTexteCibleLeTexteOrdinaireSert() {
        assertEquals("Votre ping", premiere(lire(false).lines(true)));
    }

    @Test
    void essentialsReconnaitLaCommandeCommeCelleDUnPlugin() {
        assertTrue(PluginIdentifiableCommand.class.isAssignableFrom(CommandePerso.class));
    }
}
