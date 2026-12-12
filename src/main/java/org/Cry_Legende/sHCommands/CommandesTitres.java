package org.Cry_Legende.sHCommands;

import org.Cry_Legende.sHCommands.ArgsTitre.Options;
import org.Cry_Legende.sHCommands.ArgsTitre.Parties;
import org.Cry_Legende.sHCommands.network.RemoteTargets;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.UnaryOperator;
import java.util.logging.Level;

/**
 * /st et /sa pour un joueur, /sbt et /sba pour tous les joueurs de ce serveur. Les deux premières suivent un joueur
 * d'un autre serveur du réseau quand SHNetwork est là, comme /sm.
 */
final class CommandesTitres implements TabExecutor {

    private static final List<String> OPTIONS_DUREE = List.of("-fadein=", "-stay=", "-fadeout=");

    private final SHCommands plugin;
    private final Messages messages;
    /** Joueurs des autres serveurs du réseau ; null sans SHNetwork. */
    private final RemoteTargets remote;

    CommandesTitres(SHCommands plugin, Messages messages, RemoteTargets remote) {
        this.plugin = plugin;
        this.messages = messages;
        this.remote = remote;
    }

    void register() {
        for (String nom : List.of("st", "sbt", "sa", "sba")) {
            plugin.getCommand(nom).setExecutor(this);
            plugin.getCommand(nom).setTabCompleter(this);
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String nom = command.getName().toLowerCase(Locale.ROOT);
        if (!sender.hasPermission(permission(nom))) {
            sender.sendMessage(messages.get("no-permission"));
            return true;
        }
        switch (nom) {
            case "st" -> titreJoueur(sender, args);
            case "sbt" -> titreServeur(sender, args);
            case "sa" -> barreJoueur(sender, args);
            case "sba" -> barreServeur(sender, args);
            default -> {
            }
        }
        return true;
    }

    private static String permission(String nom) {
        return nom.equals("sbt") || nom.equals("sba") ? "shcommands.broadcast" : "shcommands.use";
    }

    /** /st [options] joueur titre[\n sous-titre] */
    private void titreJoueur(CommandSender sender, String[] args) {
        Options options = ArgsTitre.options(args, plugin.dureesTitres());
        if (args.length - options.suite() < 2) {
            sender.sendMessage(messages.get("st-usage"));
            return;
        }
        String pseudo = args[options.suite()];
        String texte = texte(args, options.suite() + 1);
        Player cible = Bukkit.getPlayerExact(pseudo);
        if (cible != null) {
            Parties parties = ArgsTitre.parties(texte);
            Affichage.titre(plugin, cible, parties.titre(), parties.sousTitre(), options.durees(), 0);
        } else {
            // Les options partent telles qu'elles ont été tapées : l'autre serveur applique ses propres durées par défaut
            String tete = String.join(" ", Arrays.copyOfRange(args, 0, options.suite()));
            String suite = ArgsTitre.enUneLigne(texte);
            if (!relayer(pseudo, nom -> "st " + (tete.isEmpty() ? "" : tete + " ") + nom + " " + suite)) {
                sender.sendMessage(messages.get("st-player-not-found"));
                return;
            }
        }
        confirmer(sender, "st-sent", "%player%", cible != null ? cible.getName() : pseudo);
    }

    /** /sbt [options] titre[\n sous-titre] : les joueurs de ce serveur seulement. */
    private void titreServeur(CommandSender sender, String[] args) {
        Options options = ArgsTitre.options(args, plugin.dureesTitres());
        if (args.length - options.suite() < 1) {
            sender.sendMessage(messages.get("sbt-usage"));
            return;
        }
        Parties parties = ArgsTitre.parties(texte(args, options.suite()));
        // Copie : une commande lancée pendant la boucle peut faire partir un joueur
        List<Player> joueurs = new ArrayList<>(Bukkit.getOnlinePlayers());
        for (Player joueur : joueurs) {
            Affichage.titre(plugin, joueur, parties.titre(), parties.sousTitre(), options.durees(), 0);
        }
        confirmer(sender, "sbt-sent", "%count%", String.valueOf(joueurs.size()));
    }

    /** /sa [options] joueur texte */
    private void barreJoueur(CommandSender sender, String[] args) {
        int debut = ArgsTitre.options(args, plugin.dureesTitres()).suite();
        if (args.length - debut < 2) {
            sender.sendMessage(messages.get("sa-usage"));
            return;
        }
        String pseudo = args[debut];
        String texte = texte(args, debut + 1);
        Player cible = Bukkit.getPlayerExact(pseudo);
        if (cible != null) {
            Affichage.barre(plugin, cible, texte, 0);
        } else {
            String suite = ArgsTitre.enUneLigne(texte);
            if (!relayer(pseudo, nom -> "sa " + nom + " " + suite)) {
                sender.sendMessage(messages.get("sa-player-not-found"));
                return;
            }
        }
        confirmer(sender, "sa-sent", "%player%", cible != null ? cible.getName() : pseudo);
    }

    /** /sba [options] texte : les joueurs de ce serveur seulement. */
    private void barreServeur(CommandSender sender, String[] args) {
        int debut = ArgsTitre.options(args, plugin.dureesTitres()).suite();
        if (args.length - debut < 1) {
            sender.sendMessage(messages.get("sba-usage"));
            return;
        }
        String texte = texte(args, debut);
        List<Player> joueurs = new ArrayList<>(Bukkit.getOnlinePlayers());
        for (Player joueur : joueurs) {
            Affichage.barre(plugin, joueur, texte, 0);
        }
        confirmer(sender, "sba-sent", "%count%", String.valueOf(joueurs.size()));
    }

    /** Les arguments à partir de {@code debut}, remis bout à bout. */
    private static String texte(String[] args, int debut) {
        return String.join(" ", Arrays.copyOfRange(args, debut, args.length));
    }

    /** Une ligne pour un joueur qui a tapé la commande ; la console, qui les lance par milliers depuis les menus, n'en reçoit pas. */
    private void confirmer(CommandSender sender, String cle, String marqueur, String valeur) {
        if (sender instanceof Player) {
            sender.sendMessage(messages.get(cle, marqueur, valeur));
        }
    }

    /** Fait exécuter la commande sur le serveur où se trouve le joueur. Faux s'il n'est nulle part ailleurs. */
    private boolean relayer(String pseudo, UnaryOperator<String> commande) {
        if (remote == null) {
            return false;
        }
        try {
            return remote.relay(pseudo, commande);
        } catch (RuntimeException | LinkageError e) {
            plugin.getLogger().log(Level.WARNING, "SHNetwork n'a pas pu relayer la commande pour " + pseudo + " : " + e);
            return false;
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        String nom = command.getName().toLowerCase(Locale.ROOT);
        if (!sender.hasPermission(permission(nom)) || args.length == 0) {
            return List.of();
        }
        String saisi = args[args.length - 1].toLowerCase(Locale.ROOT);
        List<String> propositions = new ArrayList<>();
        switch (nom) {
            case "st", "sbt" -> {
                // Options et joueur se tapent en tête : plus rien à proposer une fois le premier mot du texte commencé
                if (ArgsTitre.options(Arrays.copyOfRange(args, 0, args.length - 1), plugin.dureesTitres()).suite() < args.length - 1) {
                    return List.of();
                }
                for (String option : OPTIONS_DUREE) {
                    if (option.startsWith(saisi) && Arrays.stream(args).noneMatch(a -> a.toLowerCase(Locale.ROOT).startsWith(option))) {
                        propositions.add(option);
                    }
                }
                if (nom.equals("st") && !saisi.startsWith("-")) {
                    ajouterJoueurs(propositions, saisi);
                }
            }
            case "sa" -> {
                if (args.length == 1) {
                    ajouterJoueurs(propositions, saisi);
                }
            }
            default -> {
            }
        }
        return propositions;
    }

    private static void ajouterJoueurs(List<String> propositions, String debut) {
        for (Player joueur : Bukkit.getOnlinePlayers()) {
            if (joueur.getName().toLowerCase(Locale.ROOT).startsWith(debut)) {
                propositions.add(joueur.getName());
            }
        }
    }
}
