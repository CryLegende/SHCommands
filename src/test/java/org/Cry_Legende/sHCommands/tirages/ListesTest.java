package org.Cry_Legende.sHCommands.tirages;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ListesTest {

    private static final Logger LOG = Logger.getLogger("test");

    private static Listes lire(String yaml) throws Exception {
        YamlConfiguration c = new YamlConfiguration();
        c.loadFromString(yaml);
        return Listes.lire(c.getConfigurationSection("listes"), LOG);
    }

    @Test
    void lotsPoidsEtCommandes() throws Exception {
        Listes l = lire("""
            listes:
              Box:
                - poids: 3
                  commandes:
                    - "/give {joueur} diamond 1"
                - poids: 1
                  commandes:
                    - "give {joueur} emerald 2"
                    - "say {joueur} gagne"
                - poids: 0
                  commandes: "say de côté"
            """);
        Listes.Liste box = l.trouver("BOX");
        assertNotNull(box);
        assertEquals(3, box.lots().size());
        assertEquals(2, box.tirables().size());
        assertEquals(4, box.total());
        assertEquals("give {joueur} diamond 1", box.lots().get(0).commandes().get(0));
        assertTrue(box.veutJoueur());
        assertEquals(0, l.avertissements());
    }

    @Test
    void rangsDuCumulChoisissentLeBonLot() throws Exception {
        Listes.Liste l = lire("""
            listes:
              a:
                - {poids: 3, commandes: [x]}
                - {poids: 0, commandes: [y]}
                - {poids: 1, commandes: [z]}
            """).trouver("a");
        assertEquals("x", l.tirer(1).commandes().get(0));
        assertEquals("x", l.tirer(3).commandes().get(0));
        assertEquals("z", l.tirer(4).commandes().get(0));
    }

    @Test
    void tirageSuitLesPoids() throws Exception {
        Listes.Liste l = lire("""
            listes:
              a:
                - {poids: 9, commandes: [x]}
                - {poids: 1, commandes: [z]}
            """).trouver("a");
        int x = 0;
        int n = 200_000;
        for (int i = 0; i < n; i++) {
            if (l.tirer().commandes().get(0).equals("x")) {
                x++;
            }
        }
        assertEquals(0.9, x / (double) n, 0.01);
    }

    @Test
    void listeSansPoidsNeTireRien() throws Exception {
        Listes.Liste l = lire("""
            listes:
              a:
                - {poids: 0, commandes: [x]}
            """).trouver("a");
        assertNull(l.tirer());
        assertEquals(0, l.total());
    }

    @Test
    void lotsEtListesMalEcritsSontIgnores() throws Exception {
        Listes l = lire("""
            listes:
              info:
                - {poids: 1, commandes: [x]}
              ok:
                - {poids: 1, commandes: [x]}
                - {poids: -2, commandes: [x]}
                - {poids: 1.5, commandes: [x]}
                - {poids: 1}
                - {commandes: [x]}
              pasUneListe: 4
            """);
        assertNull(l.trouver("info"));
        assertNull(l.trouver("pasUneListe"));
        assertEquals(1, l.trouver("ok").lots().size());
        assertEquals(6, l.avertissements());
    }

    @Test
    void pourcentages() {
        assertEquals("65 %", Tirages.pourcent(65, 100));
        assertEquals("12,5 %", Tirages.pourcent(1, 8));
        assertEquals("0,25 %", Tirages.pourcent(1, 400));
        assertEquals("0 %", Tirages.pourcent(0, 0));
    }

    @Test
    void sectionAbsenteDonneDesListesVides() {
        ConfigurationSection rien = null;
        assertEquals(0, Listes.lire(rien, LOG).toutes().size());
    }
}
