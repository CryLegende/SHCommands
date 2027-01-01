package org.Cry_Legende.sHCommands.joueurs;

import org.Cry_Legende.sHCommands.SHCommands;
import org.Cry_Legende.sHCommands.commun.Commande;
import org.Cry_Legende.sHCommands.commun.Ecart;
import org.Cry_Legende.sHCommands.commun.Joueurs;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;

import java.util.List;

/** /feed, /heal (un même délai pour les deux) et /ext. */
public final class Soins extends Commande {

    private final NamespacedKey dernierSoin;

    public Soins(SHCommands plugin) {
        super(plugin);
        this.dernierSoin = new NamespacedKey(plugin, "dernier-soin");
    }

    @Override
    protected void lancer(CommandSender sender, String nom, String tape, String[] args) {
        if (!peut(sender, "shcommands." + nom)) {
            return;
        }
        boolean autre = args.length > 0 && sender.hasPermission("shcommands." + nom + ".others");
        if (!autre && !(sender instanceof Player)) {
            soi(sender, tape);
            return;
        }
        // Le délai se compte aussi quand on vise quelqu'un d'autre, comme avant ; il est commun à /heal et /feed
        if (!nom.equals("ext") && sender instanceof Player joueur && !delai(joueur, nom)) {
            return;
        }
        List<Player> cibles = autre ? Joueurs.cibles(sender, args[0]) : List.of((Player) sender);
        if (cibles.isEmpty()) {
            dire(sender, "joueurs.introuvable");
            return;
        }
        for (Player cible : cibles) {
            plugin.surJoueur(cible, () -> appliquer(sender, nom, cible));
        }
    }

    private void appliquer(CommandSender sender, String nom, Player cible) {
        boolean autre = !cible.equals(sender);
        switch (nom) {
            case "heal" -> {
                if (soigner(sender, cible) && autre) {
                    dire(sender, "joueurs.soin.autre", "%joueur%", cible.getName());
                }
            }
            case "feed" -> {
                if (rassasier(cible)) {
                    dire(cible, "joueurs.repas.fait");
                    if (autre) {
                        dire(sender, "joueurs.repas.autre", "%joueur%", cible.getName());
                    }
                }
            }
            case "ext" -> {
                cible.setFireTicks(0);
                dire(cible, "joueurs.feu.eteint");
                if (autre) {
                    dire(sender, "joueurs.feu.autre", "%joueur%", cible.getName());
                }
            }
            default -> { }
        }
    }

    /** Vrai si le délai est passé ; il repart alors de maintenant. */
    private boolean delai(Player joueur, String nom) {
        if (joueur.hasPermission("shcommands." + nom + ".cooldown.bypass")) {
            return true;
        }
        long attente = plugin.pratiques().getLong("soins.delai-secondes", 300) * 1000;
        long maintenant = System.currentTimeMillis();
        Long dernier = joueur.getPersistentDataContainer().get(dernierSoin, PersistentDataType.LONG);
        if (dernier != null && attente > 0 && dernier <= maintenant && maintenant - dernier < attente) {
            dire(joueur, "joueurs.soin.delai", "%temps%", Ecart.texte(messages(), maintenant, dernier + attente));
            return false;
        }
        joueur.getPersistentDataContainer().set(dernierSoin, PersistentDataType.LONG, maintenant);
        return true;
    }

    private boolean soigner(CommandSender sender, Player cible) {
        if (cible.getHealth() <= 0) {
            dire(sender, "joueurs.soin.mort");
            return false;
        }
        AttributeInstance vie = cible.getAttribute(Attribute.MAX_HEALTH);
        double maximum = vie == null ? 20 : vie.getValue();
        EntityRegainHealthEvent gain = new EntityRegainHealthEvent(cible, Math.max(0, maximum - cible.getHealth()),
            EntityRegainHealthEvent.RegainReason.CUSTOM);
        if (!gain.callEvent()) {
            return false;
        }
        cible.setHealth(Math.max(0, Math.min(maximum, cible.getHealth() + gain.getAmount())));
        cible.setFoodLevel(20);
        cible.setFireTicks(0);
        cible.setRemainingAir(cible.getMaximumAir());
        dire(cible, "joueurs.soin.fait");
        if (plugin.pratiques().getBoolean("soins.retire-les-effets", true)) {
            for (PotionEffect effet : cible.getActivePotionEffects()) {
                cible.removePotionEffect(effet.getType());
            }
        }
        return true;
    }

    private static boolean rassasier(Player cible) {
        FoodLevelChangeEvent repas = new FoodLevelChangeEvent(cible, 30);
        if (!repas.callEvent()) {
            return false;
        }
        cible.setFoodLevel(Math.max(0, Math.min(20, repas.getFoodLevel())));
        cible.setSaturation(10);
        cible.setExhaustion(0);
        return true;
    }

    @Override
    protected List<String> proposer(CommandSender sender, String nom, String tape, String[] args) {
        return args.length == 1 && sender.hasPermission("shcommands." + nom + ".others")
            ? Joueurs.noms(sender) : List.of();
    }
}
