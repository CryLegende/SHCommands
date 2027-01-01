package org.Cry_Legende.sHCommands.joueurs;

import org.Cry_Legende.sHCommands.SHCommands;
import org.Cry_Legende.sHCommands.commun.Commande;
import org.Cry_Legende.sHCommands.commun.Joueurs;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * /speed (et /flyspeed, /walkspeed) : de 1, la vitesse normale, à 10. Sans « fly » ni « walk », celle de ce qu'on est en
 * train de faire. Un joueur qui n'a plus le droit retrouve la vitesse normale à la connexion.
 */
public final class Vitesse extends Commande implements Listener {

    private static final float VOL = 0.1f;
    private static final float MARCHE = 0.2f;

    public Vitesse(SHCommands plugin) {
        super(plugin);
    }

    @Override
    protected void lancer(CommandSender sender, String nom, String tape, String[] args) {
        if (!peut(sender, "shcommands.speed")) {
            return;
        }
        Boolean vol = switch (tape) {
            case "flyspeed", "fspeed" -> true;
            case "walkspeed", "wspeed" -> false;
            default -> null;
        };
        int i = 0;
        if (args.length >= 2 && lireNombre(args[0]) == null) {
            String genre = Joueurs.mot(args[0], "fly", "walk");
            if (genre.startsWith("f") || genre.startsWith("w") || genre.equals("run")) {
                vol = genre.startsWith("f");
                i = 1;
            }
        }
        Float demande = args.length > i ? lireNombre(args[i]) : null;
        if (demande == null) {
            dire(sender, "joueurs.vitesse.usage", "%commande%", tape);
            return;
        }
        Player cible = null;
        if (args.length > i + 1 && sender.hasPermission("shcommands.speed.others")) {
            cible = args[i + 1].length() >= 2 ? Joueurs.trouver(sender, args[i + 1]) : null;
            if (cible == null) {
                dire(sender, "joueurs.introuvable");
                return;
            }
        } else if (sender instanceof Player joueur) {
            cible = joueur;
        }
        if (cible == null) {
            dire(sender, "joueurs.vitesse.usage", "%commande%", tape);
            return;
        }
        Player choisi = cible;
        Boolean genre = vol;
        plugin.surJoueur(choisi, () -> regler(sender, choisi, genre, demande));
    }

    private void regler(CommandSender sender, Player cible, Boolean demandeVol, float demande) {
        boolean vol = demandeVol != null ? demandeVol : cible.isFlying();
        // Sans le droit d'un des deux genres, la commande règle l'autre
        if (sender instanceof Player) {
            boolean peutVoler = sender.hasPermission("shcommands.speed.fly");
            boolean peutMarcher = sender.hasPermission("shcommands.speed.walk");
            if (!((vol && peutVoler) || (!vol && peutMarcher) || (!peutVoler && !peutMarcher))) {
                vol = !peutMarcher;
            }
        }
        float choisie = Math.max(0.0001f, Math.min(10f, demande));
        float vitesse = reelle(choisie, vol ? VOL : MARCHE, maximum(sender, vol));
        if (vol) {
            cible.setFlySpeed(vitesse);
        } else {
            cible.setWalkSpeed(vitesse);
        }
        dire(sender, "joueurs.vitesse.reglee", "%genre%", messages().raw("joueurs.vitesse." + (vol ? "en-vol" : "a-pied")),
            "%vitesse%", ecrire(choisie), "%joueur%", cible.getName());
    }

    private float maximum(CommandSender sender, boolean vol) {
        if (sender.hasPermission("shcommands.speed.bypass")) {
            return 1f;
        }
        return (float) plugin.pratiques().getDouble(vol ? "vitesse.maximum-vol" : "vitesse.maximum-marche", 0.8);
    }

    /** De 0 à 1, une part de la vitesse normale ; de 1 à 10, de la normale au maximum. */
    static float reelle(float demande, float normale, float maximum) {
        if (demande < 1f) {
            return normale * demande;
        }
        return Math.min(1f, (demande - 1f) / 9f * (maximum - normale) + normale);
    }

    static Float lireNombre(String texte) {
        try {
            float valeur = Float.parseFloat(texte.replace(',', '.'));
            return Float.isFinite(valeur) ? valeur : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    static String ecrire(float valeur) {
        String texte = String.format(Locale.ROOT, "%.2f", valeur);
        return texte.replaceAll("0+$", "").replaceAll("\\.$", "");
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onConnexion(PlayerJoinEvent event) {
        Player joueur = event.getPlayer();
        if (!joueur.hasPermission("shcommands.speed")) {
            joueur.setFlySpeed(VOL);
            joueur.setWalkSpeed(MARCHE);
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onChangementDeMonde(PlayerChangedWorldEvent event) {
        Player joueur = event.getPlayer();
        if (!joueur.hasPermission("shcommands.speed")) {
            joueur.setFlySpeed(VOL);
            joueur.setWalkSpeed(MARCHE);
            return;
        }
        boolean libre = joueur.hasPermission("shcommands.speed.bypass");
        float vol = (float) plugin.pratiques().getDouble("vitesse.maximum-vol", 0.8);
        float marche = (float) plugin.pratiques().getDouble("vitesse.maximum-marche", 0.8);
        // Redite presque à l'identique : le client la reprend après son changement de monde
        joueur.setFlySpeed(!libre && joueur.getFlySpeed() > vol ? vol : joueur.getFlySpeed() * 0.99999f);
        if (!libre && joueur.getWalkSpeed() > marche) {
            joueur.setWalkSpeed(marche);
        }
    }

    @Override
    protected List<String> proposer(CommandSender sender, String nom, String tape, String[] args) {
        if (args.length == 1) {
            return mots("walk", "fly", "1", "1.5", "1.75", "2");
        }
        if (args.length == 2 && lireNombre(args[0]) == null) {
            return mots("1", "1.5", "1.75", "2");
        }
        return sender.hasPermission("shcommands.speed.others") ? new ArrayList<>(Joueurs.noms(sender)) : List.of();
    }
}
