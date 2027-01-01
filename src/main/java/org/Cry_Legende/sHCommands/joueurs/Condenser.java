package org.Cry_Legende.sHCommands.joueurs;

import io.papermc.paper.event.server.ServerResourcesReloadedEvent;
import org.Cry_Legende.sHCommands.SHCommands;
import org.Cry_Legende.sHCommands.commun.Commande;
import org.Cry_Legende.sHCommands.commun.Joueurs;
import org.Cry_Legende.socle.Dons;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.ShapelessRecipe;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * /condense : neuf (ou quatre) objets deviennent leur bloc. Sans argument, seulement ce qui se décompacte de nouveau ;
 * avec un nom d'objet, « hand », « inventory », « all » ou « blocks », toute recette qui s'y prête. La version qui passe
 * aussi par les pages d'inventaire se place devant cette commande.
 */
public final class Condenser extends Commande implements Listener {

    /** Une recette faite d'un seul genre d'objet. */
    record Uniforme(List<ItemStack> ingredients, ItemStack resultat) {

        boolean faiteDe(ItemStack objet) {
            for (ItemStack ingredient : ingredients) {
                if (!ingredient.isSimilar(objet)) {
                    return false;
                }
            }
            return true;
        }
    }

    private record Index(Map<Material, List<Uniforme>> parIngredient, Map<Material, List<Uniforme>> parResultat) {
    }

    private volatile Index index;

    public Condenser(SHCommands plugin) {
        super(plugin);
    }

    @EventHandler
    public void onRecettesRelues(ServerResourcesReloadedEvent event) {
        index = null;
    }

    @Override
    protected void lancer(CommandSender sender, String nom, String tape, String[] args) {
        Player joueur = soi(sender, tape);
        if (joueur == null || !peut(sender, "shcommands.condense")) {
            return;
        }
        plugin.surJoueur(joueur, () -> condenser(joueur, args));
    }

    private void condenser(Player joueur, String[] args) {
        PlayerInventory sac = joueur.getInventory();
        List<ItemStack> candidats = new ArrayList<>();
        boolean avecRetour = args.length == 0;
        if (avecRetour) {
            ajouter(candidats, sac, false, false);
        } else {
            switch (Joueurs.mot(args[0], "hand", "inventory", "invent", "all", "blocks")) {
                case "hand" -> candidats.add(sac.getItemInMainHand().clone());
                case "inventory", "invent", "all" -> ajouter(candidats, sac, true, false);
                case "blocks" -> ajouter(candidats, sac, true, true);
                default -> {
                    Material genre = plugin.objets().trouver(args[0]);
                    if (genre == null) {
                        dire(joueur, "joueurs.objet-inconnu", "%nom%", args[0]);
                        return;
                    }
                    candidats.add(new ItemStack(genre));
                }
            }
        }
        boolean fait = false;
        for (ItemStack candidat : candidats) {
            fait |= !candidat.getType().isAir() && compacter(joueur, candidat, avecRetour);
        }
        dire(joueur, fait ? "joueurs.condense.fait" : "joueurs.condense.rien");
    }

    /** Les cases du sac et la main secondaire ; avec l'armure quand on demande tout. */
    private static void ajouter(List<ItemStack> liste, PlayerInventory sac, boolean armure, boolean blocsSeuls) {
        ItemStack[] contenu = sac.getContents();
        for (int i = 0; i < contenu.length; i++) {
            if (!armure && i >= 36 && i < 40) {
                continue;
            }
            ItemStack objet = contenu[i];
            if (objet != null && !objet.getType().isAir() && (!blocsSeuls || objet.getType().isBlock())) {
                liste.add(objet.clone());
            }
        }
    }

