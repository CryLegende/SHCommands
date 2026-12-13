package org.Cry_Legende.sHCommands.annonces;

/** Les codes &amp; des annonces, rendus en balises MiniMessage. */
final class CodesCouleur {

    /** Codes &amp; (&amp;a, &amp;l...) remplacés par leurs balises MiniMessage : une config peut mélanger les deux écritures. */
    static String enBalises(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }

        if (text.indexOf('&') < 0) {
            return text;
        }
        // Un seul passage ; les lettres des codes ne sont pas sensibles à la casse
        StringBuilder out = new StringBuilder(text.length() + 16);
        int last = text.length() - 1;
        for (int i = 0; i <= last; i++) {
            char c = text.charAt(i);
            String tag = c == '&' && i < last ? tag(text.charAt(i + 1)) : null;
            if (tag != null) {
                out.append(tag);
                i++;
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }

    /** Balise MiniMessage d'un caractère de code, null s'il n'en est pas un. */
    private static String tag(char code) {
        return switch (Character.toLowerCase(code)) {
            case 'k' -> "<obf>";
            case 'l' -> "<b>";
            case 'm' -> "<st>";
            case 'n' -> "<u>";
            case 'o' -> "<i>";
            case 'r' -> "<reset>";
            case '0' -> "<black>";
            case '1' -> "<dark_blue>";
            case '2' -> "<dark_green>";
            case '3' -> "<dark_aqua>";
            case '4' -> "<dark_red>";
            case '5' -> "<dark_purple>";
            case '6' -> "<gold>";
            case '7' -> "<gray>";
            case '8' -> "<dark_gray>";
            case '9' -> "<blue>";
            case 'a' -> "<green>";
            case 'b' -> "<aqua>";
            case 'c' -> "<red>";
            case 'd' -> "<light_purple>";
            case 'e' -> "<yellow>";
            case 'f' -> "<white>";
            default -> null;
        };
    }
}
