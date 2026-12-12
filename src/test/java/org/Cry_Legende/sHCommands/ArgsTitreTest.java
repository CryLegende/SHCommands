package org.Cry_Legende.sHCommands;

import org.Cry_Legende.sHCommands.ArgsTitre.Durees;
import org.Cry_Legende.sHCommands.ArgsTitre.Options;
import org.Cry_Legende.sHCommands.ArgsTitre.Parties;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ArgsTitreTest {

    private static final Durees DEFAUTS = new Durees(20, 20, 20);

    @Test
    void sansOptionLesDureesParDefautSontGardees() {
        Options options = ArgsTitre.options(new String[] {"Cry", "&cErreur"}, DEFAUTS);
        assertEquals(DEFAUTS, options.durees());
        assertEquals(0, options.suite());
    }

    @Test
    void lesTroisOptionsDeDureeSontLues() {
        Options options = ArgsTitre.options(new String[] {"-fadein=5", "-stay=60", "-fadeout=10", "Cry", "texte"}, DEFAUTS);
        assertEquals(new Durees(5, 60, 10), options.durees());
        assertEquals(3, options.suite());
    }

    @Test
    void uneSeuleOptionLaisseLesAutresParDefaut() {
        Options options = ArgsTitre.options(new String[] {"-stay=60", "Cry", "texte"}, DEFAUTS);
        assertEquals(new Durees(20, 60, 20), options.durees());
        assertEquals(1, options.suite());
    }

    @Test
    void lesOptionsInconnuesSontAccepteesEtIgnorees() {
        Options options = ArgsTitre.options(new String[] {"-silent", "-autre=1", "-stay=40", "Cry", "texte"}, DEFAUTS);
        assertEquals(new Durees(20, 40, 20), options.durees());
        assertEquals(3, options.suite());
    }

    @Test
    void unNomDOptionSeLitSansTenirCompteDeLaCasse() {
        Options options = ArgsTitre.options(new String[] {"-StAy=7", "Cry"}, DEFAUTS);
        assertEquals(7, options.durees().duree());
    }

    @Test
    void uneValeurIllisibleEstIgnoreeEtUneValeurNegativeVautZero() {
        Options options = ArgsTitre.options(new String[] {"-stay=abc", "-fadein=-5", "Cry"}, DEFAUTS);
        assertEquals(new Durees(0, 20, 20), options.durees());
        assertEquals(2, options.suite());
    }

    @Test
    void lOptionSArreteAuPremierMotQuiNEnEstPasUne() {
        // -5 n'est pas une option (pas de lettre), et ce qui suit le joueur n'est jamais lu comme une option
        Options options = ArgsTitre.options(new String[] {"-stay=60", "Cry", "-fadein=1", "texte"}, DEFAUTS);
        assertEquals(1, options.suite());
        assertEquals(new Durees(20, 60, 20), options.durees());
        assertEquals(0, ArgsTitre.options(new String[] {"-5", "points"}, DEFAUTS).suite());
    }

    @Test
    void leRetourALaLigneTapeSepareLeTitreDuSousTitre() {
        assertEquals(new Parties("&c&lErreur", "&7&oVous n'avez pas assez"),
            ArgsTitre.parties("&c&lErreur\\n&7&oVous n'avez pas assez"));
    }

    @Test
    void unVraiRetourALaLigneSepareLeTitreDuSousTitre() {
        assertEquals(new Parties("Titre", "Sous"), ArgsTitre.parties("Titre\nSous"));
        assertEquals(new Parties("Titre", "Sous"), ArgsTitre.parties("Titre\r\nSous"));
    }

    @Test
    void nlEntreSignesPourCentSepareLeTitreDuSousTitre() {
        assertEquals(new Parties("Titre", "Sous"), ArgsTitre.parties("Titre%nl%Sous"));
    }

    @Test
    void sansRienApresLeRetourLeTitreResteSeul() {
        assertEquals(new Parties("Titre", ""), ArgsTitre.parties("Titre"));
        assertEquals(new Parties("Titre", ""), ArgsTitre.parties("Titre\\n"));
        assertEquals(new Parties("Titre", ""), ArgsTitre.parties("Titre%nl%"));
    }

    @Test
    void unTitreVideDevantUnSousTitreEstPermis() {
        assertEquals(new Parties("", "Sous"), ArgsTitre.parties("\\nSous"));
        assertEquals(new Parties("", "Sous"), ArgsTitre.parties("%nl%Sous"));
        assertEquals(new Parties("", ""), ArgsTitre.parties("\n"));
    }

    @Test
    void lesRetoursSuivantsNeSontPasAffiches() {
        assertEquals(new Parties("A", "B"), ArgsTitre.parties("A\\nB\\nC"));
    }

    @Test
    void uneBarreDActionTientSurUneLigne() {
        assertEquals("A B C D", ArgsTitre.uneLigne("A\\nB%nl%C\nD"));
        assertEquals("sans retour", ArgsTitre.uneLigne("sans retour"));
    }

    @Test
    void uneCommandeRelayeeTientSurUneLigne() {
        assertEquals("A%nl%B", ArgsTitre.enUneLigne("A\nB"));
        assertEquals("A%nl%B", ArgsTitre.enUneLigne("A\r\nB"));
    }
}
