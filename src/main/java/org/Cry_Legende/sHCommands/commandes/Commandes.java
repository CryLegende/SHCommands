package org.Cry_Legende.sHCommands.commandes;

import org.Cry_Legende.sHCommands.SHCommands;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabExecutor;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Les commandes personnalisées de commandes.yml : chacune affiche un texte (placeholders, liens cliquables, info-bulles)
 * et prend la place d'une commande du serveur qui porterait le même nom (/ping d'Essentials, /tps de Paper...).
 * Administration : {@code /shcustomscommands reload|list}.
 */
public final class Commandes implements TabExecutor {

    private static final List<String> SOUS_COMMANDES = List.of("reload", "list");

    private final SHCommands plugin;
    private final RegistreCommandes registre;
    private volatile boolean actif;

    public Commandes(SHCommands plugin) {
        this.plugin = plugin;
        this.registre = new RegistreCommandes(plugin);
    }

    /** Branche l'écouteur et la commande d'administration ; à appeler une seule fois, au démarrage. */
    public void enregistrer() {
        plugin.getServer().getPluginManager().registerEvents(new EcouteCommandes(registre), plugin);
        PluginCommand commande = plugin.getCommand("shcustomscommands");
        commande.setExecutor(this);
        commande.setTabCompleter(this);
    }

    /** Relit commandes.yml. À appeler depuis le thread principal. */
    public void recharger(ConfigurationSection config) {
        actif = config.getBoolean("actif", true);
        if (!actif) {
            registre.unload();
            registre.rafraichir();
            return;
        }
        registre.load(config);
        registre.rafraichir();
        plugin.getLogger().info("Commandes : " + registre.names().size() + " commande(s) personnalisée(s).");
    }

    /** Rend les commandes que les nôtres avaient remplacées. */
    public void arreter() {
        // Sans ça, un déchargement du plugin laisserait des commandes mortes et ferait perdre celles qu'elles remplacent
        registre.unload();
        if (!plugin.getServer().isStopping()) {
            registre.rafraichir();
        }
    }

    private static boolean peut(CommandSender sender, String sous) {
        return sender.hasPermission("shcommands.admin." + sous);
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, String @NotNull [] args) {
        List<String> permises = SOUS_COMMANDES.stream().filter(s -> peut(sender, s)).toList();
        String sous = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        if (permises.isEmpty() || (SOUS_COMMANDES.contains(sous) && !permises.contains(sous))) {
            plugin.messages().send(sender, "no-permission");
        } else if (sous.equals("reload") && args.length == 1) {
            plugin.rechargerModule(sender, "commandes");
        } else if (sous.equals("list") && args.length == 1) {
            liste(sender);
        } else {
            plugin.messages().send(sender, "commandes.usage-available", "%subcommands%", String.join("|", permises));
        }
        return true;
    }

    /** Les commandes chargées, et celles qu'un autre plugin a reprises depuis. */
    public void liste(CommandSender sender) {
        plugin.surGlobal(() -> listeGlobale(sender));
    }

    private void listeGlobale(CommandSender sender) {
        List<String> noms = registre.names();
        plugin.messages().send(sender, "commandes.list",
            "%loaded-commands%", String.valueOf(noms.size()),
            "%list-commands%", String.join(", ", noms));
        Map<String, String> reprises = registre.overridden();
        if (!reprises.isEmpty()) {
            plugin.messages().send(sender, "commandes.list-overridden", "%overridden-commands%",
                reprises.entrySet().stream().map(e -> e.getKey() + " (" + e.getValue() + ")").collect(Collectors.joining(", ")));
        }
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, String @NotNull [] args) {
        if (args.length != 1) {
            return List.of();
        }
        String saisi = args[0].toLowerCase(Locale.ROOT);
        return SOUS_COMMANDES.stream().filter(s -> peut(sender, s) && s.startsWith(saisi)).toList();
    }
}
