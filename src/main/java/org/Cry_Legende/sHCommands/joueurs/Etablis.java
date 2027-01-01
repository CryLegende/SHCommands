package org.Cry_Legende.sHCommands.joueurs;

import org.Cry_Legende.sHCommands.SHCommands;
import org.Cry_Legende.sHCommands.commun.Commande;
import org.Cry_Legende.socle.Couleurs;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** /craft, /anvil, /stonecutter, /grindstone et /trash : les établis ouverts sans bloc. */
public final class Etablis extends Commande {

    public Etablis(SHCommands plugin) {
        super(plugin);
    }

    @Override
    protected void lancer(CommandSender sender, String nom, String tape, String[] args) {
        Player joueur = soi(sender, tape);
        if (joueur == null || !peut(sender, "shcommands." + nom)) {
            return;
        }
        plugin.surJoueur(joueur, () -> {
            switch (nom) {
                case "craft" -> joueur.openWorkbench(null, true);
                case "anvil" -> joueur.openAnvil(null, true);
                case "stonecutter" -> joueur.openStonecutter(null, true);
                case "grindstone" -> joueur.openGrindstone(null, true);
                case "trash" -> {
                    dire(joueur, "joueurs.poubelle.ouverture");
                    joueur.openInventory(Bukkit.createInventory(joueur, 36,
                        Couleurs.composant(messages().raw("joueurs.poubelle.titre"))));
                }
                default -> { }
            }
        });
    }
}
