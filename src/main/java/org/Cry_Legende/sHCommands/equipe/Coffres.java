package org.Cry_Legende.sHCommands.equipe;

import net.kyori.adventure.text.Component;
import org.Cry_Legende.sHCommands.SHCommands;
import org.Cry_Legende.sHCommands.commun.Commande;
import org.Cry_Legende.sHCommands.commun.Joueurs;
import org.Cry_Legende.socle.Couleurs;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.List;

/**
 * /ec (son coffre de l'End, ou celui d'un autre) et /invsee. Pour un autre joueur, la vue de SHMod (/oe et /inv) sert à
 * ceux qui en ont le droit : elle sait modifier sans doubler, même hors ligne. Les autres voient une copie, prise à
 * l'ouverture, où rien ne se prend ni ne se pose.
 */
public final class Coffres extends Commande implements Listener {

    /** Marque la copie en lecture seule ; les clics y sont refusés quoi qu'il arrive au plugin. */
    private static final class Copie implements InventoryHolder {
        private Inventory inventaire;

        @Override
        public Inventory getInventory() {
            return inventaire;
        }
    }

    public Coffres(SHCommands plugin) {
        super(plugin);
    }

    @Override
    protected void lancer(CommandSender sender, String nom, String tape, String[] args) {
        Player joueur = soi(sender, tape);
        if (joueur == null) {
            return;
        }
        boolean ender = nom.equals("enderchest");
        String droit = ender ? "shcommands.enderchest" : "shcommands.invsee";
        if (!peut(sender, droit)) {
            return;
        }
        boolean autre = args.length > 0 && (!ender || joueur.hasPermission("shcommands.enderchest.others"));
        if (!autre) {
            if (ender) {
                plugin.surJoueur(joueur, () -> {
                    joueur.closeInventory();
                    joueur.openInventory(joueur.getEnderChest());
                });
            } else {
                dire(sender, "equipe.invsee.usage", "%commande%", tape);
            }
            return;
        }
        // La vue de SHMod : ses propres droits décident de ce qu'on y voit et de ce qu'on y change
        String shmod = ender ? "shmod:oe" : "shmod:inv";
        if (joueur.hasPermission(ender ? "shmod.ender" : "shmod.inventaire") && Bukkit.getPluginCommand(shmod) != null) {
            plugin.surJoueur(joueur, () -> joueur.performCommand(shmod + " " + args[0]));
            return;
        }
        Player cible = Joueurs.trouver(sender, args[0]);
        if (cible == null) {
            dire(sender, "joueurs.introuvable");
            return;
        }
        if (cible.equals(joueur)) {
            if (ender) {
                plugin.surJoueur(joueur, () -> joueur.openInventory(joueur.getEnderChest()));
            } else {
                dire(sender, "equipe.invsee.soi-meme");
            }
            return;
        }
        // La copie se prend sur le fil de la personne regardée, l'ouverture sur celui de qui regarde
        plugin.surJoueur(cible, () -> {
            ItemStack[] contenu;
            if (ender) {
                contenu = copier(cible.getEnderChest().getContents());
            } else {
                contenu = copier(cible.getInventory().getContents());
            }
            plugin.surJoueur(joueur, () -> ouvrir(joueur, cible.getName(), ender, contenu));
        });
    }

    private static ItemStack[] copier(ItemStack[] contenu) {
        ItemStack[] copie = new ItemStack[contenu.length];
        for (int i = 0; i < contenu.length; i++) {
            copie[i] = contenu[i] == null ? null : contenu[i].clone();
        }
        return copie;
    }

    private void ouvrir(Player joueur, String nom, boolean ender, ItemStack[] contenu) {
        Copie copie = new Copie();
        int taille = ender ? contenu.length : 45;
        Component titre = Couleurs.composant(messages().raw("equipe.invsee." + (ender ? "titre-ender" : "titre"))
            .replace("%joueur%", nom));
        copie.inventaire = Bukkit.createInventory(copie, taille, titre);
        if (ender) {
            copie.inventaire.setContents(contenu);
        } else {
            // Le sac comme à l'écran (hotbar en bas), puis l'armure (casque à bottes) et la main secondaire
            for (int i = 9; i < 36; i++) {
                copie.inventaire.setItem(i - 9, contenu[i]);
            }
            for (int i = 0; i < 9; i++) {
                copie.inventaire.setItem(27 + i, contenu[i]);
            }
            for (int i = 0; i < 4; i++) {
                copie.inventaire.setItem(36 + i, contenu[39 - i]);
            }
            copie.inventaire.setItem(44, contenu.length > 40 ? contenu[40] : null);
        }
        joueur.closeInventory();
        joueur.openInventory(copie.inventaire);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onClic(InventoryClickEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof Copie) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onGlisser(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof Copie) {
            event.setCancelled(true);
        }
    }

    /** Arrêt ou rechargement à chaud : une copie restée ouverte deviendrait prenable. */
    public void arreter() {
        for (Player joueur : Bukkit.getOnlinePlayers()) {
            if (joueur.getOpenInventory().getTopInventory().getHolder(false) instanceof Copie) {
                joueur.closeInventory();
            }
        }
    }

    @Override
    protected List<String> proposer(CommandSender sender, String nom, String tape, String[] args) {
        if (args.length != 1 || (nom.equals("enderchest") && !sender.hasPermission("shcommands.enderchest.others"))) {
            return List.of();
        }
        return Joueurs.noms(sender);
    }
}
