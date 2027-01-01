package org.Cry_Legende.sHCommands;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.title.Title;
import org.Cry_Legende.sHCommands.ArgsTitre.Durees;
import org.Cry_Legende.socle.Variables;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.function.Consumer;
import java.util.logging.Level;

/**
 * Titres et barres d'action montrés à un joueur. Tout part sur le fil propre du joueur : c'est là que ses placeholders
 * sont résolus, et que le serveur à régions multiples accepte de lui envoyer quelque chose.
 */
final class Affichage {

    private static final PlainTextComponentSerializer TEXTE_SEUL = PlainTextComponentSerializer.plainText();

    private Affichage() {
    }

    /**
     * Montre un titre et un sous-titre au joueur, {@code delai} ticks plus tard (0 : au prochain tick). Les textes sont
     * bruts : placeholders résolus pour lui, puis codes couleur. Rien n'est montré si les deux sont vides.
     */
    static void titre(SHCommands plugin, Player joueur, String titre, String sousTitre, Durees durees, long delai) {
        chez(plugin, joueur, delai, () -> {
            Component haut = composant(joueur, titre);
            Component bas = composant(joueur, sousTitre);
            if (vide(haut) && vide(bas)) {
                return;
            }
            joueur.showTitle(Title.title(haut, bas, Title.Times.times(
                ticks(durees.apparition()), ticks(durees.duree()), ticks(durees.disparition()))));
        });
    }

    /** Montre une barre d'action au joueur, {@code delai} ticks plus tard (0 : au prochain tick). Rien si elle est vide. */
    static void barre(SHCommands plugin, Player joueur, String texte, long delai) {
        chez(plugin, joueur, delai, () -> {
            Component barre = Text.simple(ArgsTitre.uneLigne(Variables.afficher(joueur, texte)));
            if (!vide(barre)) {
                joueur.sendActionBar(barre);
            }
        });
    }

    private static Component composant(Player joueur, String brut) {
        if (brut == null || brut.isEmpty()) {
            return Component.empty();
        }
        return Text.simple(Variables.afficher(joueur, brut));
    }

    /** Vrai quand le texte affiché ne contient que des espaces, ou rien, une fois les codes couleur retirés. */
    private static boolean vide(Component composant) {
        return TEXTE_SEUL.serialize(composant).isBlank();
    }

    private static Duration ticks(int ticks) {
        return Duration.ofMillis(ticks * 50L);
    }

    /**
     * Lance la tâche sur le fil du joueur. S'il se déconnecte avant, elle n'est pas lancée. Une erreur d'un
     * placeholder ne coupe pas les autres joueurs d'une diffusion.
     */
    private static void chez(SHCommands plugin, Player joueur, long delai, Runnable tache) {
        Consumer<ScheduledTask> corps = t -> {
            if (!joueur.isOnline()) {
                return;
            }
            try {
                tache.run();
            } catch (RuntimeException e) {
                plugin.getLogger().log(Level.WARNING, "Affichage impossible pour " + joueur.getName() + " : " + e);
            }
        };
        if (delai <= 0) {
            joueur.getScheduler().run(plugin, corps, null);
        } else {
            joueur.getScheduler().runDelayed(plugin, corps, null, delai);
        }
    }
}
