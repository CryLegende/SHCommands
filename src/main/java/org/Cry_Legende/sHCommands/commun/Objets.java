package org.Cry_Legende.sHCommands.commun;

import org.Cry_Legende.socle.Couleurs;
import org.Cry_Legende.socle.NomsJeu;
import org.Cry_Legende.socle.Proche;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Un objet d'après son nom tapé (« diamond_block », « diamondblock », un alias de pratiques.yml ou une faute de frappe
 * quand il n'y a qu'une réponse) et ses détails écrits comme dans un /give : name:, lore: (| entre les lignes, _ pour une
 * espace) et enchantement:niveau.
 */
public final class Objets {

    private static final Pattern SEPARATEUR = Pattern.compile("[:+',;.]");
    private static final Pattern SOULIGNE = Pattern.compile("(?<!\\\\)_");
    private static final Pattern BARRE = Pattern.compile("(?<!\\\\)\\|");

    private final Map<String, Material> parNom = new HashMap<>();
    private final List<String> cles = new ArrayList<>();
    private volatile Map<String, Material> alias = Map.of();

    public Objets() {
        for (Material genre : Material.values()) {
            if (genre.isLegacy() || !genre.isItem() || genre.isAir()) {
                continue;
            }
            String cle = genre.getKey().getKey();
            cles.add(cle);
            parNom.put(cle, genre);
            parNom.putIfAbsent(cle.replace("_", ""), genre);
        }
    }

    /** Relit la section alias-objets : nom court vers identifiant du jeu. */
    public void recharger(ConfigurationSection section, java.util.logging.Logger journal) {
        Map<String, Material> lus = new HashMap<>();
        if (section != null) {
            for (String nom : section.getKeys(false)) {
                Material genre = NomsJeu.materiau(section.getString(nom, ""), journal, "pratiques.yml alias-objets." + nom);
                if (genre != null) {
                    lus.put(nom.toLowerCase(Locale.ROOT), genre);
                }
            }
        }
        alias = Map.copyOf(lus);
    }

    public Material trouver(String tape) {
        if (tape.length() > 64) {
            return null;
        }
        String nom = tape.toLowerCase(Locale.ROOT);
        if (nom.startsWith("minecraft:")) {
            nom = nom.substring("minecraft:".length());
        }
        Material genre = alias.get(nom);
        if (genre == null) {
            genre = parNom.get(nom);
        }
        if (genre != null) {
            return genre;
        }
        String proche = Proche.trouver(nom, cles);
        return proche == null ? null : parNom.get(proche);
    }

    /** Noms qui commencent par ce qui est tapé, pour la complétion. */
    public Collection<String> noms(String debut) {
        String bas = debut.toLowerCase(Locale.ROOT);
        return cles.stream().filter(c -> c.startsWith(bas)).limit(60).toList();
    }

    /**
     * Applique à l'objet les détails tapés après lui.
     *
     * @return le premier détail qui n'est pas compris, ou null si tout l'est
     */
    public static String detailler(ItemStack objet, String[] details, int depuis) {
        for (int i = depuis; i < details.length; i++) {
            if (details[i].isEmpty()) {
                continue;
            }
            String[] mot = SEPARATEUR.split(details[i], 2);
            if (mot.length < 2) {
                return details[i];
            }
            ItemMeta meta = objet.getItemMeta();
            String cle = mot[0].toLowerCase(Locale.ROOT);
            if (cle.equals("name")) {
                meta.setDisplayName(texte(mot[1]));
            } else if (cle.equals("lore") || cle.equals("desc")) {
                List<String> lignes = new ArrayList<>();
                for (String ligne : BARRE.split(mot[1])) {
                    lignes.add(texte(ligne).replace("\\|", "|"));
                }
                meta.setLore(lignes);
            } else {
                Enchantment enchantement = NomsJeu.enchantement(mot[0], null, null);
                int niveau;
                try {
                    niveau = Integer.parseInt(mot[1]);
                } catch (NumberFormatException e) {
                    return details[i];
                }
                if (enchantement == null || niveau < 1 || niveau > 255) {
                    return details[i];
                }
                if (meta instanceof EnchantmentStorageMeta livre) {
                    livre.addStoredEnchant(enchantement, niveau, true);
                } else {
                    meta.addEnchant(enchantement, niveau, true);
                }
            }
            objet.setItemMeta(meta);
        }
        return null;
    }

    private static String texte(String brut) {
        return Couleurs.codes(SOULIGNE.matcher(brut).replaceAll(" ").replace("\\_", "_"));
    }
}
