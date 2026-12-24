package org.Cry_Legende.sHCommands.file;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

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

    /**
     * Le texte du fichier pour cette file (les joueurs sans commande n'y figurent pas). Écrit à la main, au format que lit
     * {@link #lire} : la file entière se réécrit à chaque récompense d'un joueur absent, et passer 20 000 commandes par la
     * configuration de Bukkit prend plus de dix fois plus de temps.
     */
    static String ecrire(Map<UUID, List<Attente>> file) {
        StringBuilder yaml = new StringBuilder("commands:\n");
        file.forEach((uuid, commandes) -> {
            boolean premiere = true;
            for (Attente a : commandes) {
                if (premiere) {
                    yaml.append("  ").append(uuid).append(":\n");
                    premiere = false;
                }
                yaml.append("  - command: ");
                texte(yaml, a.command());
                yaml.append("\n    queued-at: ").append(a.queuedAt()).append('\n');
            }
        });
        return yaml.toString();
    }

    /** Un texte entre apostrophes ; entre guillemets, avec ses codes, s'il contient un caractère que YAML lirait autrement. */
    private static void texte(StringBuilder yaml, String texte) {
        if (texte.chars().allMatch(Donnees::ordinaire)) {
            yaml.append('\'').append(texte.replace("'", "''")).append('\'');
            return;
        }
        yaml.append('"');
        for (int i = 0; i < texte.length(); i++) {
            char c = texte.charAt(i);
            if (c == '"' || c == '\\') {
                yaml.append('\\').append(c);
            } else if (ordinaire(c)) {
                yaml.append(c);
            } else {
                yaml.append(String.format("\\u%04x", (int) c));
            }
        }
        yaml.append('"');
    }

    /** Ni retour à la ligne, ni caractère de contrôle, ni caractère que YAML refuse. */
    private static boolean ordinaire(int c) {
        return c >= ' ' && c <= '~' || c >= 0xA0 && c <= 0xFFFD && c != 0x2028 && c != 0x2029 && c != 0xFEFF;
    }
}
