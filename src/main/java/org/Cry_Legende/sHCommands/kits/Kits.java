package org.Cry_Legende.sHCommands.kits;

import org.Cry_Legende.sHCommands.SHCommands;
import org.Cry_Legende.sHCommands.commun.Ecart;
import org.Cry_Legende.socle.Dons;
import org.Cry_Legende.socle.Ecriture;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.UnaryOperator;
import java.util.regex.Pattern;

/** Les kits de kits.yml : les lire, les donner, les modifier. */
public final class Kits {

    static final Pattern NOM = Pattern.compile("[a-z0-9_-]{1,32}");

    private final SHCommands plugin;
    private final Pris pris;
    private volatile Map<String, Kit> kits = Map.of();
    private volatile YamlConfiguration fichier = new YamlConfiguration();

    public Kits(SHCommands plugin) {
        this.plugin = plugin;
        this.pris = new Pris(plugin);
    }

    /** Reprend les délais des fiches de l'ancien système, puis ouvre les kits. */
    public void charger() {
        File ancien = new File(plugin.getDataFolder().getParentFile(), "Essentials/userdata");
        pris.charger(ancien, Bukkit.getPluginManager().getPlugin("Essentials") != null);
    }

    /** Relit kits.yml. Un kit fautif est gardé mais refusé, et la console dit la ligne. */
    public void recharger(YamlConfiguration yaml) {
        Map<String, Kit> lus = new LinkedHashMap<>();
        ConfigurationSection section = yaml.getConfigurationSection("kits");
        if (section != null) {
            for (String cle : section.getKeys(false)) {
                String nom = cle.toLowerCase(Locale.ROOT);
                ConfigurationSection kit = section.getConfigurationSection(cle);
                if (kit == null || !NOM.matcher(nom).matches()) {
                    plugin.getLogger().warning("kits.yml : kit « " + cle + " » ignoré (nom en lettres, chiffres, - et _).");
                    continue;
                }
                Kit lu = new Kit(nom, kit.getLong("delai", 0), List.copyOf(kit.getStringList("objets")));
                for (String faute : Contenu.lire(lu.lignes(), plugin.objets()).fautes()) {
                    plugin.getLogger().warning("kits.yml : kit « " + nom + " », ligne incomprise : " + faute);
                }
                lus.put(nom, lu);
            }
        }
        fichier = yaml;
        kits = Collections.unmodifiableMap(lus);
    }

    public Map<String, Kit> tous() {
        return kits;
    }

    public Kit kit(String nom) {
        return kits.get(nom.toLowerCase(Locale.ROOT));
    }

    public static String droit(Kit kit) {
        return "shcommands.kits." + kit.nom();
    }

    public boolean pret() {
        return pris.pret();
    }

    /** Où en est ce joueur pour ce kit. Sur le fil du joueur. */
    public Kit.Etat etat(Player joueur, Kit kit) {
        if (joueur.hasPermission("shcommands.kit.exemptdelay")) {
            return Kit.Etat.DISPONIBLE;
        }
        return kit.etat(pris.date(joueur, kit.nom()), System.currentTimeMillis());
    }

    /** Temps qu'il reste à attendre, ou un texte vide. Sur le fil du joueur. */
    public String attente(Player joueur, Kit kit) {
        return switch (etat(joueur, kit)) {
            case DISPONIBLE -> "";
            case DEJA_PRIS -> plugin.messages().raw("kits.une-seule-fois");
            case ATTENTE -> Ecart.texte(plugin.messages(), System.currentTimeMillis(),
                pris.date(joueur, kit.nom()) + kit.delai() * 1000);
        };
    }

    public void oublier(Player joueur, Kit kit) {
        pris.oublier(joueur, kit.nom());
    }

    /** Un joueur prend son kit : droit, délai, puis les objets. Sur son fil. */
    public void prendre(Player joueur, Kit kit) {
        if (!joueur.hasPermission(droit(kit))) {
            plugin.messages().send(joueur, "kits.autre-grade");
            return;
        }
        if (!pris.pret()) {
            plugin.messages().send(joueur, "kits.chargement");
            return;
        }
        switch (etat(joueur, kit)) {
            case DEJA_PRIS -> plugin.messages().send(joueur, "kits.deja-pris");
            case ATTENTE -> plugin.messages().send(joueur, "kits.attendre", "%temps%", attente(joueur, kit));
            case DISPONIBLE -> {
                // La date est posée avant les objets : un second clic, ou une commande du kit, la trouve déjà
                Contenu.Lu contenu = contenu(joueur, kit);
                if (contenu == null) {
                    return;
                }
                pris.noter(joueur, kit.nom(), System.currentTimeMillis());
                remettre(joueur, kit, contenu);
                joueur.saveData();
            }
        }
    }

