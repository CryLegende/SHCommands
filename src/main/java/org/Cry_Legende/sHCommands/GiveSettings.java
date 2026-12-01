package org.Cry_Legende.sHCommands;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Contenu d'giveall.yml : réglages du menu /giveall et items proposés. */
record GiveSettings(String title, int timeLimit, String cancel, boolean logs, Material filler, List<GiveItem> items) {

    private static final int MAX_ITEMS = 54;
    /** Vitre des cases vides quand menu.filler manque ou est inconnu. */
    static final Material FILLER = Material.BLACK_STAINED_GLASS_PANE;

    /**
     * Lit giveall.yml (créé au premier démarrage, complété par les réglages nouveaux du jar, jamais par ses items
     * d'exemple). Un item invalide est signalé dans la console et ignoré.
     *
     * @throws IOException                 fichier illisible
     * @throws InvalidConfigurationException YAML mal formé
     */
    static GiveSettings load(JavaPlugin plugin) throws IOException, InvalidConfigurationException {
        YamlConfiguration yaml = FichierConfig.charger(plugin, "giveall.yml", "items");

        List<GiveItem> items = new ArrayList<>();
        ConfigurationSection section = yaml.getConfigurationSection("items");
        if (section != null) {
            for (String id : section.getKeys(false)) {
                ConfigurationSection entry = section.getConfigurationSection(id);
                if (entry == null) continue;
                try {
                    items.add(GiveItem.load(id, entry));
                } catch (IllegalArgumentException e) {
                    plugin.getLogger().warning("giveall.yml : l'item \"" + id + "\" est ignoré (" + e.getMessage() + ").");
                }
            }
        }
        if (items.size() > MAX_ITEMS) {
            plugin.getLogger().warning("giveall.yml : le menu tient " + MAX_ITEMS + " items, les suivants sont ignorés.");
            items = new ArrayList<>(items.subList(0, MAX_ITEMS));
        }
        return new GiveSettings(
            yaml.getString("menu.title", "&lStaff &8| Menu de give"),
            Math.max(1, yaml.getInt("menu.time-limit", 30)),
            yaml.getString("menu.cancel-word", "Annuler"),
            yaml.getBoolean("menu.logs", true),
            filler(yaml, plugin),
            List.copyOf(items));
    }

    private static Material filler(YamlConfiguration yaml, JavaPlugin plugin) {
        Material filler = NomsJeu.materiau(yaml.getString("menu.filler"), plugin.getLogger(), "giveall.yml menu.filler");
        return filler != null && filler.isItem() ? filler : FILLER;
    }
}
