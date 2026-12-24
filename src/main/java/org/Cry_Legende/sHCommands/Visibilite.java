package org.Cry_Legende.sHCommands;

import org.Cry_Legende.socle.NomsJeu;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * /hide : un joueur ne voit plus les autres joueurs, et les retrouve en retapant la commande. Le choix est gardé sur le
 * joueur (il survit à la déconnexion). Les joueurs arrivés après lui lui sont cachés aussi. Chaque appel à
 * hidePlayer/showPlayer part sur le fil du joueur qui masque, comme le demande le serveur à régions multiples.
 */
final class Visibilite implements Listener, CommandExecutor {

    /** Réglages de la section visibilite, lus d'un coup : un rechargement les remplace tous ensemble. */
    record Reglages(boolean actif, int cecite, Sound sonMasque, Sound sonAffiche) {
    }

    private final SHCommands plugin;
    private final Messages messages;
    private final NamespacedKey cle;
    /** Joueurs connectés qui ont masqué les autres. */
    private final Set<UUID> masqueurs = ConcurrentHashMap.newKeySet();
    private volatile Reglages reglages = new Reglages(false, 0, null, null);

    Visibilite(SHCommands plugin, Messages messages) {
        this.plugin = plugin;
        this.messages = messages;
        this.cle = new NamespacedKey(plugin, "masque-joueurs");
    }

    /** Relit la section visibilite. */
    void recharger(ConfigurationSection config) {
        reglages = new Reglages(
            config.getBoolean("visibilite.actif", false),
            Math.max(0, config.getInt("visibilite.cecite", 20)),
            son(config.getString("visibilite.son-masque", "")),
            son(config.getString("visibilite.son-affiche", "")));
    }

    private Sound son(String nom) {
        if (nom == null || nom.isBlank() || nom.equalsIgnoreCase("none")) {
            return null;
        }
        return NomsJeu.son(nom, plugin.getLogger(), "visibilite");
    }

    boolean actif() {
        return reglages.actif();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!reglages.actif() || !sender.hasPermission("shcommands.hide")) {
            sender.sendMessage(messages.get("no-permission"));
            return true;
        }
        if (!(sender instanceof Player joueur)) {
            sender.sendMessage(messages.get("hide-players-only"));
            return true;
        }
        Reglages r = reglages;
        boolean masque = !masqueurs.contains(joueur.getUniqueId());
        if (masque) {
            masqueurs.add(joueur.getUniqueId());
            joueur.getPersistentDataContainer().set(cle, PersistentDataType.BYTE, (byte) 1);
            cacherTous(joueur);
        } else {
            masqueurs.remove(joueur.getUniqueId());
            joueur.getPersistentDataContainer().remove(cle);
            for (Player autre : plugin.getServer().getOnlinePlayers()) {
                if (!autre.equals(joueur)) {
                    joueur.showPlayer(plugin, autre);
                }
            }
        }
        if (r.cecite() > 0) {
            joueur.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, r.cecite(), 1));
        }
        Sound son = masque ? r.sonMasque() : r.sonAffiche();
        if (son != null) {
            joueur.playSound(joueur.getLocation(), son, 1.0f, 1.0f);
        }
        joueur.sendMessage(messages.get(masque ? "hide-hidden" : "hide-shown"));
        return true;
    }

    private void cacherTous(Player joueur) {
        for (Player autre : plugin.getServer().getOnlinePlayers()) {
            if (!autre.equals(joueur)) {
                joueur.hidePlayer(plugin, autre);
            }
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player arrivant = event.getPlayer();
        if (!reglages.actif()) {
            return;
        }
        // Les joueurs qui ont masqué les autres ne voient pas l'arrivant
        for (UUID id : masqueurs) {
            Player masqueur = plugin.getServer().getPlayer(id);
            if (masqueur != null && !masqueur.equals(arrivant)) {
                masqueur.getScheduler().run(plugin, t -> masqueur.hidePlayer(plugin, arrivant), null);
            }
        }
        // L'arrivant qui avait masqué les autres les retrouve masqués
        if (arrivant.getPersistentDataContainer().has(cle, PersistentDataType.BYTE)) {
            masqueurs.add(arrivant.getUniqueId());
            arrivant.getScheduler().run(plugin, t -> {
                if (arrivant.isOnline()) {
                    cacherTous(arrivant);
                }
            }, null);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        masqueurs.remove(event.getPlayer().getUniqueId());
    }
}
