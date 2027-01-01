package org.Cry_Legende.sHCommands.commun;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.OptionalLong;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class HeuresTest {

    @Test
    void lesEcrituresDHeureSontComprises() {
        assertEquals(OptionalLong.of(0), Heures.lire("day"));
        assertEquals(OptionalLong.of(14000), Heures.lire("night"));
        assertEquals(OptionalLong.of(14000), Heures.lire("nigth"));
        assertEquals(OptionalLong.of(6000), Heures.lire("6000t"));
        assertEquals(OptionalLong.of(6000), Heures.lire("12:00"));
        assertEquals(OptionalLong.of(6000), Heures.lire("1200"));
        assertEquals(OptionalLong.of(10000), Heures.lire("4pm"));
        assertEquals(OptionalLong.of(6000), Heures.lire("12pm"));
        assertEquals(OptionalLong.of(18000), Heures.lire("12am"));
        assertEquals(OptionalLong.of(4500), Heures.lire("10:30am"));
        assertEquals(OptionalLong.empty(), Heures.lire("demain"));
        assertEquals(OptionalLong.empty(), Heures.lire("query"));
        assertEquals(OptionalLong.empty(), Heures.lire("x".repeat(10000)));
    }

    @Test
    void lesTroisEcrituresDUneHeure() {
        assertArrayEquals(new String[] {"06:00", "6:00 AM", "0 ticks"}, Heures.ecritures(0));
        assertArrayEquals(new String[] {"12:00", "12:00 PM", "6000 ticks"}, Heures.ecritures(6000));
        assertArrayEquals(new String[] {"00:00", "12:00 AM", "18000 ticks"}, Heures.ecritures(18000));
    }

    @Test
    void unPseudoCommenceUnSeulNom() {
        assertEquals("Cry_Legende", Joueurs.debut("cry", List.of("Cry_Legende", "Bob")));
        assertNull(Joueurs.debut("cr", List.of("Cry", "Crow")));
        assertNull(Joueurs.debut("c", List.of("Cry")));
    }

    @Test
    void unMotMalTapeEstCompris() {
        assertEquals("all", Joueurs.mot("ALL", "hand", "all"));
        assertEquals("hand", Joueurs.mot("hnad", "hand", "all"));
        assertEquals("inventory", Joueurs.mot("inventroy", "inventory", "hand"));
        assertEquals("zzz", Joueurs.mot("zzz", "hand", "all"));
    }
}
