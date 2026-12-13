package org.Cry_Legende.sHCommands.commandes;

import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.logging.Logger;

/**
 * Une commande de commands-list, lue une fois par chargement.
 *
 * @param permission null quand tout le monde peut l'utiliser
 */
record SpecCommande(String name,
                   String permission,
                   boolean target,
                   boolean register,
                   List<String> aliases,
                   boolean debug,
                   List<LigneTexte> lines) {

    /** Lit une commande, ou renvoie null (avec un avertissement) quand son nom est inutilisable. */
    static SpecCommande parse(String key, ConfigurationSection section, Logger logger) {
        String name = key.toLowerCase(Locale.ROOT);
        if (!validName(name)) {
            logger.warning("commandes.yml : commands-list." + key + " : nom de commande invalide, ignorée.");
            return null;
        }

        String permission = section.getString("settings.permission", "NONE").strip();
        if (permission.isEmpty() || permission.equalsIgnoreCase("NONE")) {
            permission = null;
        }

        List<String> aliases = new ArrayList<>();
        for (String alias : section.getStringList("settings.aliases")) {
            String clean = alias.strip().toLowerCase(Locale.ROOT);
            if (!validName(clean)) {
                logger.warning("commandes.yml : commands-list." + key + " : alias « " + alias + " » invalide, ignoré.");
            } else if (!clean.equals(name) && !aliases.contains(clean)) {
                aliases.add(clean);
            }
        }

        List<String> raw = section.isString("message") ? List.of(section.getString("message")) : section.getStringList("message");
        List<LigneTexte> lines = new ArrayList<>(raw.size());
        for (String line : raw) {
            lines.add(LigneTexte.parse(line, logger, "commandes.yml : commands-list." + key + ".message"));
        }
        if (lines.isEmpty()) {
            logger.warning("commandes.yml : commands-list." + key + " : aucune ligne dans message, la commande n'affichera rien.");
        }

        return new SpecCommande(name,
            permission,
            section.getBoolean("settings.target", false),
            section.getBoolean("settings.register", true),
            List.copyOf(aliases),
            section.getBoolean("settings.debug", false),
            List.copyOf(lines));
    }

    private static boolean validName(String name) {
        return !name.isEmpty() && name.chars().noneMatch(c -> Character.isWhitespace(c) || c == ':' || c == '/');
    }
}
