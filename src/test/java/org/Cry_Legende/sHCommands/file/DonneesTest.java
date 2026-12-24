package org.Cry_Legende.sHCommands.file;

import org.bukkit.configuration.InvalidConfigurationException;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DonneesTest {

    private static final Logger LOG = Logger.getLogger("test");
    private static final UUID A = UUID.fromString("00000000-0000-0000-0009-000002c8513e");
    private static final UUID B = UUID.fromString("e3e42684-b2b0-383b-9db3-0662289db417");

    @Test
    void ecritureEtRelectureIdentiques() throws Exception {
        Map<UUID, List<Attente>> file = new ConcurrentHashMap<>();
        file.put(A, new CopyOnWriteArrayList<>(List.of(new Attente("sm A &7texte : avec deux points", 1_700_000_000_000L),
            new Attente("shcrates givekey A rare 1 physical", 1_700_000_001_000L))));
        file.put(B, new CopyOnWriteArrayList<>(List.of(new Attente("give B dragon_egg 1", 5L))));
        String texte = Donnees.ecrire(file);
        Donnees.Lecture lecture = Donnees.lire(texte, 99L, LOG);
        assertEquals(0, lecture.sansDate());
        assertEquals(file.keySet(), lecture.file().keySet());
        assertEquals(List.copyOf(file.get(A)), List.copyOf(lecture.file().get(A)));
        assertEquals(List.copyOf(file.get(B)), List.copyOf(lecture.file().get(B)));
        assertEquals(texte, Donnees.ecrire(lecture.file()));
    }

    @Test
    void formatDuFichierDuServeurEstLu() throws Exception {
        String texte = """
            commands:
              00000000-0000-0000-0009-000002c8513e:
              - command: ps A recompense
                queued-at: 1781000000000
              - old style
              e3e42684-b2b0-383b-9db3-0662289db417:
              - command: sm B salut
              pasUnUuid:
              - command: x
                queued-at: 1
            """;
        Donnees.Lecture l = Donnees.lire(texte, 42L, LOG);
        assertEquals(2, l.file().size());
        assertEquals(2, l.sansDate());
        assertEquals(new Attente("ps A recompense", 1781000000000L), l.file().get(A).get(0));
        assertEquals(new Attente("old style", 42L), l.file().get(A).get(1));
        assertEquals(new Attente("sm B salut", 42L), l.file().get(B).get(0));
    }

    /** Chaque texte se relit exactement comme il a été mis en file. */
    @Test
    void textesDifficiles() throws Exception {
        List<String> textes = List.of("sm A l'île d'un \"ami\" : 100 % # pas un commentaire", "  espaces autour  ", "", "- tiret", "{accolade: [1, 2",
            "§aCouleur &7et 🎁 ⛁ é", "deux\nlignes\r\net une\ttabulation", "barre \\\\n tapée et \\ seule", "\u2028séparateur\u0085\u0007", "null", "1.0", "yes", "@a *", "\uFEFFmarque");
        List<Attente> attentes = new CopyOnWriteArrayList<>();
        textes.forEach(t -> attentes.add(new Attente(t, 7L)));
        Map<UUID, List<Attente>> file = new ConcurrentHashMap<>(Map.of(A, attentes));
        assertEquals(List.copyOf(attentes), List.copyOf(Donnees.lire(Donnees.ecrire(file), 1L, LOG).file().get(A)));
    }

    @Test
    void joueurSansCommandeAbsentDuFichier() throws Exception {
        Map<UUID, List<Attente>> file = new ConcurrentHashMap<>();
        file.put(A, new CopyOnWriteArrayList<>());
        assertFalse(Donnees.ecrire(file).contains(A.toString()));
        assertTrue(Donnees.lire("", 1L, LOG).file().isEmpty());
    }

    /** Un fichier abîmé n'est jamais pris pour une file vide : elle serait réécrite par-dessus. */
    @Test
    void fichierAbimeRefuse() {
        assertThrows(InvalidConfigurationException.class, () -> Donnees.lire("commands:\n  x: [1\n  y: \"ouvert\n", 1L, LOG));
    }
}
