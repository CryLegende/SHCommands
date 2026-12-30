package org.Cry_Legende.sHCommands;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AccueilRetourTest {

    @Test
    void seulCeluiQuiEtaitLaALArretRevientDuRedemarrage() {
        long demarrage = 1_000_000_000L;
        assertTrue(Accueil.etaitLa(demarrage - 6_000, demarrage), "expulsé pour le redémarrage");
        assertFalse(Accueil.etaitLa(demarrage - 600_000, demarrage), "parti dix minutes avant");
        assertFalse(Accueil.etaitLa(0, demarrage), "jamais venu");
        assertFalse(Accueil.etaitLa(demarrage + 60_000, demarrage), "déjà revenu depuis");
    }
}
