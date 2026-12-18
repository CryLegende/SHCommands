package org.Cry_Legende.sHCommands.tirages;

import org.Cry_Legende.sHCommands.Messages;
import org.Cry_Legende.sHCommands.SHCommands;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabExecutor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * /rc : tirage au sort pondéré d'un lot de commandes dans une liste de tirages.yml, lancé par les boîtes, les lucky
 * blocks, les PNJ, les quêtes, les bons et les menus.
 * <pre>/rc &lt;liste&gt; [joueur] | info [liste] | reload</pre>
 * Les commandes du lot partent de la console, dans le fil de celui qui lance le tirage : les plugins qui appellent
 * /rc regardent ce que le joueur a reçu juste après.
 */
public final class Tirages implements TabExecutor {

    private static final String DROIT_TIRAGE = "shcommands.random";
    private static final String DROIT_INFO = "shcommands.admin.random";
    private static final String DROIT_RELOAD = "shcommands.admin.reload";
    private static final int APERCU = 70;

    private final SHCommands plugin;
    /** Remplacées d'un coup au rechargement : les tirages lancés depuis d'autres fils voient l'ancien ou le nouvel état. */
    private volatile Listes listes = Listes.VIDE;

    public Tirages(SHCommands plugin) {
        this.plugin = plugin;
    }

    /** Branche la commande ; à appeler une seule fois, au démarrage. */
    public void enregistrer() {
        PluginCommand commande = plugin.getCommand("rc");
        commande.setExecutor(this);
        commande.setTabCompleter(this);
    }

    /** Relit les listes de tirages.yml. Un lot mal écrit est ignoré avec un avertissement dans la console. */
    public void recharger(ConfigurationSection config) {
        Listes nouvelles = Listes.lire(config.getConfigurationSection("listes"), plugin.getLogger());
        listes = nouvelles;
        plugin.getLogger().info("Tirages : " + nouvelles.toutes().size() + " liste(s), " + nouvelles.nombreDeLots() + " lot(s)"
            + (nouvelles.avertissements() > 0 ? ", " + nouvelles.avertissements() + " ignoré(s) (détail ci-dessus)." : "."));
    }

    @Override
    public boolean onCommand(CommandSender a, Command commande, String label, String[] args) {
        Messages t = plugin.messages();
        if (args.length == 0) {
            usage(a, t);
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "reload" -> {
                if (a.hasPermission(DROIT_RELOAD)) {
                    plugin.rechargerModule(a, "tirages");
                } else {
                    usage(a, t);
                }
            }
            case "info" -> {
                if (a.hasPermission(DROIT_INFO) && args.length <= 2) {
                    info(a, t, args.length == 2 ? args[1] : null);
                } else {
                    usage(a, t);
                }
            }
            default -> {
                if (a.hasPermission(DROIT_TIRAGE) && args.length <= 2) {
                    tirer(a, t, args[0], args.length == 2 ? args[1] : null);
                } else {
                    usage(a, t);
                }
            }
        }
        return true;
    }

    private void tirer(CommandSender a, Messages t, String nom, String joueur) {
        Listes.Liste liste = listes.trouver(nom);
        if (liste == null) {
            t.send(a, "tirages.tirage.liste-inconnue", "%liste%", nom);
            return;
        }
        if (joueur == null && liste.veutJoueur()) {
            t.send(a, "tirages.tirage.joueur-manquant", "%liste%", liste.nom());
            return;
        }
        Listes.Lot lot = liste.tirer();
        if (lot == null) {
            t.send(a, "tirages.tirage.liste-vide", "%liste%", liste.nom());
            return;
        }
        for (String c : lot.commandes()) {
            String ligne = joueur == null ? c : c.replace(Listes.JOUEUR, joueur);
            try {
                if (!Bukkit.dispatchCommand(Bukkit.getConsoleSender(), ligne)) {
                    t.send(a, "tirages.tirage.commande-refusee", "%liste%", liste.nom(), "%commande%", ligne);
                }
            } catch (RuntimeException e) {
                t.send(a, "tirages.tirage.commande-en-erreur", "%liste%", liste.nom(), "%commande%", ligne,
                    "%erreur%", String.valueOf(e.getMessage()));
            }
        }
    }

