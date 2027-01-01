package org.Cry_Legende.sHCommands.commun;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Les heures du jeu telles qu'on les tape : « day », « 18:30 », « 4pm », « 6000 » ; 0 tick est 6 h du matin. */
public final class Heures {

    private static final Map<String, Integer> NOMS = Map.ofEntries(
        Map.entry("sunrise", 23000), Map.entry("dawn", 23000), Map.entry("daystart", 0), Map.entry("day", 0),
        Map.entry("morning", 1000), Map.entry("midday", 6000), Map.entry("noon", 6000), Map.entry("afternoon", 9000),
        Map.entry("sunset", 12000), Map.entry("dusk", 12000), Map.entry("sundown", 12000), Map.entry("nightfall", 12000),
        Map.entry("nightstart", 14000), Map.entry("night", 14000), Map.entry("midnight", 18000));

    public static final List<String> PROPOSITIONS =
        List.of("sunrise", "day", "morning", "noon", "afternoon", "sunset", "night", "midnight");

    private static final Pattern TICKS = Pattern.compile("([0-9]{1,12})ti?c?k?s?");
    private static final Pattern VINGT_QUATRE = Pattern.compile("([0-9]{2}):?([0-9]{2})");
    private static final Pattern DOUZE = Pattern.compile("([0-9]{1,2}?):?([0-9]{2})?(am|pm)");

    private Heures() {
    }

    public static OptionalLong lire(String tape) {
        if (tape.length() > 20) {
            return OptionalLong.empty();
        }
        String texte = tape.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9:]", "");
        Integer nom = NOMS.get(texte);
        if (nom == null && texte.length() >= 3) {
            nom = NOMS.get(Joueurs.mot(texte, NOMS.keySet().toArray(String[]::new)));
        }
        if (nom != null) {
            return OptionalLong.of(nom);
        }
        Matcher m = TICKS.matcher(texte);
        if (m.matches()) {
            return OptionalLong.of(Long.parseLong(m.group(1)) % 24000);
        }
        // Quatre chiffres : une heure et ses minutes, « 1830 » comme « 18:30 »
        m = VINGT_QUATRE.matcher(texte);
        if (m.matches()) {
            return OptionalLong.of(ticks(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2))));
        }
        m = DOUZE.matcher(texte);
        if (m.matches()) {
            int heures = Integer.parseInt(m.group(1));
            if (m.group(3).equals("pm") && heures != 12) {
                heures += 12;
            } else if (m.group(3).equals("am") && heures == 12) {
                heures = 0;
            }
            return OptionalLong.of(ticks(heures, m.group(2) == null ? 0 : Integer.parseInt(m.group(2))));
        }
        return OptionalLong.empty();
    }

    private static long ticks(int heures, int minutes) {
        return (18000 + heures * 1000L + (long) (minutes / 60.0 * 1000)) % 24000;
    }

    /** « 06:00 », « 6:00 AM » et « 0 ticks », les trois écritures d'une même heure. */
    public static String[] ecritures(long ticks) {
        long dansLeJour = Math.floorMod(ticks + 6000, 24000L);
        int heures = (int) (dansLeJour / 1000);
        int minutes = (int) (((dansLeJour % 1000) * 36 / 10 + 1) / 60);
        int douze = heures % 12 == 0 ? 12 : heures % 12;
        return new String[] {
            String.format(Locale.ROOT, "%02d:%02d", heures, minutes),
            String.format(Locale.ROOT, "%d:%02d %s", douze, minutes, heures < 12 ? "AM" : "PM"),
            Math.floorMod(ticks, 24000L) + " ticks"};
    }
}