    /** La console, un menu ou l'équipe donne un kit : ni droit du receveur, ni délai. Sur le fil du receveur. */
    public void donner(CommandSender sender, Player joueur, Kit kit) {
        Contenu.Lu contenu = contenu(sender, kit);
        if (contenu == null) {
            return;
        }
        plugin.messages().send(sender, "kits.donne-a", "%kit%", kit.nom(), "%joueur%", joueur.getName());
        remettre(joueur, kit, contenu);
    }

    private Contenu.Lu contenu(CommandSender sender, Kit kit) {
        Contenu.Lu contenu = Contenu.lire(kit.lignes(), plugin.objets());
        if (!contenu.fautes().isEmpty()) {
            plugin.getLogger().warning("Kit « " + kit.nom() + " » refusé, ligne incomprise : " + contenu.fautes());
            plugin.messages().send(sender, "kits.mal-defini");
            return null;
        }
        return contenu;
    }

    private void remettre(Player joueur, Kit kit, Contenu.Lu contenu) {
        boolean auSol = Dons.donner(joueur, regrouper(contenu.objets()));
        if (!contenu.commandes().isEmpty()) {
            String pseudo = joueur.getName();
            List<String> commandes = contenu.commandes();
            // Après les objets, depuis la console, dans l'ordre du fichier
            plugin.surGlobal(() -> {
                for (String commande : commandes) {
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), commande.replace("{player}", pseudo));
                }
            });
        }
        plugin.messages().send(joueur, "kits.recu", "%kit%", kit.nom());
        if (auSol) {
            plugin.messages().send(joueur, "kits.au-sol");
        }
    }

    /** Les objets pareils ensemble, dans l'ordre de leur première ligne, en piles pleines : la même place dans l'inventaire. */
    private static ItemStack[] regrouper(List<ItemStack> objets) {
        List<ItemStack> groupes = new ArrayList<>();
        List<Integer> totaux = new ArrayList<>();
        for (ItemStack objet : objets) {
            int i = 0;
            while (i < groupes.size() && !groupes.get(i).isSimilar(objet)) {
                i++;
            }
            if (i == groupes.size()) {
                groupes.add(objet);
                totaux.add(objet.getAmount());
            } else {
                totaux.set(i, totaux.get(i) + objet.getAmount());
            }
        }
        List<ItemStack> piles = new ArrayList<>();
        for (int i = 0; i < groupes.size(); i++) {
            ItemStack modele = groupes.get(i);
            int pile = Math.max(1, modele.getMaxStackSize());
            for (int reste = totaux.get(i); reste > 0; reste -= pile) {
                ItemStack objet = modele.clone();
                objet.setAmount(Math.min(pile, reste));
                piles.add(objet);
            }
        }
        return piles.toArray(ItemStack[]::new);
    }

    /** Applique un changement à kits.yml, l'écrit et le relit. Rend faux si l'écriture a échoué. */
    synchronized boolean modifier(UnaryOperator<YamlConfiguration> changement) {
        YamlConfiguration yaml = changement.apply(fichier);
        try {
            Ecriture.ecrire(new File(plugin.getDataFolder(), "kits.yml").toPath(), yaml.saveToString());
        } catch (IOException e) {
            plugin.getLogger().severe("kits.yml n'a pas pu être écrit : " + e.getMessage());
            return false;
        }
        recharger(yaml);
        return true;
    }

    /** Les objets écrits comme dans kits.yml. */
    List<String> ecrire(ItemStack[] objets) {
        List<String> lignes = new ArrayList<>();
        for (ItemStack objet : objets) {
            if (objet != null && !objet.getType().isAir()) {
                lignes.add(Contenu.ecrire(objet, plugin.objets()));
            }
        }
        return lignes;
    }
}