    private void info(CommandSender a, Messages t, String nom) {
        Listes actuelles = listes;
        if (nom == null) {
            t.send(a, "tirages.info.listes-titre", "%nombre%", String.valueOf(actuelles.toutes().size()));
            for (Listes.Liste l : actuelles.toutes()) {
                t.send(a, "tirages.info.listes-ligne", "%liste%", l.nom(), "%lots%", String.valueOf(l.lots().size()),
                    "%total%", String.valueOf(l.total()));
            }
            return;
        }
        Listes.Liste l = actuelles.trouver(nom);
        if (l == null) {
            t.send(a, "tirages.tirage.liste-inconnue", "%liste%", nom);
            return;
        }
        t.send(a, "tirages.info.lots-titre", "%liste%", l.nom(), "%lots%", String.valueOf(l.lots().size()),
            "%total%", String.valueOf(l.total()));
        for (Listes.Lot lot : l.lots()) {
            String premiere = lot.commandes().getFirst();
            String apercu = premiere.length() > APERCU ? premiere.substring(0, APERCU) + "…" : premiere;
            int autres = lot.commandes().size() - 1;
            String suite = autres > 0 ? t.get("tirages.info.lots-autres", "%nombre%", String.valueOf(autres)) : "";
            if (lot.poids() == 0) {
                t.send(a, "tirages.info.lot-de-cote", "%commande%", apercu, "%autres%", suite);
            } else {
                t.send(a, "tirages.info.lots-ligne", "%chance%", pourcent(lot.poids(), l.total()), "%poids%",
                    String.valueOf(lot.poids()), "%commande%", apercu, "%autres%", suite);
            }
        }
    }

    private void usage(CommandSender a, Messages t) {
        List<String> formes = new ArrayList<>();
        if (a.hasPermission(DROIT_TIRAGE)) {
            formes.add(t.get("tirages.usage-formes.tirage"));
        }
        if (a.hasPermission(DROIT_INFO)) {
            formes.add(t.get("tirages.usage-formes.info"));
        }
        if (a.hasPermission(DROIT_RELOAD)) {
            formes.add(t.get("tirages.usage-formes.reload"));
        }
        if (formes.isEmpty()) {
            t.send(a, "tirages.aucune-permission");
        } else {
            t.send(a, "tirages.usage", "%usage%", String.join(t.get("tirages.usage-formes.separateur"), formes));
        }
    }

    /** « 65 % », « 12,5 % », « 0,25 % ». */
    static String pourcent(long poids, long total) {
        double p = total == 0 ? 0 : poids * 100.0 / total;
        String s = String.format(Locale.ROOT, p >= 10 ? "%.1f" : "%.2f", p);
        s = s.replaceAll("0+$", "").replaceAll("\\.$", "");
        return s.replace('.', ',') + " %";
    }

    @Override
    public List<String> onTabComplete(CommandSender a, Command commande, String label, String[] args) {
        List<String> propositions = new ArrayList<>();
        Listes actuelles = listes;
        if (args.length == 1) {
            if (a.hasPermission(DROIT_TIRAGE)) {
                for (Listes.Liste l : actuelles.toutes()) {
                    propositions.add(l.nom());
                }
            }
            if (a.hasPermission(DROIT_INFO)) {
                propositions.add("info");
            }
            if (a.hasPermission(DROIT_RELOAD)) {
                propositions.add("reload");
            }
        } else if (args.length == 2) {
            if (args[0].equalsIgnoreCase("info")) {
                if (a.hasPermission(DROIT_INFO)) {
                    for (Listes.Liste l : actuelles.toutes()) {
                        propositions.add(l.nom());
                    }
                }
            } else if (a.hasPermission(DROIT_TIRAGE) && actuelles.trouver(args[0]) != null) {
                for (Player p : Bukkit.getOnlinePlayers()) {
                    propositions.add(p.getName());
                }
            }
        }
        String debut = args[args.length - 1].toLowerCase(Locale.ROOT);
        propositions.removeIf(p -> !p.toLowerCase(Locale.ROOT).startsWith(debut));
        return propositions;
    }
}
