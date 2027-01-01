package org.Cry_Legende.sHCommands.kits;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Reprise unique des délais de kits d'avant (fiches userdata, section timestamps.kits), pour que personne ne reprenne
 * son kit en avance. Classe à supprimer, avec son appel, une fois la reprise faite en prod.
 */
final class Reprise {

    private Reprise() {
    }

    static Map<UUID, Map<String, Long>> lire(File dossier, Logger journal) {
        Map<UUID, Map<String, Long>> lues = new HashMap<>();
        File[] fiches = dossier.listFiles((d, nom) -> nom.endsWith(".yml"));
        if (fiches == null) {
            return lues;
        }
        for (File fiche : fiches) {
            try {
                UUID id = UUID.fromString(fiche.getName().substring(0, fiche.getName().length() - 4));
                String texte = Files.readString(fiche.toPath(), StandardCharsets.UTF_8);
                // La plupart des fiches n'ont jamais pris de kit : elles ne sont pas analysées
                if (!texte.contains("kits:")) {
                    continue;
                }
                YamlConfiguration yaml = new YamlConfiguration();
                yaml.loadFromString(texte);
                ConfigurationSection kits = yaml.getConfigurationSection("timestamps.kits");
                if (kits == null) {
                    continue;
                }
                Map<String, Long> dates = new HashMap<>();
                for (String kit : kits.getKeys(false)) {
                    long date = kits.getLong(kit);
                    if (date > 0) {
                        dates.put(kit.toLowerCase(java.util.Locale.ROOT), date);
                    }
                }
                if (!dates.isEmpty()) {
                    lues.put(id, dates);
                }
            } catch (IOException | IllegalArgumentException | org.bukkit.configuration.InvalidConfigurationException e) {
                journal.warning("Délais de kits non repris de " + fiche.getName() + " : " + e.getMessage());
            }
        }
        return lues;
    }
}
