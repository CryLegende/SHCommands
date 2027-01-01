package org.Cry_Legende.sHCommands.equipe;

import org.Cry_Legende.sHCommands.SHCommands;
import org.Cry_Legende.sHCommands.commun.Commande;
import org.Cry_Legende.sHCommands.commun.Joueurs;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** /gamemode (/gm) et ses formes tapées : /gmc, /gms, /gma, /gmsp, /sp, /creative, /survival… */
public final class ModeDeJeu extends Commande {

    public ModeDeJeu(SHCommands plugin) {
        super(plugin);
    }

    /** Le mode d'un mot ou d'un alias ; null pour « passer au suivant » ; Optional absent si le mot ne dit rien. */
    static java.util.Optional<GameMode> mode(String mot) {
        String bas = mot.toLowerCase(Locale.ROOT);
        if (bas.equals("gmc") || bas.equals("egmc") || bas.contains("creat") || bas.equals("créatif") || bas.equals("creatif")
            || bas.equals("1") || bas.equals("c")) {
            return java.util.Optional.of(GameMode.CREATIVE);
        }
        if (bas.equals("gms") || bas.equals("egms") || bas.contains("survi") || bas.equals("0") || bas.equals("s")) {
            return java.util.Optional.of(GameMode.SURVIVAL);
        }
        if (bas.equals("gma") || bas.equals("egma") || bas.contains("advent") || bas.equals("aventure") || bas.equals("2")
            || bas.equals("a")) {
            return java.util.Optional.of(GameMode.ADVENTURE);
        }
        if (bas.equals("gmsp") || bas.equals("egmsp") || bas.contains("spec") || bas.equals("3") || bas.equals("sp")) {
            return java.util.Optional.of(GameMode.SPECTATOR);
        }
        return java.util.Optional.empty();
    }

    private static boolean bascule(String mot) {
        String bas = mot.toLowerCase(Locale.ROOT);
        return bas.equals("gmt") || bas.equals("egmt") || bas.equals("t") || bas.contains("toggle") || bas.contains("cycle");
    }

    /** Vrai si le mot désigne un mode (ou la bascule), faute de frappe comprise. */
    private static String corriger(String mot) {
        if (mode(mot).isPresent() || bascule(mot)) {
            return mot;
        }
        return Joueurs.mot(mot, "creative", "survival", "adventure", "spectator", "creatif", "survie", "aventure",
            "spectateur", "toggle");
    }

    @Override
    protected void lancer(CommandSender sender, String nom, String tape, String[] args) {
        if (!peut(sender, "shcommands.gamemode")) {
            return;
        }
        // Les sélecteurs (@a, @p…) sont ceux du jeu : la commande d'origine les comprend
        if (Arrays.stream(args).anyMatch(a -> a.startsWith("@"))) {
            Bukkit.dispatchCommand(sender, "minecraft:gamemode " + String.join(" ", args));
            return;
        }
        boolean autres = sender.hasPermission("shcommands.gamemode.others");
        String mot;
        String qui = null;
        if (args.length == 0) {
            mot = tape;
        } else if (mode(corriger(args[0])).isPresent() || bascule(corriger(args[0]))) {
            mot = corriger(args[0]);
            if (args.length > 1 && autres) {
                qui = args[1];
            }
        } else {
            mot = tape;
            qui = autres ? args[0] : null;
            if (qui == null) {
                dire(sender, "equipe.mode.invalide");
                return;
            }
        }
        if (mode(mot).isEmpty() && !bascule(mot)) {
            dire(sender, "equipe.mode.invalide");
            return;
        }
        List<Player> cibles;
        if (qui != null) {
            cibles = Joueurs.cibles(sender, qui);
        } else if (sender instanceof Player joueur) {
            cibles = List.of(joueur);
        } else {
            dire(sender, "equipe.mode.invalide");
            return;
        }
        if (cibles.isEmpty()) {
            dire(sender, "joueurs.introuvable");
            return;
        }
        String choisi = mot;
        for (Player cible : cibles) {
            plugin.surJoueur(cible, () -> changer(sender, cible, choisi));
        }
    }

    private void changer(CommandSender sender, Player cible, String mot) {
        GameMode voulu = mode(mot).orElseGet(() -> switch (cible.getGameMode()) {
            case SURVIVAL -> GameMode.CREATIVE;
            case CREATIVE -> GameMode.ADVENTURE;
            default -> GameMode.SURVIVAL;
        });
        String cle = voulu.name().toLowerCase(Locale.ROOT);
        if (!sender.hasPermission("shcommands.gamemode.all") && !sender.hasPermission("shcommands.gamemode." + cle)) {
            dire(sender, "equipe.mode.refuse", "%mode%", messages().raw("equipe.mode." + cle));
            return;
        }
        cible.setGameMode(voulu);
        dire(sender, "equipe.mode.change", "%mode%", messages().raw("equipe.mode." + cle), "%joueur%", cible.getName());
    }

    @Override
    protected List<String> proposer(CommandSender sender, String nom, String tape, String[] args) {
        boolean directe = mode(tape).isPresent() || bascule(tape);
        if (args.length == 1 && !directe) {
            return mots("creative", "survival", "adventure", "spectator", "toggle");
        }
        boolean joueurs = (args.length == 1 && directe) || (args.length == 2 && !directe);
        return joueurs && sender.hasPermission("shcommands.gamemode.others") ? Joueurs.noms(sender) : List.of();
    }
}
