package org.Cry_Legende.sHCommands.jeu;

import io.papermc.paper.event.player.PlayerServerFullCheckEvent;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.user.User;
import org.Cry_Legende.sHCommands.SHCommands;
import org.Cry_Legende.socle.Couleurs;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import java.util.UUID;

/** Serveur plein : qui a shcommands.joinfullserver entre quand même, les autres lisent le message. */
public final class ServeurPlein implements Listener {

    private static final String DROIT = "shcommands.joinfullserver";

    private final SHCommands plugin;

    public ServeurPlein(SHCommands plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onListePleine(PlayerServerFullCheckEvent event) {
        if (event.isAllowed()) {
            return;
        }
        UUID id = event.getPlayerProfile().getId();
        if (id != null && peutEntrer(id)) {
            event.allow(true);
            return;
        }
        String message = plugin.messages().raw("joueurs.serveur-complet");
        if (!message.isEmpty()) {
            event.deny(Couleurs.composant(message));
        }
    }

    /** Le joueur n'est pas encore là : son droit se lit chez LuckPerms. */
    private boolean peutEntrer(UUID id) {
        if (Bukkit.getPluginManager().isPluginEnabled("LuckPerms")) {
            User user = LuckPermsProvider.get().getUserManager().getUser(id);
            if (user == null) {
                user = LuckPermsProvider.get().getUserManager().loadUser(id).join();
            }
            return user != null && user.getCachedData().getPermissionData().checkPermission(DROIT).asBoolean();
        }
        return Bukkit.getOfflinePlayer(id).isOp();
    }
}
