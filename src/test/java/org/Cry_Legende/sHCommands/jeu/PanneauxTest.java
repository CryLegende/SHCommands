package org.Cry_Legende.sHCommands.jeu;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PanneauxTest {

    @Test
    void seulsLesCodesPermisSontAppliques() {
        assertEquals("§aShop §lVIP", Panneaux.colorer("&aShop &lVIP", true, true, false, false));
        assertEquals("§aShop &lVIP &k?", Panneaux.colorer("&aShop &lVIP &k?", true, false, false, false));
        assertEquals("&aShop", Panneaux.colorer("&aShop", false, true, true, true));
        assertEquals("§#ff0000Rouge", Panneaux.colorer("&#ff0000Rouge", false, false, false, true));
        assertEquals("Tom & Jerry", Panneaux.colorer("Tom & Jerry", true, true, true, true));
    }
}
