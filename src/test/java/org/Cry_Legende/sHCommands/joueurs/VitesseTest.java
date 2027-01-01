package org.Cry_Legende.sHCommands.joueurs;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class VitesseTest {

    @Test
    void unEstLaVitesseNormaleDixLeMaximum() {
        assertEquals(0.1f, Vitesse.reelle(1, 0.1f, 0.8f), 1e-6);
        assertEquals(0.8f, Vitesse.reelle(10, 0.1f, 0.8f), 1e-6);
        assertEquals(0.2f, Vitesse.reelle(1, 0.2f, 0.8f), 1e-6);
        assertEquals(0.05f, Vitesse.reelle(0.5f, 0.1f, 0.8f), 1e-6);
        assertEquals("1.5", Vitesse.ecrire(1.5f));
        assertEquals("10", Vitesse.ecrire(10f));
        assertNull(Vitesse.lireNombre("NaN"));
        assertNull(Vitesse.lireNombre("walk"));
    }
}
