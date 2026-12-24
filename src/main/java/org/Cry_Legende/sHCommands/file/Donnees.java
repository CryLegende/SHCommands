package org.Cry_Legende.sHCommands.file;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Logger;

/**
 * Le fichier des commandes en attente : {@code commands: <uuid>: - command / queued-at}. Lecture et écriture du texte
 * YAML, sans toucher au disque (c'est {@link FileAttente} qui lit et écrit le fichier).
 */
final class Donnees {

    /** Ce qui a été lu : la file et le nombre de commandes qui n'avaient pas de date. */
    record Lecture(Map<UUID, List<Attente>> file, int sansDate) {
    }

    private Donnees() {
    }

    /**
     * Lit le texte du fichier. Un UUID illisible est signalé et sauté ; une commande sans date (ajoutée à la main) est datée
     * de {@code maintenant} : le délai de purge démarre au chargement.
     *
     * @throws InvalidConfigurationException si le texte n'est pas du YAML valide
     */
    static Lecture lire(String texte, long maintenant, Logger log) throws InvalidConfigurationException {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString(texte);
        Map<UUID, List<Attente>> file = new ConcurrentHashMap<>();
        int sansDate = 0;
        ConfigurationSection section = yaml.getConfigurationSection("commands");
        if (section != null) {
            for (String cle : section.getKeys(false)) {
                UUID uuid;
                try {
                    uuid = UUID.fromString(cle);
                } catch (IllegalArgumentException e) {
                    log.warning("file-attente : UUID invalide dans le fichier des commandes en attente : " + cle);
                    continue;
                }
                List<Attente> commandes = new CopyOnWriteArrayList<>();
                List<?> brut = section.getList(cle);
                if (brut != null) {
                    for (Object element : brut) {
                        if (element instanceof Map<?, ?> map) {
                            Object commande = map.get("command");
                            if (commande == null) {
                                continue;
                            }
                            if (map.get("queued-at") instanceof Number n) {
                                commandes.add(new Attente(commande.toString(), n.longValue()));
                            } else {
                                commandes.add(new Attente(commande.toString(), maintenant));
                                sansDate++;
                            }
                        } else if (element != null) {
                            commandes.add(new Attente(element.toString(), maintenant));
                            sansDate++;
                        }
                    }
                }
                if (!commandes.isEmpty()) {
                    file.put(uuid, commandes);
                }
            }
        }
        return new Lecture(file, sansDate);
    }

    /** Le texte du fichier pour cette file (les joueurs sans commande n'y figurent pas). */
    static String ecrire(Map<UUID, List<Attente>> file) {
        FileConfiguration yaml = new YamlConfiguration();
        ConfigurationSection section = yaml.createSection("commands");
        for (Map.Entry<UUID, List<Attente>> entree : file.entrySet()) {
            List<Attente> commandes = List.copyOf(entree.getValue());
            if (commandes.isEmpty()) {
                continue;
            }
            List<Map<String, Object>> liste = new ArrayList<>(commandes.size());
            for (Attente a : commandes) {
                Map<String, Object> champs = new LinkedHashMap<>();
                champs.put("command", a.command());
                champs.put("queued-at", a.queuedAt());
                liste.add(champs);
            }
            section.set(entree.getKey().toString(), liste);
        }
        return yaml.saveToString();
    }
}
