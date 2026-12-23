package org.Cry_Legende.sHCommands.file;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.Cry_Legende.sHCommands.Messages;
import org.Cry_Legende.sHCommands.SHCommands;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.RemoteConsoleCommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * /shqueuecommands (alias /qc) : met en file d'attente les commandes destinées aux joueurs hors ligne ; elles partent de
 * la console à leur prochaine connexion. Les commandes qui attendent depuis trop longtemps sont purgées.
 * <pre>/qc queue &lt;joueur&gt; &lt;commande...&gt; | reload | list [joueur] | clear &lt;joueur&gt;</pre>
 * La file est lue et modifiée depuis plusieurs fils de région : elle est faite de listes concurrentes, et le fichier est
 * réécrit hors du fil principal.
 */
public final class FileAttente implements TabExecutor, Listener {

    private static final String DROIT_QUEUE = "shcommands.queue";
    private static final String DROIT_RELOAD = "shcommands.admin.reload";
    private static final String DROIT_LIST = "shcommands.admin.queue.list";
    private static final String DROIT_CLEAR = "shcommands.admin.queue.clear";
    /** Intervalle entre deux purges des commandes trop anciennes : une heure. */
    private static final long PURGE_TICKS = 20L * 60L * 60L;

    /** Une commande demandée par /qc queue : pseudo tel qu'il est tapé, puis avec ses vraies majuscules si le serveur le connaît. */
    private record Demande(CommandSender sender, String tape, String nom, UUID uuid, String commande) {
    }

    private final SHCommands plugin;
    private final Map<UUID, List<Attente>> file = new ConcurrentHashMap<>();
    private final Demandes<Demande> demandes = new Demandes<>(this::finir);
    private final File fichier;
    private final Object verrou = new Object();
    private final AtomicBoolean ecritureDemandee = new AtomicBoolean();
    private volatile long delaiTicks = 100;
    private volatile long purgeJours = 90;
    private volatile int lignes = 10;
    private ScheduledTask purge;

    public FileAttente(SHCommands plugin) {
        this.plugin = plugin;
        this.fichier = new File(new File(plugin.getDataFolder(), "donnees"), "file-attente.yml");
    }

