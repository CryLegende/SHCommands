package org.Cry_Legende.sHCommands;

import org.Cry_Legende.socle.FichierConfig;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.logging.Level;

/** Textes de messages.yml, codes couleur en &. Une clé absente du fichier retombe sur celui du jar. */
public final class Messages {

    private final SHCommands plugin;
    private FileConfiguration file;
    private FileConfiguration defaults;

    Messages(SHCommands plugin) {
        this.plugin = plugin;
        reload();
    }

    /** Relit messages.yml, complété par les textes nouveaux du jar. Illisible : les textes du jar. */
    void reload() {
        try {
            file = FichierConfig.charger(plugin, "messages.yml");
        } catch (IOException | InvalidConfigurationException e) {
            plugin.getLogger().log(Level.SEVERE, "messages.yml illisible, textes du jar utilisés : " + e.getMessage());
            file = new YamlConfiguration();
        }
        defaults = YamlConfiguration.loadConfiguration(
            new InputStreamReader(plugin.getResource("messages.yml"), StandardCharsets.UTF_8));
    }

    public String get(String key) {
        return ChatColor.translateAlternateColorCodes('&', raw(key));
    }

    /** Texte tel qu'écrit dans le fichier, codes & non convertis. */
    public String raw(String key) {
        String raw = file.getString(key);
        if (raw == null) {
            raw = defaults.getString(key, key);
        }
        return raw;
    }

    /**
     * Texte dont les %marqueurs% sont remplacés, par paires (marqueur, valeur). Les codes couleur du message sont
     * convertis avant : une valeur saisie par le staff reste affichée telle quelle.
     */
    public String get(String key, String... replacements) {
        String text = get(key);
        for (int i = 0; i + 1 < replacements.length; i += 2) {
            text = text.replace(replacements[i], replacements[i + 1]);
        }
        return text;
    }

    /** Envoie le message à l'expéditeur ; un message laissé vide dans messages.yml n'est pas envoyé. */
    public void send(CommandSender target, String key, String... replacements) {
        String text = get(key, replacements);
        if (!text.isEmpty()) {
            target.sendMessage(text);
        }
    }
}
