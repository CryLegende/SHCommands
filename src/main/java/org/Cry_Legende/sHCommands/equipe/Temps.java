package org.Cry_Legende.sHCommands.equipe;

import org.Cry_Legende.sHCommands.SHCommands;
import org.Cry_Legende.sHCommands.commun.Commande;
import org.Cry_Legende.sHCommands.commun.Heures;
import org.Cry_Legende.sHCommands.commun.Joueurs;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalLong;

/**
 * /time [set|add] <heure> [monde|*], /day et /night : l'heure des mondes. Un joueur change celle du sien, la console celle
 * de tous. Les autres sous-commandes du jeu (query, pause…) partent à /minecraft:time.
 */
public final class Temps extends Commande {

    public Temps(SHCommands plugin) {
        super(plugin);
    }

    @Override
    protected void lancer(CommandSender sender, String nom, String tape, String[] args) {
        if (!peut(sender, "shcommands.time")) {
            return;
        }
        boolean ajouter = false;
        String heure;
        String monde = null;
        if (args.length == 0) {
            heure = tape.endsWith("day") ? "day" : tape.endsWith("night") ? "night" : null;
        } else {
            String premier = Joueurs.mot(args[0], "set", "add");
            if (premier.equals("set") || premier.equals("add")) {
                if (args.length < 2) {
                    dire(sender, "equipe.temps.usage", "%commande%", tape);
                    return;
                }
                ajouter = premier.equals("add");
                heure = args[1];
                monde = args.length > 2 ? args[2] : null;
            } else {
                heure = args[0];
                monde = args.length > 1 ? args[1] : null;
            }
        }
        OptionalLong ticks = OptionalLong.empty();
        if (heure != null) {
            // Un nombre seul compte en ticks ici, pas en heures et minutes
            ticks = Heures.lire(heure.matches("[0-9]{1,12}") ? heure + "t" : heure);
            if (ticks.isEmpty()) {
                // Les autres formes sont celles du jeu
                Bukkit.dispatchCommand(sender, "minecraft:time " + String.join(" ", args));
                return;
            }
        }
        List<World> mondes = mondes(sender, monde);
        if (mondes.isEmpty()) {
            dire(sender, "equipe.temps.monde-inconnu");
            return;
        }
        if (heure == null) {
            lire(sender, mondes);
            return;
        }
        if (!sender.hasPermission("shcommands.time.set")) {
            dire(sender, "equipe.temps.refuse");
            return;
        }
        boolean ajoute = ajouter;
        long valeur = ticks.getAsLong();
        plugin.surGlobal(() -> regler(sender, mondes, valeur, ajoute));
    }

    private static List<World> mondes(CommandSender sender, String demande) {
        if (demande == null) {
            return sender instanceof Player joueur ? List.of(joueur.getWorld()) : List.copyOf(Bukkit.getWorlds());
        }
        if (demande.equals("*") || demande.equalsIgnoreCase("all")) {
            return List.copyOf(Bukkit.getWorlds());
        }
        World monde = Bukkit.getWorld(demande);
        return monde == null ? List.of() : List.of(monde);
    }

    private void lire(CommandSender sender, List<World> mondes) {
        for (World monde : mondes) {
            String[] h = Heures.ecritures(monde.getTime());
            String heure = messages().get("heure", "%h24%", h[0], "%h12%", h[1], "%ticks%", h[2]);
            if (mondes.size() == 1) {
                dire(sender, "equipe.temps.seul", "%heure%", heure);
            } else {
                dire(sender, "equipe.temps.actuel", "%heure%", heure, "%monde%", monde.getName());
            }
        }
    }

    private void regler(CommandSender sender, List<World> mondes, long ticks, boolean ajoute) {
        List<String> noms = new ArrayList<>();
        for (World monde : mondes) {
            long temps = monde.getTime();
            if (!ajoute) {
                temps -= temps % 24000;
            }
            monde.setTime(temps + (ajoute ? 0 : 24000) + ticks);
            noms.add(monde.getName());
        }
        dire(sender, ajoute ? "equipe.temps.ajoute" : "equipe.temps.regle", "%heure%", ticks + " ticks",
            "%mondes%", String.join(", ", noms));
    }

    @Override
    protected List<String> proposer(CommandSender sender, String nom, String tape, String[] args) {
        if (args.length == 1) {
            return sender.hasPermission("shcommands.time.set") ? mots("set", "add") : List.of();
        }
        if (args.length == 2) {
            return args[0].equalsIgnoreCase("add") ? mots("1000", "2000", "3000") : Heures.PROPOSITIONS;
        }
        return args.length == 3 ? Bukkit.getWorlds().stream().map(World::getName).toList() : List.of();
    }
}
