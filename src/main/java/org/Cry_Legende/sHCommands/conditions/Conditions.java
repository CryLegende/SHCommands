package org.Cry_Legende.sHCommands.conditions;

import org.Cry_Legende.sHCommands.SHCommands;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandException;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabExecutor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * /ccmd (alias /cc) : une commande qui ne part que si une condition est vraie.
 * <pre>/ccmd &lt;joueur&gt; if|unless &lt;condition&gt; do &lt;commande&gt;
 * /ccmd cooldown &lt;clé&gt;</pre>
 * La condition ne contient pas d'espace ; la commande est lancée par celui qui tape /ccmd (la console, depuis une
 * récompense). Plusieurs commandes se suivent avec {@code /<ticks>/} devant chacune pour les décaler.
 */
public final class Conditions implements TabExecutor, Listener {

    /** /<ticks>/ devant une commande, au début ou après une espace : une adresse ou une fraction dans un texte n'en est pas un. */
    private static final Pattern DECALAGE = Pattern.compile("(?<!\\S)/([0-9]{1,9})/");
    private static final String DROIT = "shcommands.conditions";
    private static final String DROIT_RELOAD = "shcommands.admin.reload";
    /** Formes préfixées sous lesquelles les récompenses de vote et les files de commandes appelaient l'ancien plugin. */
    private static final List<String> ANCIENNES_FORMES = List.of("conditionalcommands:ccmd", "conditionalcommands:cc");

    private final SHCommands plugin;
    private final Valeurs valeurs = new Valeurs();
    private volatile boolean actif;
    private volatile boolean dev;
    private boolean anciennesFormes;
    private volatile boolean ancienneSignalee;

    public Conditions(SHCommands plugin) {
        this.plugin = plugin;
    }

    /** Branche la commande ; à appeler une seule fois, au démarrage. */
    public void enregistrer() {
        PluginCommand commande = plugin.getCommand("ccmd");
        commande.setExecutor(this);
        commande.setTabCompleter(this);
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        for (Player joueur : Bukkit.getOnlinePlayers()) {
            valeurs.connecte(joueur);
        }
    }

    /**
     * Évalue une condition écrite comme celles de /ccmd pour un joueur : placeholders de PlaceholderAPI, puis
     * -valeurs-, puis la comparaison. À appeler sur le fil du joueur.
     *
     * @throws IllegalArgumentException si la condition ne se lit pas (message lisible pour la console)
     */
    public boolean verifier(String condition, Player joueur) {
        String texte = valeurs.remplacer(SHCommands.placeholders(joueur, condition), joueur);
        try {
            return new Expression(texte).evaluate();
        } catch (Expression.ParseException e) {
            throw new IllegalArgumentException("« " + texte + " » : " + e.getMessage(), e);
        }
    }

    /** Relit conditions.yml. */
    public void recharger(ConfigurationSection config) {
        actif = config.getBoolean("actif", true);
        dev = config.getBoolean("dev", false);
        boolean anciennes = actif && config.getBoolean("anciennes-formes", true);
        if (anciennes != anciennesFormes) {
            anciennesFormes = anciennes;
            Map<String, Command> connues = Bukkit.getCommandMap().getKnownCommands();
            PluginCommand commande = plugin.getCommand("ccmd");
            for (String forme : ANCIENNES_FORMES) {
                if (anciennes) {
                    connues.put(forme, commande);
                } else if (connues.get(forme) == commande) {
                    connues.remove(forme);
                }
            }
        }
    }