    private boolean compacter(Player joueur, ItemStack objet, boolean avecRetour) {
        Index lu = index();
        Uniforme recette = choisir(lu.parIngredient.get(objet.getType()), objet);
        if (recette == null) {
            return false;
        }
        if (avecRetour && !seDecompacte(lu.parResultat.get(objet.getType()), recette.resultat)) {
            return false;
        }
        PlayerInventory sac = joueur.getInventory();
        int parBloc = recette.ingredients.size();
        int total = 0;
        ItemStack[] contenu = sac.getContents();
        for (int i = 0; i < contenu.length; i++) {
            if ((i < 36 || i >= 40) && contenu[i] != null && contenu[i].isSimilar(objet)) {
                total += contenu[i].getAmount();
            }
        }
        int pris = total - total % parBloc;
        if (pris <= 0) {
            return false;
        }
        int reste = pris;
        for (int i = 0; i < contenu.length && reste > 0; i++) {
            ItemStack pile = contenu[i];
            if ((i >= 36 && i < 40) || pile == null || !pile.isSimilar(objet)) {
                continue;
            }
            int retire = Math.min(reste, pile.getAmount());
            reste -= retire;
            pile.setAmount(pile.getAmount() - retire);
            sac.setItem(i, pile.getAmount() > 0 ? pile : null);
        }
        ItemStack blocs = recette.resultat.clone();
        blocs.setAmount(pris / parBloc * recette.resultat.getAmount());
        Dons.donner(joueur, blocs);
        // Les fioles de miel rendent leurs fioles vides, comme à l'établi
        Material rendu = objet.getType().getCraftingRemainingItem();
        if (rendu != null) {
            Dons.donner(joueur, new ItemStack(rendu, pris));
        }
        return true;
    }

    /** La plus grande recette de 4 ou 9 qui rend moins d'objets qu'elle n'en prend ; la première à égalité. */
    static Uniforme choisir(Collection<Uniforme> recettes, ItemStack objet) {
        Uniforme meilleure = null;
        if (recettes != null) {
            for (Uniforme recette : recettes) {
                int taille = recette.ingredients.size();
                if ((taille == 4 || taille == 9) && taille > recette.resultat.getAmount()
                    && (meilleure == null || taille > meilleure.ingredients.size()) && recette.faiteDe(objet)) {
                    meilleure = recette;
                }
            }
        }
        return meilleure;
    }

    private static boolean seDecompacte(Collection<Uniforme> recettes, ItemStack bloc) {
        if (recettes != null) {
            for (Uniforme recette : recettes) {
                if (recette.faiteDe(bloc)) {
                    return true;
                }
            }
        }
        return false;
    }

    private Index index() {
        Index lu = index;
        if (lu != null) {
            return lu;
        }
        synchronized (this) {
            if (index == null) {
                index = lire(Bukkit.recipeIterator());
            }
            return index;
        }
    }

    private static Index lire(Iterator<Recipe> recettes) {
        Index lu = new Index(new HashMap<>(), new HashMap<>());
        while (recettes.hasNext()) {
            Recipe recette = recettes.next();
            Collection<ItemStack> cases;
            if (recette instanceof ShapedRecipe forme) {
                if (forme.getShape().length != forme.getShape()[0].length()) {
                    continue;
                }
                cases = forme.getIngredientMap().values();
            } else if (recette instanceof ShapelessRecipe sansForme) {
                cases = sansForme.getIngredientList();
            } else {
                continue;
            }
            List<ItemStack> ingredients = new ArrayList<>(cases.size());
            for (ItemStack ingredient : cases) {
                if (ingredient != null) {
                    ingredients.add(ingredient);
                }
            }
            if (ingredients.isEmpty()
                || ingredients.stream().anyMatch(i -> i.getType() != ingredients.getFirst().getType())) {
                continue;
            }
            Uniforme uniforme = new Uniforme(ingredients, recette.getResult());
            lu.parIngredient.computeIfAbsent(ingredients.getFirst().getType(), k -> new ArrayList<>()).add(uniforme);
            lu.parResultat.computeIfAbsent(uniforme.resultat.getType(), k -> new ArrayList<>()).add(uniforme);
        }
        return lu;
    }

    @Override
    protected List<String> proposer(CommandSender sender, String nom, String tape, String[] args) {
        if (args.length != 1) {
            return List.of();
        }
        List<String> mots = new ArrayList<>(List.of("hand", "inventory", "all", "blocks"));
        if (args[0].length() >= 3) {
            mots.addAll(plugin.objets().noms(args[0]));
        }
        return mots;
    }
}
