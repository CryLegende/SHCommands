package org.Cry_Legende.sHCommands.file;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** La file : la commande qui attend un joueur absent, et sa sortie juste avant de partir. */
class FileAttenteTest {

    private static final UUID HORS_LIGNE = UUID.fromString("e3e42684-b2b0-383b-9db3-0662289db417");

    @Test
    void laCommandeSuitLeJoueurQuiChangeDePseudo() {
        assertEquals("ccmd %player% if -perm:x-=0 do tfly add %player% 10m", FileAttente.sansPseudo("ccmd Bob if -perm:x-=0 do tfly add bob 10m", "Bob"));
        assertEquals("sm .Bob salut Bobby, Bob_2", FileAttente.sansPseudo("sm .Bob salut Bobby, Bob_2", "Bob"), "le pseudo d'un autre ne change pas");
        assertEquals("shcrates givekey %player% ordinaire 1", FileAttente.sansPseudo("shcrates givekey .Bob ordinaire 1", ".Bob"), "Bedrock");
    }

    @Test
    void commandeRetireeUneSeuleFois() {
        Attente cle = new Attente("shcrates givekey Bob ordinaire 1", 5L);
        Attente son = new Attente("ps Bob recompense", 5L);
        // Deux votes dans la même milliseconde : deux commandes identiques, deux clés
        Attente autreCle = new Attente("shcrates givekey Bob ordinaire 1", 5L);
        Map<UUID, List<Attente>> file = new ConcurrentHashMap<>(Map.of(HORS_LIGNE, new CopyOnWriteArrayList<>(List.of(cle, son, autreCle))));
        assertTrue(FileAttente.retirer(file, HORS_LIGNE, cle));
        assertFalse(FileAttente.retirer(file, HORS_LIGNE, cle), "la seconde clé attend son tour, derrière le son");
        assertEquals(List.of(son, autreCle), file.get(HORS_LIGNE));
        assertTrue(FileAttente.retirer(file, HORS_LIGNE, autreCle));
        assertTrue(FileAttente.retirer(file, HORS_LIGNE, son));
        assertFalse(file.containsKey(HORS_LIGNE), "plus rien en attente : le joueur sort de la file");
        assertFalse(FileAttente.retirer(file, HORS_LIGNE, son));
    }
}