    /** Lit le fichier, branche la commande et la connexion, lance la purge horaire ; à appeler une seule fois. */
    public void enregistrer() {
        charger();
        PluginCommand commande = plugin.getCommand("shqueuecommands");
        commande.setExecutor(this);
        commande.setTabCompleter(this);
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        // Un serveur qui ne redémarre presque jamais doit purger aussi : au démarrage puis toutes les heures
        purge = Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, t -> purger(), PURGE_TICKS, PURGE_TICKS);
    }

    /** Relit file-attente.yml, puis applique tout de suite un délai de purge modifié. */
    public void recharger(ConfigurationSection config) {
        delaiTicks = config.getLong("execution-delay-ticks", 100L);
        purgeJours = config.getLong("purge-after-days", 90L);
        lignes = Math.max(1, config.getInt("list-lines", 10));
        purger();
    }

    /** Arrêt du plugin : la file est écrite une dernière fois, sans attendre. */
    public void arreter() {
        if (purge != null) {
            purge.cancel();
            purge = null;
        }
        // Une commande dont le joueur était encore en vérification n'est pas perdue : elle attend sa prochaine connexion
        demandes.terminer(d -> Bukkit.getOfflinePlayer(d.uuid()).hasPlayedBefore(), (d, dejaVenu) -> {
            if (dejaVenu || Bukkit.getPlayer(d.uuid()) != null) {
                ajouter(d.uuid(), d.commande());
            }
        });
        ecrire();
    }

    // ---------------------------------------------------------------- fichier

    private void charger() {
        file.clear();
        long maintenant = System.currentTimeMillis();
        int sansDate = 0;
        if (fichier.isFile()) {
            try {
                Donnees.Lecture lecture = Donnees.lire(Files.readString(fichier.toPath(), StandardCharsets.UTF_8), maintenant, plugin.getLogger());
                file.putAll(lecture.file());
                sansDate = lecture.sansDate();
            } catch (IOException e) {
                plugin.getLogger().severe("file-attente : fichier des commandes en attente illisible : " + e.getMessage());
            }
        }
        int total = file.values().stream().mapToInt(List::size).sum();
        plugin.getLogger().info("File d'attente : " + total + " commande(s) en attente pour " + file.size() + " joueur(s).");
        if (sansDate > 0) {
            // Écrit tout de suite les dates : sans cela, un arrêt brutal les ferait repartir de zéro au prochain chargement
            plugin.getLogger().info("File d'attente : " + sansDate + " commande(s) sans date, datées d'aujourd'hui pour la purge.");
            ecrire();
        }
    }

    /**
     * Demande l'écriture du fichier. Les demandes qui se suivent (un vote envoie plusieurs commandes d'un coup) sont
     * regroupées en une seule écriture, faite hors du fil principal avec l'état de la file à ce moment-là.
     */
    private void demanderEcriture() {
        if (!plugin.isEnabled()) {
            ecrire();
            return;
        }
        if (ecritureDemandee.compareAndSet(false, true)) {
            Bukkit.getAsyncScheduler().runDelayed(plugin, t -> {
                ecritureDemandee.set(false);
                ecrire();
            }, 50, TimeUnit.MILLISECONDS);
        }
    }

    /** Écrit la file dans un fichier temporaire puis le remplace : un arrêt en cours d'écriture ne tronque rien. */
    private void ecrire() {
        synchronized (verrou) {
            String texte = Donnees.ecrire(file);
            try {
                File dossier = fichier.getParentFile();
                if (dossier != null) {
                    dossier.mkdirs();
                }
                File tmp = new File(dossier, fichier.getName() + ".tmp");
                Files.writeString(tmp.toPath(), texte, StandardCharsets.UTF_8);
                try {
                    Files.move(tmp.toPath(), fichier.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                } catch (AtomicMoveNotSupportedException e) {
                    Files.move(tmp.toPath(), fichier.toPath(), StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (IOException e) {
                plugin.getLogger().severe("file-attente : impossible d'écrire les commandes en attente : " + e.getMessage());
            }
        }
    }

    // ---------------------------------------------------------------- file

    private void ajouter(UUID uuid, String commande) {
        Attente attente = new Attente(commande, System.currentTimeMillis());
        // Atomique avec le retrait de la liste d'un joueur : une commande n'est jamais ajoutée à une liste déjà prise
        file.compute(uuid, (k, liste) -> {
            List<Attente> l = liste != null ? liste : new CopyOnWriteArrayList<>();
            l.add(attente);
            return l;
        });
        demanderEcriture();
    }

    /** Retire et rend les commandes d'un joueur, null s'il n'en a pas. */
    private List<String> prendre(UUID uuid) {
        List<Attente> retirees = file.remove(uuid);
        if (retirees == null) {
            return null;
        }
        List<String> commandes = new ArrayList<>(retirees.size());
        for (Attente a : retirees) {
            commandes.add(a.command());
        }
        return commandes;
    }

    /** Supprime les commandes en attente depuis plus de purge-after-days jours (joueurs connectés ignorés). */
    private void purger() {
        long jours = purgeJours;
        if (jours <= 0) {
            return;
        }
        long limite = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(jours);
        int total = 0;
        for (Map.Entry<UUID, List<Attente>> entree : file.entrySet()) {
            if (Bukkit.getPlayer(entree.getKey()) != null) {
                continue;
            }
            List<Attente> commandes = entree.getValue();
            int avant = commandes.size();
            commandes.removeIf(a -> a.queuedAt() < limite);
            int purgees = avant - commandes.size();
            if (purgees > 0) {
                total += purgees;
                String nom = Bukkit.getOfflinePlayer(entree.getKey()).getName();
                plugin.getLogger().info(purgees + " commande(s) en file depuis plus de " + jours + " jours purgée(s) pour "
                    + (nom != null ? nom : entree.getKey().toString()));
            }
            if (commandes.isEmpty()) {
                file.remove(entree.getKey(), commandes);
            }
        }
        if (total > 0) {
            demanderEcriture();
        }
    }

    /**
     * Résout un joueur par son nom sans requête réseau. Les joueurs sont identifiés par leur UUID hors ligne (md5 de
     * « OfflinePlayer:&lt;nom&gt; ») : Bukkit.getOfflinePlayer(String) interroge Mojang et renvoie l'UUID premium des
     * comptes originaux.
     */
    private static OfflinePlayer joueurParNom(String nom) {
        Player enLigne = Bukkit.getPlayerExact(nom);
        if (enLigne != null) {
            return enLigne;
        }
        return Bukkit.getOfflinePlayer(uuidHorsLigne(nomExact(Bukkit.getOfflinePlayerIfCached(nom), nom)));
    }

    /** Le cache de noms rétablit la casse exacte, qui change l'UUID hors ligne. */
    private static String nomExact(OfflinePlayer connu, String nom) {
        return connu != null && connu.getName() != null ? connu.getName() : nom;
    }

    private static UUID uuidHorsLigne(String nom) {
        return UUID.nameUUIDFromBytes(("OfflinePlayer:" + nom).getBytes(StandardCharsets.UTF_8));
    }

    private static void executer(String commande, Player joueur) {
        String c = commande.replace("%player%", joueur.getName()).replace("%uuid%", joueur.getUniqueId().toString());
        if (c.startsWith("/")) {
            c = c.substring(1);
        }
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), c);
    }

    // ---------------------------------------------------------------- connexion

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        // Les commandes restent dans la file jusqu'à leur exécution : si le joueur repart pendant le délai ou si le
        // serveur s'arrête, elles sont conservées au lieu d'être perdues.
        List<Attente> attente = file.get(uuid);
        if (attente == null || attente.isEmpty()) {
            return;
        }
        long delai = delaiTicks;
        if (delai <= 0) {
            Bukkit.getGlobalRegionScheduler().run(plugin, t -> jouer(uuid));
        } else {
            Bukkit.getGlobalRegionScheduler().runDelayed(plugin, t -> jouer(uuid), delai);
        }
    }

    private void jouer(UUID uuid) {
        Player joueur = Bukkit.getPlayer(uuid);
        if (joueur == null || !joueur.isOnline()) {
            return; // Reparti : la file est gardée pour sa prochaine connexion
        }
        List<String> commandes = prendre(uuid);
        if (commandes == null || commandes.isEmpty()) {
            return; // Déjà traitées par une connexion précédente
        }
        for (String c : commandes) {
            try {
                executer(c, joueur);
            } catch (RuntimeException e) {
                // Une commande en erreur ne doit pas faire perdre les suivantes
                plugin.getLogger().warning("Commande en file en erreur pour " + joueur.getName() + " (" + c + ") : " + e.getMessage());
            }
        }
        envoyer(joueur, "file-attente.commands-executed-on-join", "%count%", String.valueOf(commandes.size()));
        plugin.getLogger().info(joueur.getName() + " : " + commandes.size() + " commande(s) en attente exécutée(s).");
        // Après l'exécution, pour que les commandes retirées le soient aussi sur le disque
        demanderEcriture();
    }

    // ---------------------------------------------------------------- messages

    /** Un message de file-attente.* avec le préfixe de la file ; un message laissé vide n'est pas envoyé. */
    private String message(String cle, String... remplacements) {
        Messages m = plugin.messages();
        String texte = m.get(cle, remplacements);
        return texte.isBlank() ? "" : m.get("file-attente.prefix") + texte;
    }

    private void envoyer(CommandSender a, String cle, String... remplacements) {
        String texte = message(cle, remplacements);
        if (!texte.isEmpty()) {
            a.sendMessage(texte);
        }
    }

    /** Compte rendu d'une commande réussie : pas envoyé à la console, d'où partent les commandes des autres plugins. */
    private void envoyerResultat(CommandSender a, String cle, String... remplacements) {
        if (a instanceof ConsoleCommandSender || a instanceof RemoteConsoleCommandSender) {
            return;
        }
        envoyer(a, cle, remplacements);
    }

    // ---------------------------------------------------------------- commande

    /** Les sous-commandes que l'expéditeur a le droit d'utiliser, dans l'ordre d'affichage. */
    private static List<String> permises(CommandSender a) {
        List<String> permises = new ArrayList<>();
        if (a.hasPermission(DROIT_QUEUE)) permises.add("queue");
        if (a.hasPermission(DROIT_RELOAD)) permises.add("reload");
        if (a.hasPermission(DROIT_LIST)) permises.add("list");
        if (a.hasPermission(DROIT_CLEAR)) permises.add("clear");
        return permises;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        List<String> permises = permises(sender);
        if (permises.isEmpty()) {
            envoyer(sender, "file-attente.no-permission");
            return true;
        }
        String sous = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        if (!permises.contains(sous)) {
            // Sous-commande inconnue, ou connue mais sans le droit : le même usage, limité à ce que l'expéditeur peut faire
            envoyer(sender, "file-attente.usage", "%subcommands%", String.join("|", permises));
            return true;
        }
        switch (sous) {
            case "reload" -> plugin.rechargerModule(sender, "file-attente");
            case "list" -> lister(sender, args);
            case "clear" -> vider(sender, args);
            default -> mettre(sender, args);
        }
        return true;
    }

    private void mettre(CommandSender sender, String[] args) {
        if (args.length < 3) { // queue <joueur> <commande...>
            envoyer(sender, "file-attente.invalid-usage");
            return;
        }
        OfflinePlayer connu = Bukkit.getOfflinePlayerIfCached(args[1]);
        String nom = nomExact(connu, args[1]);
        UUID uuid = uuidHorsLigne(nom);
        Demande demande = new Demande(sender, args[1], nom, uuid, String.join(" ", Arrays.copyOfRange(args, 2, args.length)));
        // Dans le cache sous l'UUID de ce serveur : il s'y est connecté, son fichier de joueur n'a rien à apprendre
        if (connu != null && (connu.isOnline() || connu.getUniqueId().equals(uuid))) {
            demandes.ajouter(demande);
            return;
        }
        // hasPlayedBefore lit et décompresse tout le fichier du joueur : hors du fil principal
        Consumer<Boolean> reponse = demandes.attendre(demande);
        Bukkit.getAsyncScheduler().runNow(plugin, t -> {
            boolean dejaVenu = false;
            try {
                dejaVenu = Bukkit.getOfflinePlayer(uuid).hasPlayedBefore();
            } finally {
                reponse.accept(dejaVenu);
                Bukkit.getScheduler().runTask(plugin, demandes::avancer);
            }
        });
    }

    /** Fin d'une demande, sur le fil principal : la commande part, attend la prochaine connexion, ou est refusée. */
    private void finir(Demande d, boolean dejaVenu) {
        Player enLigne = Bukkit.getPlayerExact(d.nom());
        if (enLigne != null && enLigne.isOnline()) {
            // Le joueur est en ligne : la commande part tout de suite
            executer(d.commande(), enLigne);
            envoyerResultat(d.sender(), "file-attente.command-executed-immediately", "%player%", enLigne.getName(), "%command%", d.commande());
        } else if (dejaVenu) {
            ajouter(d.uuid(), d.commande());
            envoyerResultat(d.sender(), "file-attente.command-queued", "%player%", d.nom(), "%command%", d.commande());
        } else {
            envoyer(d.sender(), "file-attente.player-not-found", "%player%", d.tape());
        }
    }

    /** Sans argument : le total et les files les plus longues ; avec un joueur : ses commandes en attente. */
    private void lister(CommandSender sender, String[] args) {
        long maintenant = System.currentTimeMillis();
        int max = lignes;
        if (args.length >= 2) {
            UUID uuid = joueurParNom(args[1]).getUniqueId();
            String nom = nomAffiche(uuid, args[1]);
            List<Attente> commandes = file.get(uuid);
            if (commandes == null || commandes.isEmpty()) {
                envoyer(sender, "file-attente.list-player-none", "%player%", nom);
                return;
            }
            List<Attente> copie = List.copyOf(commandes);
            envoyer(sender, "file-attente.list-player-header", "%player%", nom, "%count%", String.valueOf(copie.size()));
            int montrees = Math.min(max, copie.size());
            for (Attente a : copie.subList(0, montrees)) {
                envoyer(sender, "file-attente.list-command", "%command%", a.command(), "%age%", age(maintenant - a.queuedAt()));
            }
            if (copie.size() > montrees) {
                envoyer(sender, "file-attente.list-more", "%more%", String.valueOf(copie.size() - montrees));
            }
            return;
        }
        int total = 0;
        List<Map.Entry<UUID, List<Attente>>> entrees = new ArrayList<>();
        for (Map.Entry<UUID, List<Attente>> entree : file.entrySet()) {
            int n = entree.getValue().size();
            if (n == 0) continue;
            total += n;
            entrees.add(Map.entry(entree.getKey(), List.copyOf(entree.getValue())));
        }
        if (total == 0) {
            envoyer(sender, "file-attente.list-empty");
            return;
        }
        envoyer(sender, "file-attente.list-summary", "%count%", String.valueOf(total), "%players%", String.valueOf(entrees.size()));
        entrees.sort((a, b) -> Integer.compare(b.getValue().size(), a.getValue().size()));
        for (Map.Entry<UUID, List<Attente>> entree : entrees.subList(0, Math.min(max, entrees.size()))) {
            long plusAncienne = entree.getValue().stream().mapToLong(Attente::queuedAt).min().orElse(maintenant);
            envoyer(sender, "file-attente.list-player", "%player%", nomAffiche(entree.getKey(), entree.getKey().toString()),
                "%count%", String.valueOf(entree.getValue().size()), "%age%", age(maintenant - plusAncienne));
        }
        if (entrees.size() > max) {
            envoyer(sender, "file-attente.list-more", "%more%", String.valueOf(entrees.size() - max));
        }
    }

    /** Retire toutes les commandes en attente d'un joueur. */
    private void vider(CommandSender sender, String[] args) {
        if (args.length != 2) {
            envoyer(sender, "file-attente.clear-usage");
            return;
        }
        UUID uuid = joueurParNom(args[1]).getUniqueId();
        String nom = nomAffiche(uuid, args[1]);
        List<Attente> retirees = file.remove(uuid);
        if (retirees == null || retirees.isEmpty()) {
            envoyer(sender, "file-attente.list-player-none", "%player%", nom);
            return;
        }
        plugin.getLogger().info(sender.getName() + " a retiré " + retirees.size() + " commande(s) en file de " + nom);
        demanderEcriture();
        envoyer(sender, "file-attente.clear-done", "%player%", nom, "%count%", String.valueOf(retirees.size()));
    }

    /** Pseudo du joueur d'après son UUID (sans requête réseau), ou le texte de repli. */
    private static String nomAffiche(UUID uuid, String repli) {
        String nom = Bukkit.getOfflinePlayer(uuid).getName();
        return nom != null ? nom : repli;
    }

    /** Durée en jours et heures, heures et minutes, ou minutes (formats age-* de messages.yml). */
    private String age(long millis) {
        Messages m = plugin.messages();
        long minutes = Math.max(0, TimeUnit.MILLISECONDS.toMinutes(millis));
        if (minutes >= 24 * 60) {
            return m.get("file-attente.age-days", "%days%", String.valueOf(minutes / (24 * 60)), "%hours%", String.valueOf((minutes / 60) % 24));
        }
        if (minutes >= 60) {
            return m.get("file-attente.age-hours", "%hours%", String.valueOf(minutes / 60), "%minutes%", String.valueOf(minutes % 60));
        }
        return m.get("file-attente.age-minutes", "%minutes%", String.valueOf(minutes));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> propositions = new ArrayList<>();
        List<String> permises = permises(sender);
        if (args.length == 1) {
            String saisi = args[0].toLowerCase(Locale.ROOT);
            permises.stream().filter(n -> n.startsWith(saisi)).forEach(propositions::add);
        } else if (args.length == 2 && permises.contains(args[0].toLowerCase(Locale.ROOT))
            && (args[0].equalsIgnoreCase("queue") || args[0].equalsIgnoreCase("list") || args[0].equalsIgnoreCase("clear"))) {
            String saisi = args[1].toLowerCase(Locale.ROOT);
            // Les joueurs hors ligne ne sont pas proposés : la liste serait très longue
            Bukkit.getOnlinePlayers().stream().map(Player::getName)
                .filter(n -> n.toLowerCase(Locale.ROOT).startsWith(saisi)).forEach(propositions::add);
        }
        propositions.sort(null);
        return propositions;
    }
}
