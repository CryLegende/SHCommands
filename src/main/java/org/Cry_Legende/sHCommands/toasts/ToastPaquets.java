package org.Cry_Legende.sHCommands.toasts;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.protocol.advancements.Advancement;
import com.github.retrooper.packetevents.protocol.advancements.AdvancementDisplay;
import com.github.retrooper.packetevents.protocol.advancements.AdvancementHolder;
import com.github.retrooper.packetevents.protocol.advancements.AdvancementProgress;
import com.github.retrooper.packetevents.protocol.advancements.AdvancementProgress.CriterionProgress;
import com.github.retrooper.packetevents.protocol.advancements.AdvancementType;
import com.github.retrooper.packetevents.protocol.item.ItemStack;
import com.github.retrooper.packetevents.protocol.item.type.ItemType;
import com.github.retrooper.packetevents.protocol.item.type.ItemTypes;
import com.github.retrooper.packetevents.resources.ResourceLocation;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerUpdateAdvancements;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import net.kyori.adventure.text.Component;
import org.Cry_Legende.sHCommands.SHCommands;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.plugin.IllegalPluginAccessException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;

/**
 * Tout ce qui touche à PacketEvents pour les toasts : cette classe n'est chargée que si le plugin est là. Un toast est
 * un progrès temporaire, une racine sans parent déjà terminée, envoyée avec « showAdvancements » pour que le client
 * affiche la notification, puis retirée au tick suivant.
 */
final class ToastPaquets {

    private static final AtomicInteger COMPTEUR = new AtomicInteger();

    private ToastPaquets() {
    }

    /** Noms des cadres que le client connaît (TASK, GOAL, CHALLENGE). */
    static boolean cadreConnu(String cadre) {
        try {
            AdvancementType.valueOf(cadre);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    static void envoyer(SHCommands plugin, Iterable<? extends Player> joueurs, Material materiau, String cadre, String message) {
        AdvancementType type = AdvancementType.valueOf(cadre);
        ItemType objet = ItemTypes.getByName(materiau.getKey().toString());
        ItemStack icone = ItemStack.builder().type(objet != null ? objet : ItemTypes.STONE).amount(1).build();
        Component titre = Component.text(message);
        Map<Player, ResourceLocation> envoyes = new HashMap<>();
        for (Player joueur : joueurs) {
            if (!joueur.isOnline()) {
                continue;
            }
            try {
                ResourceLocation id = new ResourceLocation("shtoast", "toast/" + COMPTEUR.incrementAndGet());
                AdvancementDisplay affichage = new AdvancementDisplay(titre, Component.empty(), icone, type, null, true, false, 0f, 0f);
                Advancement progres = new Advancement(null, affichage, List.of(List.of("0")), false);
                AdvancementProgress fini = new AdvancementProgress(Map.of("0", new CriterionProgress(System.currentTimeMillis())));
                PacketEvents.getAPI().getPlayerManager().sendPacket(joueur, new WrapperPlayServerUpdateAdvancements(
                    false, List.of(new AdvancementHolder(id, progres, 0f, 0f)), Set.of(), Map.of(id, fini), true));
                envoyes.put(joueur, id);
            } catch (Throwable t) {
                // Un joueur dont l'envoi échoue ne coupe pas les autres
                plugin.getLogger().log(Level.WARNING, "Toast : envoi impossible à " + joueur.getName(), t);
            }
        }
        if (envoyes.isEmpty()) {
            return;
        }
        try {
            plugin.getServer().getGlobalRegionScheduler().runDelayed(plugin, (ScheduledTask tache) -> retirer(envoyes), 1L);
        } catch (IllegalPluginAccessException arret) {
            retirer(envoyes);
        }
    }

    private static void retirer(Map<Player, ResourceLocation> envoyes) {
        envoyes.forEach((joueur, id) -> {
            if (joueur.isOnline()) {
                PacketEvents.getAPI().getPlayerManager().sendPacket(joueur,
                    new WrapperPlayServerUpdateAdvancements(false, List.of(), Set.of(id), Map.of(), false));
            }
        });
    }
}
