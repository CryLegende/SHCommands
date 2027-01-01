package org.Cry_Legende.sHCommands.jeu;

import org.Cry_Legende.sHCommands.SHCommands;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Pas de coup porté à un joueur dans les secondes qui suivent sa propre connexion (combat.attente-connexion-secondes), et
 * inventaire ou niveaux gardés à la mort pour shcommands.keepinv et shcommands.keepxp.
 */
public final class Combat implements Listener {

    private final SHCommands plugin;

    public Combat(SHCommands plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onCoup(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player)) {
            return;
        }
        Player agresseur = event.getDamager() instanceof Player joueur ? joueur
            : event.getDamager() instanceof Projectile tir && tir.getShooter() instanceof Player tireur ? tireur : null;
        if (agresseur == null || agresseur.equals(event.getEntity())) {
            return;
        }
        long attente = plugin.pratiques().getLong("combat.attente-connexion-secondes", 5) * 1000;
        if (attente > 0 && System.currentTimeMillis() < agresseur.getLastLogin() + attente
            && !agresseur.hasPermission("shcommands.pvpdelay.exempt")) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onMort(PlayerDeathEvent event) {
        Player mort = event.getEntity();
        if (mort.hasPermission("shcommands.keepxp")) {
            event.setKeepLevel(true);
            event.setDroppedExp(0);
        }
        if (mort.hasPermission("shcommands.keepinv")) {
            event.setKeepInventory(true);
            // Ce qui est dans le sac reste au joueur ; le butin ajouté par d'autres tombe quand même
            for (ItemStack objet : mort.getInventory().getContents()) {
                if (objet != null) {
                    event.getDrops().remove(objet);
                }
            }
        }
    }
}