    public void arreter() {
        if (anciennesFormes) {
            Map<String, Command> connues = Bukkit.getCommandMap().getKnownCommands();
            PluginCommand commande = plugin.getCommand("ccmd");
            for (String forme : ANCIENNES_FORMES) {
                if (connues.get(forme) == commande) {
                    connues.remove(forme);
                }
            }
            anciennesFormes = false;
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        valeurs.connecte(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        valeurs.deconnecte(event.getPlayer());
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission(DROIT_RELOAD)) {
                sender.sendMessage(plugin.messages().get("no-permission"));
            } else {
                plugin.rechargerModule(sender, "conditions");
            }
            return true;
        }
        if (!actif || !sender.hasPermission(DROIT)) {
            sender.sendMessage(plugin.messages().get("no-permission"));
            return true;
        }
        if (label.indexOf(':') >= 0 && !ancienneSignalee) {
            // Une seule ligne par démarrage : de quoi savoir si les formes préfixées servent encore
            ancienneSignalee = true;
            plugin.getLogger().info("/ccmd appelée sous la forme préfixée /" + label + " par " + sender.getName()
                + " : à remplacer par /ccmd, puis anciennes-formes: false dans conditions.yml quand plus rien ne l'utilise.");
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("cooldown")) {
            valeurs.marquer(args[1]);
            return true;
        }
        if (args.length < 5) {
            sender.sendMessage(plugin.messages().get("conditions.usage"));
            return true;
        }
        if (!args[3].equals("do")) {
            sender.sendMessage(plugin.messages().get("conditions.no-do"));
            return true;
        }
        String mode = args[1].toLowerCase(Locale.ROOT);
        if (!mode.equals("if") && !mode.equals("unless")) {
            sender.sendMessage(plugin.messages().get("conditions.usage"));
            return true;
        }

        Player joueur = Bukkit.getPlayerExact(args[0]);
        if (joueur == null) {
            if (dev) {
                sender.sendMessage(plugin.messages().get("conditions.offline", "%player%", args[0]));
            }
            return true;
        }

        String condition;
        try {
            condition = valeurs.remplacer(args[2], joueur);
        } catch (RuntimeException e) {
            sender.sendMessage(plugin.messages().get(dev ? "conditions.value-error-dev" : "conditions.value-error",
                "%error%", String.valueOf(e.getMessage())));
            if (dev) {
                plugin.getLogger().log(Level.WARNING, "/ccmd : valeur illisible dans " + args[2], e);
            }
            return true;
        }

        boolean vrai;
        try {
            Expression expression = new Expression(condition);
            vrai = expression.evaluate();
            if (dev) {
                plugin.getLogger().info("/ccmd : " + args[2] + " devient " + expression + " = " + vrai);
            }
        } catch (Expression.ParseException e) {
            sender.sendMessage(plugin.messages().get(dev ? "conditions.syntax-error-dev" : "conditions.syntax-error",
                "%condition%", condition, "%error%", String.valueOf(e.getMessage())));
            return true;
        }

        if (vrai == mode.equals("if")) {
            lancer(sender, String.join(" ", List.of(args).subList(4, args.length)));
        } else if (dev) {
            sender.sendMessage(plugin.messages().get("conditions.not-run", "%condition%", args[2], "%result%", String.valueOf(vrai)));
        }
        return true;
    }

    /** Une commande à lancer dans {@code ticks} ticks. */
    record Suite(long ticks, String commande) {
    }

    /** Les commandes de la suite {@code /<ticks>/ commande /<ticks>/ commande} ; ce qui n'a pas de délai devant part tout de suite. */
    static List<Suite> suites(String commande) {
        List<Suite> suites = new ArrayList<>();
        Matcher m = DECALAGE.matcher(commande);
        long ticks = 0;
        int debut = 0;
        while (m.find()) {
            suites.add(new Suite(ticks, commande.substring(debut, m.start()).trim()));
            ticks = Long.parseLong(m.group(1));
            debut = m.end();
        }
        suites.add(new Suite(ticks, commande.substring(debut).trim()));
        suites.removeIf(suite -> suite.commande().isEmpty());
        return suites;
    }

    private void lancer(CommandSender sender, String commande) {
        for (Suite suite : suites(commande)) {
            if (suite.ticks() <= 0) {
                executer(sender, suite.commande());
            } else {
                Bukkit.getGlobalRegionScheduler().runDelayed(plugin, tache -> executer(sender, suite.commande()), suite.ticks());
            }
        }
    }

    private void executer(CommandSender sender, String commande) {
        try {
            plugin.getServer().dispatchCommand(sender, commande);
        } catch (CommandException e) {
            sender.sendMessage(plugin.messages().get("conditions.run-error"));
            plugin.getLogger().log(Level.WARNING, "/ccmd : la commande « " + commande + " » a échoué", e);
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!actif || !sender.hasPermission(DROIT)) {
            return List.of();
        }
        String saisi = args[args.length - 1].toLowerCase(Locale.ROOT);
        List<String> propositions = new ArrayList<>();
        if (args.length == 1) {
            propositions.add("cooldown");
            if (sender.hasPermission(DROIT_RELOAD)) {
                propositions.add("reload");
            }
            for (Player joueur : Bukkit.getOnlinePlayers()) {
                propositions.add(joueur.getName());
            }
        } else if (args.length == 2 && !args[0].equalsIgnoreCase("cooldown")) {
            propositions.addAll(List.of("if", "unless"));
        } else if (args.length == 4) {
            propositions.add("do");
        }
        propositions.removeIf(p -> !p.toLowerCase(Locale.ROOT).startsWith(saisi));
        return propositions;
    }
}
