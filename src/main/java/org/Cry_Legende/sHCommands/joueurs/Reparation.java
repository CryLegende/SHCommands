package org.Cry_Legende.sHCommands.joueurs;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import org.Cry_Legende.sHCommands.SHCommands;
import org.Cry_Legende.sHCommands.commun.Commande;
import org.Cry_Legende.sHCommands.commun.Joueurs;
import org.Cry_Legende.socle.Couleurs;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/** /repair (et /fix) : l'objet en main, ou tout l'inventaire avec « all ». */
public final class Reparation extends Commande {

    public Reparation(SHCommands plugin) {
        super(plugin);
    }

    @Override
    protected void lancer(CommandSender sender, String nom, String tape, String[] args) {
        Player joueur = soi(sender, tape);
        if (joueur == null || !peut(sender, "shcommands.repair")) {
            return;
        }
        String quoi = args.length == 0 ? "hand" : Joueurs.mot(args[0], "hand", "all", "*");
        switch (quoi) {
            case "hand" -> plugin.surJoueur(joueur, () -> main(joueur));
            case "all", "*" -> {
                if (!joueur.hasPermission("shcommands.repair.all")) {
                    // Un bouton [/repair] propose de réparer au moins l'objet en main
                    joueur.sendMessage(Couleurs.composant(messages().raw("joueurs.reparation.tout-reserve"))
                        .replaceText(r -> r.matchLiteral("[/repair]").replacement(Couleurs.composant("&e[/repair]")
                            .clickEvent(net.kyori.adventure.text.event.ClickEvent.runCommand("/repair")))));
                    return;
                }
                plugin.surJoueur(joueur, () -> tout(joueur));
            }
            default -> dire(sender, "joueurs.reparation.usage", "%commande%", tape);
        }
    }

    private void main(Player joueur) {
        ItemStack objet = joueur.getInventory().getItemInMainHand();
        if (!reparable(objet.getType())) {
            dire(joueur, "joueurs.reparation.impossible");
        } else if (!abime(objet)) {
            dire(joueur, "joueurs.reparation.deja-bon");
        } else if (!enchantementPermis(joueur, objet)) {
            dire(joueur, "joueurs.reparation.enchante");
        } else {
            reparer(objet);
            joueur.getInventory().setItemInMainHand(objet);
            annoncer(joueur, List.of(nom(objet)));
        }
    }

    private void tout(Player joueur) {
        List<Component> repares = new ArrayList<>();
        ItemStack[] contenu = joueur.getInventory().getContents();
        boolean armure = joueur.hasPermission("shcommands.repair.armor");
        for (int i = 0; i < contenu.length; i++) {
            // 36 à 39 : l'armure ; 40 : la main secondaire, réparée avec le sac
            if (i >= 36 && i < 40 && !armure) {
                continue;
            }
            ItemStack objet = contenu[i];
            if (objet != null && reparable(objet.getType()) && abime(objet) && enchantementPermis(joueur, objet)) {
                reparer(objet);
                joueur.getInventory().setItem(i, objet);
                repares.add(nom(objet));
            }
        }
        if (repares.isEmpty()) {
            dire(joueur, "joueurs.reparation.rien");
        } else {
            annoncer(joueur, repares);
        }
    }

    private static boolean reparable(Material genre) {
        return !genre.isAir() && !genre.isBlock() && genre.getMaxDurability() > 0;
    }

    private static boolean abime(ItemStack objet) {
        return objet.getItemMeta() instanceof Damageable meta && meta.hasDamage() && meta.getDamage() > 0;
    }

    private boolean enchantementPermis(Player joueur, ItemStack objet) {
        return objet.getEnchantments().isEmpty()
            || plugin.pratiques().getBoolean("reparation.objets-enchantes", true)
            || joueur.hasPermission("shcommands.repair.enchanted");
    }

    private static void reparer(ItemStack objet) {
        ItemMeta meta = objet.getItemMeta();
        ((Damageable) meta).setDamage(0);
        objet.setItemMeta(meta);
    }

    /** Le nom que le joueur voit sur l'objet, dans sa langue quand c'est celui du jeu. */
    private static Component nom(ItemStack objet) {
        ItemMeta meta = objet.getItemMeta();
        return meta.hasDisplayName() ? meta.displayName() : Component.translatable(objet.translationKey());
    }

    private void annoncer(Player joueur, List<Component> noms) {
        Component liste = Component.join(JoinConfiguration.separator(Component.text(", ")), noms);
        Component texte = Couleurs.composant(messages().raw("joueurs.reparation.fait"));
        joueur.sendMessage(texte.replaceText(r -> r.matchLiteral("%objets%").replacement(liste)));
    }

    @Override
    protected List<String> proposer(CommandSender sender, String nom, String tape, String[] args) {
        if (args.length != 1) {
            return List.of();
        }
        return sender.hasPermission("shcommands.repair.all") ? mots("hand", "all") : mots("hand");
    }
}
