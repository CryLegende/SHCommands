package org.Cry_Legende.sHCommands.kits;

import org.Cry_Legende.socle.Ecriture;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Quand chaque joueur a pris chaque kit. La date vit dans la fiche du joueur, enregistrée avec son inventaire : un arrêt
 * brutal annule ou garde les deux ensemble. donnees/kits-repris.yml ne porte que les dates reprises d'avant, qui ne
 * changent plus.
 */
final class Pris {

    private final JavaPlugin plugin;
    private final File fichier;
    private final Map<UUID, Map<String, Long>> reprises = new ConcurrentHashMap<>();
    private volatile boolean pret;

    Pris(JavaPlugin plugin) {
        this.plugin = plugin;
        this.fichier = new File(plugin.getDataFolder(), "donnees/kits-repris.yml");
    }

    /** Faux tant que les dates d'avant ne sont pas relues : aucun kit ne se prend pendant ce temps. */
    boolean pret() {
        return pret;
    }

    /** Lit les dates reprises, puis celles des fiches de l'ancien système s'il faut. Hors du fil du serveur. */
    void charger(File anciennesFiches, boolean ancienPresent) {
        Bukkit.getAsyncScheduler().runNow(plugin, tache -> {
            boolean dejaFait = fichier.exists();
            if (dejaFait && !lire()) {
                return;
            }
            if (anciennesFiches != null && anciennesFiches.isDirectory() && (ancienPresent || !dejaFait)) {
                Map<UUID, Map<String, Long>> lues = Reprise.lire(anciennesFiches, plugin.getLogger());
                lues.forEach((id, kits) -> kits.forEach((kit, date) ->
                    reprises.computeIfAbsent(id, k -> new ConcurrentHashMap<>()).merge(kit, date, Math::max)));
                ecrire();
                plugin.getLogger().info("Délais de kits repris pour " + reprises.size() + " joueurs.");
            }
            pret = true;
        });
    }

    private boolean lire() {
        try {
            YamlConfiguration yaml = new YamlConfiguration();
            yaml.load(fichier);
            for (String cle : yaml.getKeys(false)) {
                ConfigurationSection kits = yaml.getConfigurationSection(cle);
                if (kits == null) {
                    continue;
                }
                Map<String, Long> dates = new ConcurrentHashMap<>();
                for (String kit : kits.getKeys(false)) {
                    dates.put(kit, kits.getLong(kit));
                }
                reprises.put(UUID.fromString(cle), dates);
            }
            return true;
        } catch (Exception e) {
            // Rien n'est écrasé : les kits restent fermés tant que le fichier n'est pas réparé ou retiré
            plugin.getLogger().severe("donnees/kits-repris.yml illisible, les kits restent fermés : " + e.getMessage());
            return false;
        }
    }

    private void ecrire() {
        YamlConfiguration yaml = new YamlConfiguration();
        reprises.forEach((id, kits) -> new HashMap<>(kits).forEach((kit, date) -> yaml.set(id + "." + kit, date)));
        try {
            Ecriture.ecrire(fichier.toPath(), yaml.saveToString());
        } catch (IOException e) {
            plugin.getLogger().severe("donnees/kits-repris.yml n'a pas pu être écrit : " + e.getMessage());
        }
    }

    private NamespacedKey cle(String kit) {
        return new NamespacedKey(plugin, "kit-" + kit);
    }

    /** Date de la dernière prise qui compte, 0 si jamais. Sur le fil du joueur. */
    long date(Player joueur, String kit) {
        Long fiche = joueur.getPersistentDataContainer().get(cle(kit), PersistentDataType.LONG);
        Map<String, Long> anciennes = reprises.get(joueur.getUniqueId());
        return Kit.prise(fiche, anciennes == null ? 0 : anciennes.getOrDefault(kit, 0L));
    }

    void noter(Player joueur, String kit, long date) {
        joueur.getPersistentDataContainer().set(cle(kit), PersistentDataType.LONG, date);
    }

    void oublier(Player joueur, String kit) {
        noter(joueur, kit, -System.currentTimeMillis());
    }
}
