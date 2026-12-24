package org.Cry_Legende.sHCommands;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextReplacementConfig;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Texte de /sm et /sbc : codes & (ou §), couleurs &#rrggbb, \n ou %nl% pour un retour à la ligne, et [/commande] ou
 * [adresse.fr] rendus cliquables, comme dans les messages des mini-jeux.
 */
final class Text {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.builder()
        .character('&')
        .hexColors()
        .build();
    /** [/vote], puis [discord.skyhand.fr] ou [https://skyhand.fr/vote] : l'adresse ouverte est en https quand elle n'a pas de protocole. */
    private static final Pattern CLIQUABLE = Pattern.compile("\\[(/[^\\[\\]]+|(?:https?://)?(?:[a-z0-9-]+\\.)+[a-z]{2,}(?:/[^\\[\\]\\s]*)?)]",
        Pattern.CASE_INSENSITIVE);
    /** Place d'un texte cliquable pendant que les placeholders sont remplacés : deux caractères privés autour de son numéro. */
    private static final Pattern PLACE = Pattern.compile("\uE000([0-9]{1,4})\uE001");
    private static final PlainTextComponentSerializer TEXTE_SEUL = PlainTextComponentSerializer.plainText();

    private Text() {
    }

    /** Vrai si le texte peut changer d'un joueur à l'autre (il contient un %placeholder%, autre que %nl%). */
    static boolean personnel(String text) {
        return text.replace("%nl%", "").indexOf('%') >= 0;
    }

    /**
     * Seuls les crochets du message tapé deviennent cliquables : la valeur d'un placeholder (un pseudo, un nom d'île) ne
     * peut pas y ajouter une commande ni une adresse.
     *
     * @param text         message tel que tapé
     * @param placeholders remplace les placeholders d'un texte
     * @param hover        texte affiché au survol d'une commande cliquable (%command% : la commande), vide pour aucun
     * @param linkHover    texte affiché au survol d'une adresse cliquable (%url% : l'adresse), vide pour aucun
     */
    static Component parse(String text, UnaryOperator<String> placeholders, String hover, String linkHover) {
        List<String> cliquables = new ArrayList<>();
        String modele = CLIQUABLE.matcher(text).replaceAll(m -> {
            cliquables.add(m.group(1));
            return Matcher.quoteReplacement("\uE000" + (cliquables.size() - 1) + "\uE001");
        });
        Component component = LEGACY.deserialize(placeholders.apply(modele).replace("\\n", "\n").replace("%nl%", "\n").replace('§', '&'));
        if (cliquables.isEmpty()) {
            return component;
        }
        return component.replaceText(TextReplacementConfig.builder()
            .match(PLACE)
            .replacement((match, builder) -> {
                int numero = Integer.parseInt(match.group(1));
                if (numero >= cliquables.size()) {
                    return Component.empty(); // place imitée par la valeur d'un placeholder
                }
                Component vu = simple("[" + placeholders.apply(cliquables.get(numero)) + "]");
                String cible = TEXTE_SEUL.serialize(vu);
                cible = cible.substring(1, cible.length() - 1).trim();
                boolean commande = cible.startsWith("/");
                builder.content("").append(vu)
                    .clickEvent(commande ? ClickEvent.runCommand(cible) : ClickEvent.openUrl(url(cible)));
                String survol = commande ? hover.replace("%command%", cible) : linkHover.replace("%url%", cible);
                if (!survol.isEmpty()) {
                    builder.hoverEvent(HoverEvent.showText(LEGACY.deserialize(survol)));
                }
                return builder;
            })
            .build());
    }

    /** Texte d'un titre, d'un sous-titre ou d'une barre d'action : codes & et &#rrggbb, rien de cliquable. */
    static Component simple(String text) {
        return LEGACY.deserialize(text.replace('§', '&'));
    }

    private static String url(String address) {
        return address.regionMatches(true, 0, "http", 0, 4) && address.contains("://") ? address : "https://" + address;
    }
}
