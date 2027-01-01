package org.Cry_Legende.sHCommands.jeu;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.SignChangeEvent;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Codes & sur les panneaux : couleurs (shcommands.signs.color), styles (.format), texte brouillé (.magic) et couleurs
 * &#rrggbb (.rgb). Sans le droit, le code reste écrit tel quel.
 */
public final class Panneaux implements Listener {

    private static final Pattern CODE = Pattern.compile("&(#[0-9a-fA-F]{6}|[0-9a-fk-orA-FK-OR])");
    private static final LegacyComponentSerializer LECTEUR =
        LegacyComponentSerializer.builder().character('§').hexColors().build();

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onPanneau(SignChangeEvent event) {
        Player joueur = event.getPlayer();
        boolean couleurs = joueur.hasPermission("shcommands.signs.color");
        boolean styles = joueur.hasPermission("shcommands.signs.format");
        boolean brouille = joueur.hasPermission("shcommands.signs.magic");
        boolean rgb = joueur.hasPermission("shcommands.signs.rgb");
        if (!couleurs && !styles && !brouille && !rgb) {
            return;
        }
        for (int i = 0; i < 4; i++) {
            Component ligne = event.line(i);
            if (ligne == null) {
                continue;
            }
            String texte = PlainTextComponentSerializer.plainText().serialize(ligne);
            String colore = colorer(texte, couleurs, styles, brouille, rgb);
            if (!colore.equals(texte)) {
                event.line(i, LECTEUR.deserialize(colore));
            }
        }
    }

    static String colorer(String texte, boolean couleurs, boolean styles, boolean brouille, boolean rgb) {
        if (texte.indexOf('&') < 0) {
            return texte;
        }
        Matcher m = CODE.matcher(texte);
        StringBuilder sortie = new StringBuilder();
        while (m.find()) {
            String code = m.group(1);
            char c = Character.toLowerCase(code.charAt(0));
            boolean permis = c == '#' ? rgb : c == 'k' ? brouille : (c >= 'l' && c <= 'o') || c == 'r' ? styles : couleurs;
            m.appendReplacement(sortie, Matcher.quoteReplacement(permis ? "§" + code : m.group()));
        }
        m.appendTail(sortie);
        return sortie.toString();
    }
}
