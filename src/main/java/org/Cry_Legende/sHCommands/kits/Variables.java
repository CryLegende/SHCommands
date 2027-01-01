package org.Cry_Legende.sHCommands.kits;

import me.clip.placeholderapi.PlaceholderAPIPlugin;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.Cry_Legende.sHCommands.SHCommands;
import org.bukkit.entity.Player;

import java.util.Locale;

/**
 * %shcommands_kit_dispo_<kit>% : le délai du kit est passé (oui ou non, sans regarder le droit) ;
 * %shcommands_kit_temps_<kit>% : ce qu'il reste à attendre, vide si rien.
 */
public final class Variables extends PlaceholderExpansion {

    private final SHCommands plugin;
    private final Kits kits;

    public Variables(SHCommands plugin, Kits kits) {
        this.plugin = plugin;
        this.kits = kits;
    }

    @Override
    public String getIdentifier() {
        return "shcommands";
    }

    @Override
    public String getAuthor() {
        return "Cry_Legende";
    }

    @Override
    public String getVersion() {
        return plugin.getPluginMeta().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onPlaceholderRequest(Player joueur, String demande) {
        String bas = demande.toLowerCase(Locale.ROOT);
        boolean dispo = bas.startsWith("kit_dispo_");
        if (!dispo && !bas.startsWith("kit_temps_")) {
            return null;
        }
        Kit kit = kits.kit(bas.substring("kit_dispo_".length()));
        if (joueur == null) {
            return "";
        }
        if (dispo) {
            return kit != null && kits.pret() && kits.etat(joueur, kit) == Kit.Etat.DISPONIBLE
                ? PlaceholderAPIPlugin.booleanTrue() : PlaceholderAPIPlugin.booleanFalse();
        }
        return kit == null || !kits.pret() ? "" : kits.attente(joueur, kit);
    }
}
