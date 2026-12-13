package org.Cry_Legende.sHCommands.commandes;

import org.Cry_Legende.sHCommands.SHCommands;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandMap;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Enregistre les commandes de commands-list dans la table des commandes du serveur.
 * Une commande qui porte déjà le même nom (Essentials, Paper...) est mise de côté puis rendue
 * quand la nôtre est retirée, pour qu'un rechargement ou un déchargement du plugin ne la fasse pas disparaître.
 */
final class RegistreCommandes {

    private static final String NAMESPACE = "shcommands";

    private final SHCommands plugin;
    private final List<CommandePerso> registered = new ArrayList<>();
    private final Map<String, Command> displaced = new HashMap<>();
    private volatile List<String> names = List.of();
    private volatile Set<String> cachees = Set.of();

    RegistreCommandes(SHCommands plugin) {
        this.plugin = plugin;
    }

    /** Noms des commandes chargées, dans l'ordre du fichier. */
    List<String> names() {
        return names;
    }

    /** Noms que l'auto-complétion ne doit pas proposer aux joueurs. */
    Set<String> cachees() {
        return cachees;
    }

    /** À appeler depuis le thread principal. */
    void load(ConfigurationSection config) {
        unload();
        ConfigurationSection section = config.getConfigurationSection("commands-list");
        if (section == null) {
            plugin.getLogger().warning("commandes.yml : section commands-list absente, aucune commande chargée.");
            return;
        }

        CommandMap commandMap = Bukkit.getCommandMap();
        Map<String, Command> known = commandMap.getKnownCommands();
        List<String> loaded = new ArrayList<>();
        Set<String> cache = new HashSet<>();

        for (String key : section.getKeys(false)) {
            ConfigurationSection commandSection = section.getConfigurationSection(key);
            if (commandSection == null) {
                continue;
            }
            SpecCommande spec = SpecCommande.parse(key, commandSection, plugin.getLogger());
            if (spec == null) {
                continue;
            }
            if (loaded.contains(spec.name())) {
                plugin.getLogger().warning("commands-list." + key + " : /" + spec.name() + " est déjà définie plus haut, ignorée.");
                continue;
            }

            Command existing = known.remove(spec.name());
            if (existing != null) {
                displaced.put(spec.name(), existing);
                plugin.getLogger().info("/" + spec.name() + " remplace la commande de " + owner(existing) + ".");
            }
            CommandePerso command = new CommandePerso(plugin, spec);
            if (!commandMap.register(NAMESPACE, command)) {
                plugin.getLogger().warning("/" + spec.name() + " : nom déjà pris, la commande n'est joignable que par /" + NAMESPACE + ":" + spec.name() + ".");
            }
            for (String alias : spec.aliases()) {
                if (known.get(alias) != command) {
                    plugin.getLogger().warning("/" + spec.name() + " : l'alias /" + alias + " est déjà pris par une autre commande, ignoré.");
                }
            }
            registered.add(command);
            loaded.add(spec.name());

            if (!spec.register()) {
                cache.add(spec.name());
                cache.add(NAMESPACE + ":" + spec.name());
                for (String alias : spec.aliases()) {
                    cache.add(alias);
                    cache.add(NAMESPACE + ":" + alias);
                }
            }
        }

        names = List.copyOf(loaded);
        cachees = Set.copyOf(cache);
    }

    /** Retire nos commandes (alias compris) et rend celles qu'elles avaient remplacées. À appeler depuis le thread principal. */
    void unload() {
        if (!registered.isEmpty()) {
            CommandMap commandMap = Bukkit.getCommandMap();
            Map<String, Command> known = commandMap.getKnownCommands();
            for (CommandePerso command : registered) {
                // Pas de parcours de keySet() : celui de Paper renvoie le nom de chaque commande, pas la clé (alias et préfixes manqueraient)
                for (String label : labels(command.spec())) {
                    if (known.get(label) == command) {
                        known.remove(label);
                    }
                }
                command.unregister(commandMap);
            }
            for (Map.Entry<String, Command> entry : displaced.entrySet()) {
                // Pas putIfAbsent : la table de Paper ne redéfinit que get/put/remove, le reste écrirait à côté
                if (!known.containsKey(entry.getKey())) {
                    known.put(entry.getKey(), entry.getValue());
                }
            }
        }
        registered.clear();
        displaced.clear();
        names = List.of();
        cachees = Set.of();
    }

    /** Toutes les clés sous lesquelles la commande est enregistrée. */
    private static List<String> labels(SpecCommande spec) {
        List<String> labels = new ArrayList<>();
        labels.add(spec.name());
        labels.add(NAMESPACE + ":" + spec.name());
        for (String alias : spec.aliases()) {
            labels.add(alias);
            labels.add(NAMESPACE + ":" + alias);
        }
        return labels;
    }

    /**
     * Commandes dont le nom a été repris par un autre plugin depuis leur enregistrement,
     * sous la forme nom -> classe de la commande qui répond maintenant.
     */
    Map<String, String> overridden() {
        Map<String, Command> known = Bukkit.getCommandMap().getKnownCommands();
        Map<String, String> taken = new LinkedHashMap<>();
        for (CommandePerso command : registered) {
            Command current = known.get(command.getName());
            if (current != command) {
                taken.put(command.getName(), current == null ? plugin.messages().raw("commandes.list-overridden-none") : owner(current));
            }
        }
        return taken;
    }

    private static String owner(Command command) {
        return command instanceof PluginCommand pluginCommand ? pluginCommand.getPlugin().getName() : command.getClass().getName();
    }

    /**
     * Reprend la main sur les noms qu'un autre plugin a pris après notre enregistrement : au démarrage, les commandes
     * Brigadier des plugins Paper (/koth d'AxKoth...) sont enregistrées après l'activation de tous les plugins, et un
     * rechargement des datapacks recrée aussi celles du serveur. À appeler depuis le thread principal.
     */
    void reprendre() {
        if (registered.isEmpty()) {
            return;
        }
        CommandMap commandMap = Bukkit.getCommandMap();
        Map<String, Command> known = commandMap.getKnownCommands();
        boolean changed = false;
        for (CommandePerso command : registered) {
            Command current = known.get(command.getName());
            if (current == command) {
                continue;
            }
            if (current != null) {
                displaced.put(command.getName(), current);
                known.remove(command.getName());
                plugin.getLogger().info("/" + command.getName() + " avait été reprise par " + owner(current) + ", remise en place.");
            }
            commandMap.register(NAMESPACE, command);
            changed = true;
        }
        if (changed) {
            rafraichir();
        }
    }

    /** Renvoie aux joueurs en ligne la liste de commandes à jour. */
    void rafraichir() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.updateCommands();
        }
    }
}
