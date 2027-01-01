package org.Cry_Legende.sHCommands.kits;

import org.Cry_Legende.sHCommands.SHCommands;
import org.Cry_Legende.sHCommands.commun.Joueurs;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * /shcommands kit : créer et modifier les kits en jeu (droit shcommands.admin.kits).
 * save <nom> [délai] remplace les objets du kit par ceux de son propre inventaire, sans les prendre.
 */
public final class KitAdmin {

    private static final Pattern DUREE = Pattern.compile("(?:(\\d{1,6})j)?(?:(\\d{1,6})h)?(?:(\\d{1,6})m)?(?:(\\d{1,9})s?)?");
    private static final List<String> SOUS = List.of("save", "delay", "command", "delete", "show", "reset", "give");

    private final SHCommands plugin;
    private final Kits kits;

    public KitAdmin(SHCommands plugin, Kits kits) {
        this.plugin = plugin;
        this.kits = kits;
    }

    /** Arguments après « kit ». */
    public void lancer(CommandSender sender, String[] args) {
        String sous = args.length > 0 ? Joueurs.mot(args[0], SOUS.toArray(String[]::new)) : "";
        String nom = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "";
        if (!SOUS.contains(sous) || !Kits.NOM.matcher(nom).matches()) {
            dire(sender, "kits.admin.usage");
            return;
        }
        Kit kit = kits.kit(nom);
        if (kit == null && !sous.equals("save") && !sous.equals("command")) {
            dire(sender, "kits.inconnu");
            return;
        }
        switch (sous) {
            case "save" -> sauver(sender, nom, kit, args);
            case "delay" -> delai(sender, nom, args);
            case "command" -> commande(sender, nom, args);
            case "delete" -> {
                ecrire(sender, yaml -> yaml.set("kits." + nom, null), "kits.admin.supprime", "%kit%", nom);
            }
            case "show" -> montrer(sender, kit);
            case "reset" -> {
                Player cible = args.length > 2 ? Joueurs.trouver(sender, args[2]) : null;
                if (cible == null) {
                    dire(sender, "joueurs.introuvable");
                    return;
                }
                plugin.surJoueur(cible, () -> {
                    kits.oublier(cible, kit);
                    dire(sender, "kits.admin.delai-remis", "%kit%", nom, "%joueur%", cible.getName());
                });
            }
            case "give" -> {
                Player cible = args.length > 2 ? Joueurs.trouver(sender, args[2]) : null;
                if (cible == null) {
                    dire(sender, "joueurs.introuvable");
                    return;
                }
                plugin.surJoueur(cible, () -> kits.donner(sender, cible, kit));
            }
            default -> dire(sender, "kits.admin.usage");
        }
    }

    private void sauver(CommandSender sender, String nom, Kit ancien, String[] args) {
        if (!(sender instanceof Player joueur)) {
            dire(sender, "joueurs.joueurs-seulement", "%commande%", "/shcommands kit save");
            return;
        }
        Long delai = args.length > 2 ? duree(args[2]) : ancien != null ? ancien.delai() : Long.valueOf(0);
        if (delai == null) {
            dire(sender, "kits.admin.duree-invalide");
            return;
        }
        plugin.surJoueur(joueur, () -> {
            ItemStack[] contenu = joueur.getInventory().getContents();
            List<String> lignes = new ArrayList<>(kits.ecrire(contenu));
            if (ancien != null) {
                ancien.lignes().stream().filter(l -> l.startsWith("/")).forEach(lignes::add);
            }
            if (lignes.isEmpty()) {
                dire(sender, "kits.admin.vide");
                return;
            }
            ecrire(sender, yaml -> {
                yaml.set("kits." + nom + ".delai", delai);
                yaml.set("kits." + nom + ".objets", lignes);
            }, "kits.admin.enregistre", "%kit%", nom, "%nombre%", String.valueOf(lignes.size()));
        });
    }

    private void delai(CommandSender sender, String nom, String[] args) {
        Long delai = args.length > 2 ? duree(args[2]) : null;
        if (delai == null) {
            dire(sender, "kits.admin.duree-invalide");
            return;
        }
        ecrire(sender, yaml -> yaml.set("kits." + nom + ".delai", delai), "kits.admin.delai-change", "%kit%", nom);
    }

    private void commande(CommandSender sender, String nom, String[] args) {
        String action = args.length > 2 ? Joueurs.mot(args[2], "add", "clear") : "";
        Kit kit = kits.kit(nom);
        List<String> lignes = new ArrayList<>(kit == null ? List.of() : kit.lignes());
        if (action.equals("add") && args.length > 3) {
            String commande = String.join(" ", Arrays.copyOfRange(args, 3, args.length));
            lignes.add(commande.startsWith("/") ? commande : "/" + commande);
        } else if (action.equals("clear") && kit != null) {
            lignes.removeIf(l -> l.startsWith("/"));
        } else {
            dire(sender, "kits.admin.usage");
            return;
        }
        ecrire(sender, yaml -> {
            if (kit == null) {
                yaml.set("kits." + nom + ".delai", 0);
            }
            yaml.set("kits." + nom + ".objets", lignes);
        }, "kits.admin.enregistre", "%kit%", nom, "%nombre%", String.valueOf(lignes.size()));
    }

    private void montrer(CommandSender sender, Kit kit) {
        Contenu.Lu contenu = Contenu.lire(kit.lignes(), plugin.objets());
        dire(sender, "kits.admin.contenu", "%kit%", kit.nom(), "%delai%", String.valueOf(kit.delai()));
        contenu.objets().forEach(objet -> dire(sender, "kits.admin.ligne", "%ligne%", Contenu.resume(objet)));
        contenu.commandes().forEach(commande -> dire(sender, "kits.admin.ligne", "%ligne%", "/" + commande));
        contenu.fautes().forEach(faute -> dire(sender, "kits.admin.faute", "%ligne%", faute));
    }

    /** Écrit kits.yml hors du fil du serveur, puis le dit. */
    private void ecrire(CommandSender sender, java.util.function.Consumer<YamlConfiguration> changement, String cle,
                        String... remplacements) {
        org.bukkit.Bukkit.getAsyncScheduler().runNow(plugin, tache -> {
            boolean ecrit = kits.modifier(yaml -> {
                changement.accept(yaml);
                return yaml;
            });
            dire(sender, ecrit ? cle : "kits.admin.echec", remplacements);
        });
    }

    /** « 7j », « 12h », « 1j12h », « 90 » (secondes), « 0 » sans délai, « once » une seule fois. */
    static Long duree(String texte) {
        String bas = texte.toLowerCase(Locale.ROOT);
        if (bas.equals("once") || bas.equals("unique") || bas.equals("-1")) {
            return -1L;
        }
        Matcher m = DUREE.matcher(bas);
        if (bas.isEmpty() || !m.matches()) {
            return null;
        }
        long[] unites = {86400, 3600, 60, 1};
        long total = 0;
        for (int i = 0; i < 4; i++) {
            if (m.group(i + 1) != null) {
                total += Long.parseLong(m.group(i + 1)) * unites[i];
            }
        }
        return total;
    }

    private void dire(CommandSender sender, String cle, String... remplacements) {
        plugin.messages().send(sender, cle, remplacements);
    }

    public List<String> proposer(String[] args) {
        if (args.length == 1) {
            return SOUS;
        }
        if (args.length == 2) {
            return List.copyOf(kits.tous().keySet());
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("command")) {
            return List.of("add", "clear");
        }
        return null;
    }
}
