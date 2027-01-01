package org.Cry_Legende.sHCommands.commandes;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.Style;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;
import java.util.logging.Logger;

/**
 * Une ligne du texte d'une commande : soit un texte simple (codes &amp;), soit un composant JSON
 * (texte cliquable, info-bulle). Dans les deux cas les placeholders sont remplacés avant la
 * conversion des codes couleur, car les valeurs renvoyées peuvent elles-mêmes contenir des couleurs.
 */
final class LigneTexte {

    /** Codes & et &#RRGGBB, ainsi que le §x§R§R§G§G§B§B que renvoient certains placeholders. */
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.builder()
        .character('&')
        .hexCharacter('#')
        .hexColors()
        .useUnusualXRepeatedCharacterHexFormat()
        .build();

    /**
     * Remplace le % pendant la lecture du JSON : Adventure refuse une URL comme
     * https://skyhand.fr/joueur/%player_name% (« %pl » n'est pas un code d'URL valide) avant même qu'elle soit remplie.
     */
    private static final char PERCENT_STAND_IN = (char) 0xFF05;

    private final String text;
    private final Component json;

    private LigneTexte(String text, Component json) {
        this.text = text;
        this.json = json;
    }

    /** Lit une ligne de commandes.yml. Un JSON invalide est signalé puis la ligne est envoyée telle quelle. */
    static LigneTexte parse(String raw, Logger logger, String where) {
        String trimmed = raw.strip();
        if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
            try {
                return new LigneTexte(null, GsonComponentSerializer.gson().deserialize(trimmed.replace('%', PERCENT_STAND_IN)));
            } catch (RuntimeException e) {
                if (trimmed.startsWith("{") || trimmed.startsWith("[{")) {
                    logger.warning(where + " : JSON invalide (" + e.getMessage() + "), la ligne est envoyée comme du texte.");
                }
            }
        }
        return new LigneTexte(raw, null);
    }

    /**
     * @param shown remplace les placeholders de ce qui se lit (texte, info-bulle)
     * @param typed remplace ceux d'un clic (commande, adresse)
     */
    Component render(UnaryOperator<String> shown, UnaryOperator<String> typed) {
        if (json == null) {
            return LEGACY.deserialize(ampersands(shown.apply(text)));
        }
        return restore(json, text -> shown.apply(text.replace(PERCENT_STAND_IN, '%')), text -> typed.apply(text.replace(PERCENT_STAND_IN, '%')));
    }

    private static Component restore(Component component, UnaryOperator<String> expand, UnaryOperator<String> typed) {
        Style style = restyle(component.style(), expand, typed);
        List<Component> children = new ArrayList<>(component.children().size() + 1);
        if (component instanceof TextComponent textComponent) {
            children.add(LEGACY.deserialize(ampersands(expand.apply(textComponent.content()))));
            for (Component child : component.children()) {
                children.add(restore(child, expand, typed));
            }
            return Component.text("", style).children(children);
        }
        for (Component child : component.children()) {
            children.add(restore(child, expand, typed));
        }
        return component.style(style).children(children);
    }

    private static Style restyle(Style style, UnaryOperator<String> expand, UnaryOperator<String> typed) {
        Style.Builder builder = style.toBuilder();
        ClickEvent click = style.clickEvent();
        if (click != null && click.payload() instanceof ClickEvent.Payload.Text payload) {
            builder.clickEvent(ClickEvent.clickEvent(click.action(), ClickEvent.Payload.string(typed.apply(payload.value()))));
        }
        HoverEvent<?> hover = style.hoverEvent();
        if (hover != null && hover.action() == HoverEvent.Action.SHOW_TEXT && hover.value() instanceof Component value) {
            builder.hoverEvent(HoverEvent.showText(restore(value, expand, typed)));
        }
        return builder.build();
    }

    /** Les § renvoyés par les placeholders deviennent des & pour passer par le même convertisseur. */
    private static String ampersands(String text) {
        return text.indexOf('§') < 0 ? text : text.replace('§', '&');
    }
}
