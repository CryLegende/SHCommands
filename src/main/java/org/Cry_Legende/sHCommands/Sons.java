package org.Cry_Legende.sHCommands;

import org.bukkit.Sound;
import org.bukkit.configuration.Configuration;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

/**
 * La palette des sons SkyHand jouée par commande : une catégorie de la charte (navigation, recompense...) = un son, un
 * volume et une hauteur, lus dans la section sons de config.yml. Une clé absente du fichier prend la valeur du config.yml
 * du jar.
 */
final class Sons {

    /** Son d'une catégorie ; sound null = catégorie volontairement sans son. */
    record Tone(Sound sound, float volume, float pitch) {
    }

    private final Map<String, Tone> categories;

    private Sons(Map<String, Tone> categories) {
        this.categories = categories;
    }

    static Sons load(FileConfiguration config, Logger logger) {
        Set<String> names = new LinkedHashSet<>();
        Configuration defaults = config.getDefaults();
        ConfigurationSection fromJar = defaults == null ? null : defaults.getConfigurationSection("sons");
        if (fromJar != null) {
            names.addAll(fromJar.getKeys(false));
        }
        ConfigurationSection fromFile = config.getConfigurationSection("sons");
        if (fromFile != null) {
            names.addAll(fromFile.getKeys(false));
        }
        Map<String, Tone> loaded = new LinkedHashMap<>();
        for (String name : names) {
            String base = "sons." + name;
            // Les lectures sans valeur par défaut retombent sur le config.yml du jar pour une clé absente du fichier
            String raw = config.getString(base + ".son");
            float volume = config.get(base + ".volume") instanceof Number n ? n.floatValue() : 1.0f;
            float pitch = config.get(base + ".pitch") instanceof Number n ? n.floatValue() : 1.0f;
            volume = Math.clamp(volume, 0f, 4f);
            pitch = Math.clamp(pitch, 0.5f, 2f);
            if (raw == null || raw.isBlank() || raw.trim().equalsIgnoreCase("none")) {
                loaded.put(name.toLowerCase(Locale.ROOT), new Tone(null, volume, pitch));
                continue;
            }
            Sound sound = SHCommands.sound(raw);
            if (sound == null) {
                logger.warning(base + ".son : son inconnu « " + raw + " », la catégorie " + name + " est ignorée.");
                continue;
            }
            loaded.put(name.toLowerCase(Locale.ROOT), new Tone(sound, volume, pitch));
        }
        return new Sons(Collections.unmodifiableMap(loaded));
    }

    /** La catégorie de ce nom (sans tenir compte de la casse), ou null si ce n'est pas une catégorie. */
    Tone get(String name) {
        return categories.get(name.toLowerCase(Locale.ROOT));
    }

    List<String> names() {
        return List.copyOf(categories.keySet());
    }
}
