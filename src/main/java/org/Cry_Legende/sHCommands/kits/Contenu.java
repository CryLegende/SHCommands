package org.Cry_Legende.sHCommands.kits;

import org.Cry_Legende.sHCommands.commun.Objets;
import org.Cry_Legende.socle.Couleurs;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;

/**
 * Les lignes d'un kit : « /commande » lancée par la console ({player} devient le pseudo), « objet quantité détails » comme
 * dans /give, ou « @… », l'objet exact tel que l'écrit /shcommands kit save quand le texte ne suffit pas à le redire.
 */
final class Contenu {

    record Lu(List<ItemStack> objets, List<String> commandes, List<String> fautes) {
    }

    private Contenu() {
    }

    static Lu lire(List<String> lignes, Objets noms) {
        Lu lu = new Lu(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        for (String ligne : lignes) {
            String texte = ligne.trim();
            if (texte.isEmpty()) {
                continue;
            }
            if (texte.startsWith("/")) {
                lu.commandes().add(texte.substring(1));
            } else if (texte.startsWith("@")) {
                try {
                    lu.objets().add(ItemStack.deserializeBytes(Base64.getDecoder().decode(texte.substring(1))));
                } catch (RuntimeException e) {
                    lu.fautes().add(ligne);
                }
            } else {
                ItemStack objet = objet(texte, noms);
                if (objet == null) {
                    lu.fautes().add(ligne);
                } else {
                    lu.objets().add(objet);
                }
            }
        }
        return lu;
    }

    private static ItemStack objet(String texte, Objets noms) {
        String[] mots = texte.split(" +");
        Material genre = Material.matchMaterial(mots[0]);
        if (genre == null) {
            genre = noms.trouver(mots[0]);
        }
        if (genre == null || !genre.isItem() || genre.isAir()) {
            return null;
        }
        int quantite = 1;
        if (mots.length > 1) {
            try {
                quantite = Integer.parseInt(mots[1]);
            } catch (NumberFormatException e) {
                return null;
            }
        }
        if (quantite < 1) {
            return null;
        }
        ItemStack objet = new ItemStack(genre, quantite);
        return Objets.detailler(objet, mots, 2) == null ? objet : null;
    }

    /** La ligne la plus lisible qui redonne exactement cet objet. */
    static String ecrire(ItemStack objet, Objets noms) {
        String simple = objet.getType().getKey().getKey() + " " + objet.getAmount();
        ItemStack relu = objet(simple, noms);
        if (relu != null && relu.equals(objet)) {
            return simple;
        }
        StringBuilder detaille = new StringBuilder(simple);
        if (objet.hasItemMeta()) {
            var meta = objet.getItemMeta();
            if (meta.hasDisplayName()) {
                detaille.append(" name:").append(mot(meta.getDisplayName()));
            }
            if (meta.hasLore()) {
                detaille.append(" lore:").append(String.join("|", meta.getLore().stream().map(Contenu::mot).toList()));
            }
            meta.getEnchants().forEach((enchantement, niveau) ->
                detaille.append(' ').append(enchantement.getKey().getKey()).append(':').append(niveau));
            relu = objet(detaille.toString(), noms);
            if (relu != null && relu.equals(objet)) {
                return detaille.toString();
            }
        }
        return "@" + Base64.getEncoder().encodeToString(objet.serializeAsBytes());
    }

    private static String mot(String texte) {
        return String.join("_", Arrays.asList(texte.replace('§', '&').replace("_", "\\_").replace("|", "\\|")
            .split(" ", -1)));
    }

    /** Un objet tel qu'on le lit dans la liste d'un kit. */
    static String resume(ItemStack objet) {
        var meta = objet.getItemMeta();
        String nom = meta != null && meta.hasDisplayName() ? meta.getDisplayName()
            : Couleurs.codes(objet.getType().getKey().getKey().replace('_', ' '));
        return objet.getAmount() + " " + nom;
    }
}
