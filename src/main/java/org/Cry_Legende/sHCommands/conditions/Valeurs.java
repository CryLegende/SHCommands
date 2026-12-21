package org.Cry_Legende.sHCommands.conditions;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Les -valeurs- d'une condition de /ccmd, remplacées par un nombre avant que la condition soit lue :
 * {@code -ping-}, {@code -tps-}, {@code -time_online-}, {@code -player_count-}, {@code -uptime-} et, avec un
 * paramètre, {@code -perm:<permission>-}, {@code -perm_count:<permission>-}, {@code -chance:<pourcentage>%-},
 * {@code -cooldown:<clé>-}.
 */
final class Valeurs {

    /** Plus longue attente que -cooldown- sait rendre, en secondes (12 heures). */
    static final long COOLDOWN_MAX = 43_200L;

    private static final Pattern PERM = parametre("perm");
    private static final Pattern PERM_COUNT = parametre("perm_count");
    private static final Pattern CHANCE = parametre("chance");
    private static final Pattern COOLDOWN = parametre("cooldown");

    /** Dernier passage de chaque clé de /ccmd cooldown, en millisecondes. Perdu au redémarrage. */
    private final Map<String, Long> cooldowns = new ConcurrentHashMap<>();
    private final Map<UUID, Long> connexions = new ConcurrentHashMap<>();
    private final long demarrage = System.currentTimeMillis();

    private static Pattern parametre(String nom) {
        return Pattern.compile("-" + nom + ":([A-Za-z0-9%._+]*)-");
    }

    /** Une connexion de plus : le joueur est là depuis maintenant. */
    void connecte(Player joueur) {
        connexions.put(joueur.getUniqueId(), System.currentTimeMillis());
    }

    void deconnecte(Player joueur) {
        connexions.remove(joueur.getUniqueId());
    }

    /** {@code /ccmd cooldown <clé>} : la clé repart de zéro. */
    void marquer(String cle) {
        long maintenant = System.currentTimeMillis();
        cooldowns.values().removeIf(t -> maintenant - t > COOLDOWN_MAX * 1000L);
        cooldowns.put(cle, maintenant);
    }

    /** Condition dont chaque valeur est remplacée par son nombre, pour ce joueur. */
    String remplacer(String condition, Player joueur) {
        String texte = condition;
        if (texte.contains("-ping-")) {
            texte = texte.replace("-ping-", Double.toString(Math.max(0, joueur.getPing())));
        }
        if (texte.contains("-tps-")) {
            texte = texte.replace("-tps-", Double.toString(tps()));
        }
        if (texte.contains("-time_online-")) {
            Long depuis = connexions.get(joueur.getUniqueId());
            texte = texte.replace("-time_online-", Double.toString(depuis == null ? 0 : System.currentTimeMillis() - depuis));
        }
        if (texte.contains("-player_count-")) {
            texte = texte.replace("-player_count-", Double.toString(Bukkit.getOnlinePlayers().size()));
        }
        if (texte.contains("-uptime-")) {
            texte = texte.replace("-uptime-", Double.toString((System.currentTimeMillis() - demarrage) / 50));
        }
        texte = remplacer(texte, PERM, p -> joueur.hasPermission(p) ? "1.0" : "0.0");
        texte = remplacer(texte, PERM_COUNT, p -> Long.toString(Bukkit.getOnlinePlayers().stream()
            .filter(autre -> autre.hasPermission(p)).count()));
        texte = remplacer(texte, CHANCE, Valeurs::chance);
        texte = remplacer(texte, COOLDOWN, this::cooldown);
        return texte;
    }

    /** Remplace chaque valeur à paramètre ; deux valeurs écrites pareil reçoivent le même nombre. */
    private static String remplacer(String texte, Pattern motif, java.util.function.Function<String, String> valeur) {
        Matcher m = motif.matcher(texte);
        if (!m.find()) {
            return texte;
        }
        Map<String, String> calculees = new HashMap<>();
        m.reset();
        StringBuilder sortie = new StringBuilder();
        while (m.find()) {
            m.appendReplacement(sortie, Matcher.quoteReplacement(calculees.computeIfAbsent(m.group(), k -> valeur.apply(m.group(1)))));
        }
        m.appendTail(sortie);
        return sortie.toString();
    }

    /** Moyenne des TPS sur la dernière minute, 20 au plus. */
    private static double tps() {
        try {
            return Math.min(20.0, Bukkit.getTPS()[0]);
        } catch (RuntimeException e) {
            return 20.0;
        }
    }

    private static String chance(String parametre) {
        if (!parametre.endsWith("%")) {
            throw new IllegalArgumentException("pourcentage attendu, par exemple -chance:25%- (reçu " + parametre + ")");
        }
        double pourcent;
        try {
            pourcent = Double.parseDouble(parametre.substring(0, parametre.length() - 1));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("nombre illisible : " + parametre, e);
        }
        if (pourcent > 100 || pourcent < 0) {
            throw new IllegalArgumentException("le pourcentage doit être entre 0 et 100");
        }
        return ThreadLocalRandom.current().nextDouble() * 100 < pourcent ? "1.0" : "0.0";
    }

    /** Secondes depuis le dernier {@code /ccmd cooldown <clé>}, {@value #COOLDOWN_MAX} si jamais lancé ou plus vieux. */
    private String cooldown(String cle) {
        Long dernier = cooldowns.get(cle);
        if (dernier == null) {
            return Long.toString(COOLDOWN_MAX);
        }
        long secondes = (System.currentTimeMillis() - dernier) / 1000L;
        return Long.toString(Math.max(0, Math.min(secondes, COOLDOWN_MAX)));
    }
}
