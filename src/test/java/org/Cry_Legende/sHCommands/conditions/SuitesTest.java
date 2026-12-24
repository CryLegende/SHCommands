package org.Cry_Legende.sHCommands.conditions;

import org.Cry_Legende.sHCommands.conditions.Conditions.Suite;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Découpage de /ccmd ... do /<ticks>/ commande /<ticks>/ commande. */
class SuitesTest {

    @Test
    void uneSuiteDeCommandesDecalees() {
        assertEquals(List.of(new Suite(0, "msg Cry Bonjour"), new Suite(40, "msg Cry Deux secondes plus tard")),
            Conditions.suites("/0/ msg Cry Bonjour /40/ msg Cry Deux secondes plus tard"));
        assertEquals(List.of(new Suite(20, "heal Cry")), Conditions.suites("/20/heal Cry"));
    }

    @Test
    void uneCommandeSansDelaiPartEntiere() {
        assertEquals(List.of(new Suite(0, "sm Cry Voir https://skyhand.fr/2026/12/ ou 1/2/3")),
            Conditions.suites("sm Cry Voir https://skyhand.fr/2026/12/ ou 1/2/3"));
    }

    @Test
    void laPremiereCommandeSansDelaiNEstPasPerdue() {
        assertEquals(List.of(new Suite(0, "say a"), new Suite(20, "say b")), Conditions.suites("say a /20/ say b"));
    }
}
