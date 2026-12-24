package org.Cry_Legende.sHCommands;

import org.Cry_Legende.socle.Couleurs;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;

/** Textes de messages.yml, codes couleur en &. Une clé absente du fichier retombe sur celui du jar. */
public final class Messages {

    private volatile YamlConfiguration file;

    Messages(YamlConfiguration file) {
        this.file = file;
    }

    /** Remplace tous les textes d'un coup (rechargement). */
    void appliquer(YamlConfiguration file) {
        this.file = file;
    }

    public String get(String key) {
        return Couleurs.codes(raw(key));
    }

    /** Texte tel qu'écrit dans le fichier, codes & non convertis ; la clé si aucun texte n'existe. */
    public String raw(String key) {
        String raw = file.getString(key);
        return raw != null ? raw : key;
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
