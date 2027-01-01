package org.Cry_Legende.sHCommands.commun;

import org.Cry_Legende.sHCommands.Messages;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;

/** « 6 jours 23 heures 59 minutes » : les trois premières unités qui comptent entre deux instants (section durees). */
public final class Ecart {

    private static final ChronoUnit[] UNITES = {
        ChronoUnit.YEARS, ChronoUnit.MONTHS, ChronoUnit.DAYS, ChronoUnit.HOURS, ChronoUnit.MINUTES, ChronoUnit.SECONDS};
    private static final String[] CLES = {"an", "mois", "jour", "heure", "minute", "seconde"};

    private Ecart() {
    }

    public static String texte(Messages messages, long un, long autre) {
        // Les 50 ms couvrent le temps d'exécution : « 5 minutes » ne devient pas « 4 minutes 59 secondes »
        ZonedDateTime de = Instant.ofEpochMilli(Math.min(un, autre)).atZone(ZoneId.systemDefault());
        ZonedDateTime vers = Instant.ofEpochMilli(Math.max(un, autre) + 50).atZone(ZoneId.systemDefault());
        StringBuilder texte = new StringBuilder();
        int dites = 0;
        for (int i = 0; i < UNITES.length && dites < 3; i++) {
            long combien = UNITES[i].between(de, vers);
            if (combien <= 0) {
                continue;
            }
            de = de.plus(combien, UNITES[i]);
            dites++;
            texte.append(texte.isEmpty() ? "" : " ").append(combien).append(' ')
                .append(messages.raw("durees." + CLES[i] + (combien > 1 ? "-pluriel" : "")));
        }
        return texte.isEmpty() ? messages.raw("durees.maintenant") : texte.toString();
    }
}
