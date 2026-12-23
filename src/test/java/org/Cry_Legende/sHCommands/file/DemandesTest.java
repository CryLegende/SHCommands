package org.Cry_Legende.sHCommands.file;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DemandesTest {

    private final List<String> finies = new ArrayList<>();
    private final Demandes<String> demandes = new Demandes<>((d, dejaVenu) -> {
        if (d.startsWith("erreur")) {
            throw new IllegalStateException(d);
        }
        finies.add(d + (dejaVenu ? "" : " (jamais venu)"));
    });

    @Test
    void unJoueurConnuEstFiniToutDeSuiteQuandRienNAttend() {
        demandes.ajouter("a");
        assertEquals(List.of("a"), finies);
    }

    @Test
    void lesReponsesDansLeDesordreGardentLOrdreDesDemandes() {
        Consumer<Boolean> a = demandes.attendre("a");
        Consumer<Boolean> b = demandes.attendre("b");
        demandes.ajouter("c");
        b.accept(false);
        demandes.avancer();
        assertEquals(List.of(), finies, "a attend encore : ni b ni c ne passent devant");
        a.accept(true);
        demandes.avancer();
        assertEquals(List.of("a", "b (jamais venu)", "c"), finies);
        demandes.ajouter("d");
        assertEquals("d", finies.getLast());
    }

    @Test
    void uneFinEnErreurNeBloquePasLesSuivantes() {
        Consumer<Boolean> a = demandes.attendre("erreur");
        demandes.ajouter("b");
        a.accept(true);
        assertThrows(IllegalStateException.class, demandes::avancer);
        assertEquals(List.of("b"), finies);
        demandes.ajouter("c");
        assertEquals(List.of("b", "c"), finies);
    }

    @Test
    void uneFinQuiRedemandePasseApresCellesQuiAttendent() {
        List<String> ordre = new ArrayList<>();
        Demandes<String>[] soi = new Demandes[1];
        soi[0] = new Demandes<>((d, dejaVenu) -> {
            ordre.add(d);
            if (d.equals("a")) {
                soi[0].ajouter("demandée par a");
            }
        });
        Consumer<Boolean> a = soi[0].attendre("a");
        soi[0].ajouter("b");
        a.accept(true);
        soi[0].avancer();
        assertEquals(List.of("a", "b", "demandée par a"), ordre);
    }

    @Test
    void aLArretToutCeQuiAttendEstFiniSurPlace() {
        demandes.attendre("a");
        Consumer<Boolean> b = demandes.attendre("b");
        b.accept(false);
        demandes.ajouter("c");
        List<String> gardees = new ArrayList<>();
        demandes.terminer(d -> d.equals("a"), (d, dejaVenu) -> {
            if (dejaVenu) {
                gardees.add(d);
            }
        });
        assertEquals(List.of("a", "c"), gardees);
        assertEquals(List.of(), finies);
    }
}
