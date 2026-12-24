package org.Cry_Legende.sHCommands.file;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** L'UUID sous lequel une commande attend un joueur absent est celui qu'il aura à sa connexion. */
class FileAttenteTest {

    private static final UUID HORS_LIGNE = UUID.fromString("e3e42684-b2b0-383b-9db3-0662289db417");

    @Test
    void joueurJava() {
        UUID uuid = FileAttente.uuidSurCeServeur("Cry_Legende", null);
        assertEquals(3, uuid.version(), "UUID hors ligne");
        assertEquals(uuid, FileAttente.uuidSurCeServeur("Cry_Legende", uuid));
        // L'UUID premium d'un compte original, laissé dans le cache des pseudos, ne sert pas ici
        assertEquals(uuid, FileAttente.uuidSurCeServeur("Cry_Legende", UUID.randomUUID()));
        assertEquals(uuid, FileAttente.uuidSurCeServeur("Cry_Legende", HORS_LIGNE));
    }

    @Test
    void joueurBedrock() {
        UUID floodgate = UUID.fromString("00000000-0000-0000-0009-000002c8513e");
        assertEquals(floodgate, FileAttente.uuidSurCeServeur(".Joueur", floodgate));
    }
}
