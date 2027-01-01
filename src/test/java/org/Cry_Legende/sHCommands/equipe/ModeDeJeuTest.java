package org.Cry_Legende.sHCommands.equipe;

import org.bukkit.GameMode;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ModeDeJeuTest {

    @Test
    void lesFormesTapees() {
        assertEquals(Optional.of(GameMode.CREATIVE), ModeDeJeu.mode("gmc"));
        assertEquals(Optional.of(GameMode.SURVIVAL), ModeDeJeu.mode("gms"));
        assertEquals(Optional.of(GameMode.SPECTATOR), ModeDeJeu.mode("gmsp"));
        assertEquals(Optional.of(GameMode.SPECTATOR), ModeDeJeu.mode("sp"));
        assertEquals(Optional.of(GameMode.ADVENTURE), ModeDeJeu.mode("2"));
        assertEquals(Optional.empty(), ModeDeJeu.mode("gamemode"));
        assertEquals(Optional.empty(), ModeDeJeu.mode("gm"));
        assertEquals(Optional.empty(), ModeDeJeu.mode("Bob"));
    }
}
