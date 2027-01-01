package org.Cry_Legende.sHCommands.joueurs;

import org.Cry_Legende.sHCommands.SHCommands;
import org.Cry_Legende.sHCommands.commun.Commande;
import org.Cry_Legende.sHCommands.commun.Joueurs;
import org.Cry_Legende.socle.Dons;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.command.CommandSender;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.permissions.PermissionAttachmentInfo;

import java.util.List;
import java.util.Locale;

/**
 * /hat : l'objet en main sur la tête (celui qui y était revient dans la main), « /hat remove » pour l'enlever. Un clic
 * gauche sur la case du casque avec un bloc à la souris le pose aussi.
 */
public final class Chapeau extends Commande implements Listener {

    /** La case du casque dans la fenêtre d'inventaire du joueur. */
    private static final int CASE_CASQUE = 39;

    public Chapeau(SHCommands plugin) {
        super(plugin);
    }

    @Override
    protected void lancer(CommandSender sender, String nom, String tape, String[] args) {
        Player joueur = soi(sender, tape);
        if (joueur == null || !peut(sender, "shcommands.hat")) {
            return;
        }
        String mot = args.length == 0 ? "" : Joueurs.mot(args[0], "wear", "remove", "off");
        boolean enlever = mot.contains("rem") || mot.contains("off") || mot.equals("0");
        plugin.surJoueur(joueur, () -> {
            if (enlever) {
                enlever(joueur);
            } else {
                mettre(joueur);
            }
        });
    }

    private void mettre(Player joueur) {
        PlayerInventory sac = joueur.getInventory();
        ItemStack main = sac.getItemInMainHand();
        if (main.getType().isAir() || interdit(joueur, main.getType())) {
            dire(joueur, "joueurs.chapeau.main-vide");
            return;
        }
        if (main.getType().getMaxDurability() > 0) {
            dire(joueur, "joueurs.chapeau.pas-cet-objet");
            return;
        }
        ItemStack casque = sac.getHelmet();
        if (maudit(joueur, casque)) {
            dire(joueur, "joueurs.chapeau.maudit");
            return;
        }
        ItemStack ancien = casque == null ? null : casque.clone();
        sac.setHelmet(main.clone());
        sac.setItemInMainHand(ancien);
        dire(joueur, "joueurs.chapeau.mis");
    }

    private void enlever(Player joueur) {
        PlayerInventory sac = joueur.getInventory();
        ItemStack casque = sac.getHelmet();
        if (casque == null || casque.getType().isAir()) {
            dire(joueur, "joueurs.chapeau.aucun");
        } else if (maudit(joueur, casque)) {
            dire(joueur, "joueurs.chapeau.maudit");
        } else {
            ItemStack retire = casque.clone();
            sac.setHelmet(null);
            // Sac plein : le chapeau est posé aux pieds de son porteur, à lui seul
            Dons.donner(joueur, retire);
            dire(joueur, "joueurs.chapeau.retire");
        }
    }

    private static boolean maudit(Player joueur, ItemStack casque) {
        return casque != null && casque.containsEnchantment(Enchantment.BINDING_CURSE)
            && !joueur.hasPermission("shcommands.hat.ignore-binding");
    }

    /**
     * Un objet interdit sur la tête : shcommands.hat.prevent.<objet> (ou prevent.*) donné tel quel. Un « tout » comme
     * shcommands.* ne compte pas, sinon l'équipe ne pourrait plus rien porter.
     */
    private static boolean interdit(Player joueur, Material genre) {
        String nom = "shcommands.hat.prevent." + genre.name().toLowerCase(Locale.ROOT);
        for (PermissionAttachmentInfo droit : joueur.getEffectivePermissions()) {
            String node = droit.getPermission();
            if (droit.getValue() && (node.equalsIgnoreCase(nom) || node.equalsIgnoreCase("shcommands.hat.prevent.*"))) {
                return true;
            }
        }
        return false;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onClicSurLeCasque(InventoryClickEvent event) {
        if (event.getClick() != ClickType.LEFT || event.getSlotType() != InventoryType.SlotType.ARMOR
            || event.getSlot() != CASE_CASQUE || !(event.getWhoClicked() instanceof Player joueur)
            || !(event.getClickedInventory() instanceof PlayerInventory)) {
            return;
        }
        ItemStack souris = event.getCursor();
        // Les têtes vont d'elles-mêmes sur le casque, le jeu s'en charge
        if (souris.getType().isAir() || souris.getType().getMaxDurability() > 0 || Tag.ITEMS_SKULLS.isTagged(souris.getType())
            || joueur.getGameMode() == GameMode.CREATIVE
            || !joueur.hasPermission("shcommands.hat") || interdit(joueur, souris.getType())
            || !plugin.pratiques().getBoolean("chapeau.au-clic", true)) {
            return;
        }
        PlayerInventory sac = (PlayerInventory) event.getClickedInventory();
        ItemStack casque = sac.getHelmet();
        if (maudit(joueur, casque)) {
            return;
        }
        event.setCancelled(true);
        ItemStack pose = souris.clone();
        ItemStack ancien = casque == null ? null : casque.clone();
        // L'échange se fait dans le même clic : rien ne reste un tick en double
        sac.setHelmet(pose);
        event.getView().setCursor(ancien);
    }

    @Override
    protected List<String> proposer(CommandSender sender, String nom, String tape, String[] args) {
        return args.length == 1 ? mots("remove", "wear") : List.of();
    }
}
