package org.Cry_Legende.sHCommands.kits;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class KitTest {

    private static final long JOUR = 86_400_000L;
    private static final long MAINTENANT = 1_800_000_000_000L;

    @Test
    void leDelaiSeCompteDepuisLaPrise() {
        Kit kit = new Kit("nature", 86400, java.util.List.of());
        assertEquals(Kit.Etat.DISPONIBLE, kit.etat(0, MAINTENANT));
        assertEquals(Kit.Etat.ATTENTE, kit.etat(MAINTENANT - JOUR + 1000, MAINTENANT));
        assertEquals(Kit.Etat.DISPONIBLE, kit.etat(MAINTENANT - JOUR, MAINTENANT));
        assertEquals(Kit.Etat.DISPONIBLE, kit.etat(MAINTENANT + JOUR, MAINTENANT));
    }

    @Test
    void sansDelaiOuUneSeuleFois() {
        assertEquals(Kit.Etat.DISPONIBLE, new Kit("deco", 0, java.util.List.of()).etat(MAINTENANT, MAINTENANT));
        assertEquals(Kit.Etat.DEJA_PRIS, new Kit("arrivee", -1, java.util.List.of()).etat(1, MAINTENANT));
        assertEquals(Kit.Etat.DISPONIBLE, new Kit("arrivee", -1, java.util.List.of()).etat(0, MAINTENANT));
    }

    @Test
    void laDateRetenueEstLaPlusRecenteSaufRemiseAZero() {
        assertEquals(500, Kit.prise(null, 500));
        assertEquals(900, Kit.prise(900L, 500));
        assertEquals(900, Kit.prise(100L, 900));
        // Délai remis à zéro à 1000 : ce qui a été repris avant ne compte plus, ce qui est pris après oui
        assertEquals(0, Kit.prise(-1000L, 500));
        assertEquals(1500, Kit.prise(-1000L, 1500));
    }

    @Test
    void lesDelaisTapes() {
        assertEquals(Long.valueOf(604800), KitAdmin.duree("7j"));
        assertEquals(Long.valueOf(129600), KitAdmin.duree("1j12h"));
        assertEquals(Long.valueOf(90), KitAdmin.duree("90"));
        assertEquals(Long.valueOf(0), KitAdmin.duree("0"));
        assertEquals(Long.valueOf(-1), KitAdmin.duree("once"));
        assertNull(KitAdmin.duree("demain"));
        assertNull(KitAdmin.duree(""));
    }
}
