package org.Cry_Legende.sHCommands.joueurs;

import org.Cry_Legende.sHCommands.SHCommands;
import org.Cry_Legende.sHCommands.commun.Commande;
import org.Cry_Legende.sHCommands.commun.Heures;
import org.Cry_Legende.sHCommands.commun.Joueurs;
import org.bukkit.WeatherType;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalLong;

/** /ptime et /pweather : l'heure et la météo qu'un joueur voit, pour lui seul. */
public final class Personnel extends Commande {

    public Personnel(SHCommands plugin) {
        super(plugin);
    }

    @Override
    protected void lancer(CommandSender sender, String nom, String tape, String[] args) {
        if (!peut(sender, "shcommands." + nom)) {
            return;
        }
        boolean heure = nom.equals("ptime");
        String premier = args.length == 0 ? "get" : Joueurs.mot(args[0], "get", "list", "show", "display", "reset", "normal",
            "default");
        boolean lire = premier.equals("get") || premier.equals("list") || premier.equals("show") || premier.equals("display");
        String autre = args.length > 1 ? args[1] : null;
        if (!lire && autre != null && !autre.equalsIgnoreCase(sender.getName())
            && !sender.hasPermission("shcommands." + nom + ".others")) {
            dire(sender, "joueurs." + nom + ".autres-refuse");
            return;
        }
        List<Player> cibles;
        if (autre != null) {
            cibles = Joueurs.cibles(sender, autre);
        } else if (sender instanceof Player joueur) {
            cibles = List.of(joueur);
        } else {
            dire(sender, "joueurs." + nom + ".usage", "%commande%", tape);
            return;
        }
        if (cibles.isEmpty()) {
            dire(sender, "joueurs.introuvable");
            return;
        }
        if (lire) {
            for (Player cible : cibles) {
                plugin.surJoueur(cible, () -> {
                    if (heure) {
                        direHeure(sender, cible);
                    } else {
                        direMeteo(sender, cible);
                    }
                });
            }
            return;
        }
        if (heure) {
            regler(sender, tape, args[0], cibles);
        } else {
            reglerMeteo(sender, tape, args[0], cibles);
        }
    }

    private void direHeure(CommandSender sender, Player cible) {
        if (cible.getPlayerTimeOffset() == 0) {
            dire(sender, "joueurs.ptime.normale", "%joueur%", cible.getName());
            return;
        }
        String[] h = Heures.ecritures(cible.getPlayerTime());
        dire(sender, cible.isPlayerTimeRelative() ? "joueurs.ptime.actuelle" : "joueurs.ptime.figee",
            "%joueur%", cible.getName(), "%heure%", ecrite(h));
    }

    private String ecrite(String[] h) {
        return messages().get("heure", "%h24%", h[0], "%h12%", h[1], "%ticks%", h[2]);
    }

    private void regler(CommandSender sender, String tape, String demande, List<Player> cibles) {
        boolean figee = demande.startsWith("@");
        String texte = figee ? demande.substring(1) : demande;
        String mot = Joueurs.mot(texte, "reset", "normal", "default");
        boolean normale = mot.equals("reset") || mot.equals("normal") || mot.equals("default");
        OptionalLong ticks = normale ? OptionalLong.empty() : Heures.lire(texte);
        if (!normale && ticks.isEmpty()) {
            dire(sender, "joueurs.ptime.usage", "%commande%", tape);
            return;
        }
        List<String> noms = new ArrayList<>();
        for (Player cible : cibles) {
            noms.add(cible.getName());
            plugin.surJoueur(cible, () -> {
                if (normale) {
                    cible.resetPlayerTime();
                    return;
                }
                long temps = cible.getPlayerTime();
                temps -= temps % 24000;
                temps += 24000 + ticks.getAsLong();
                if (!figee) {
                    temps -= cible.getWorld().getTime();
                }
                cible.setPlayerTime(temps, !figee);
            });
        }
        String qui = String.join(", ", noms);
        if (normale) {
            dire(sender, "joueurs.ptime.remise", "%joueurs%", qui);
        } else {
            dire(sender, figee ? "joueurs.ptime.fixee" : "joueurs.ptime.reglee",
                "%heure%", ecrite(Heures.ecritures(ticks.getAsLong())), "%joueurs%", qui);
        }
    }

    private void direMeteo(CommandSender sender, Player cible) {
        WeatherType meteo = cible.getPlayerWeather();
        if (meteo == null) {
            dire(sender, "joueurs.pweather.normale", "%joueur%", cible.getName());
        } else {
            dire(sender, "joueurs.pweather.actuelle", "%joueur%", cible.getName(), "%meteo%",
                meteo == WeatherType.CLEAR ? "clear" : "downfall");
        }
    }

    private void reglerMeteo(CommandSender sender, String tape, String demande, List<Player> cibles) {
        String mot = Joueurs.mot(demande, "sun", "clear", "storm", "thunder", "reset");
        WeatherType meteo = switch (mot) {
            case "sun", "clear" -> WeatherType.CLEAR;
            case "storm", "thunder" -> WeatherType.DOWNFALL;
            default -> null;
        };
        if (meteo == null && !mot.equals("reset")) {
            dire(sender, "joueurs.pweather.invalide", "%commande%", tape);
            return;
        }
        List<String> noms = new ArrayList<>();
        for (Player cible : cibles) {
            noms.add(cible.getName());
            plugin.surJoueur(cible, () -> {
                if (meteo == null) {
                    cible.resetPlayerWeather();
                } else {
                    cible.setPlayerWeather(meteo);
                }
            });
        }
        String qui = String.join(", ", noms);
        if (meteo == null) {
            dire(sender, "joueurs.pweather.remise", "%joueurs%", qui);
        } else {
            dire(sender, "joueurs.pweather.reglee", "%meteo%", mot, "%joueurs%", qui);
        }
    }

    @Override
    protected List<String> proposer(CommandSender sender, String nom, String tape, String[] args) {
        if (args.length == 1) {
            List<String> mots = new ArrayList<>(List.of("get", "reset"));
            mots.addAll(nom.equals("ptime") ? Heures.PROPOSITIONS : List.of("sun", "storm"));
            return mots;
        }
        return args.length == 2 && sender.hasPermission("shcommands." + nom + ".others") ? Joueurs.noms(sender) : List.of();
    }
}
