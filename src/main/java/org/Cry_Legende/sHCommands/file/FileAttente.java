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
import org.bukkit.configuration.InvalidConfigurationException;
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
    /**
     * Commandes lancées au plus dans un tick pour un joueur qui se connecte : après des semaines de votes il peut en avoir un
     * millier, qui figeraient le serveur si elles partaient d'un coup.
     */
    private static final int PAR_TICK = 50;

    /** Un joueur désigné par un pseudo tapé : son nom exact et son UUID sur ce serveur ; {@code dejaVenu} : pas besoin de le vérifier. */
    private record Vise(String nom, UUID uuid, boolean dejaVenu) {
    }

    /** Une commande demandée par /qc queue : pseudo tel qu'il est tapé, joueur visé et commande. */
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
        purge = Bukkit.getAsyncScheduler().runAtFixedRate(plugin, t -> purger(), 1, 1, TimeUnit.HOURS);
    }

    /** Relit file-attente.yml, puis applique tout de suite un délai de purge modifié. */
    public void recharger(ConfigurationSection config) {
        delaiTicks = config.getLong("execution-delay-ticks", 100L);
        purgeJours = config.getLong("purge-after-days", 90L);
        lignes = Math.max(1, config.getInt("list-lines", 10));
        Bukkit.getAsyncScheduler().runNow(plugin, t -> purger());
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
            } catch (IOException | InvalidConfigurationException e) {
                mettreDeCote(e);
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

    /** Fichier abîmé : écarté sous un autre nom, sinon la prochaine écriture effacerait les commandes qu'il contient encore. */
    private void mettreDeCote(Exception erreur) {
        File ecarte = new File(fichier.getParentFile(), "file-attente-illisible-" + System.currentTimeMillis() + ".yml");
        try {
            Files.move(fichier.toPath(), ecarte.toPath());
            plugin.getLogger().severe("File d'attente : donnees/" + fichier.getName() + " est illisible, la file repart vide. Ses commandes sont dans donnees/"
                + ecarte.getName() + " : corriger ce fichier, puis le remettre à la place de l'autre, serveur éteint. " + erreur.getMessage());
        } catch (IOException e) {
            plugin.getLogger().severe("File d'attente : donnees/" + fichier.getName() + " est illisible et n'a pas pu être écarté (" + e.getMessage() + ").");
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
        ajouter(uuid, new Attente(commande, System.currentTimeMillis()));
    }

    private void ajouter(UUID uuid, Attente attente) {
        // Atomique avec le retrait de la liste d'un joueur : une commande n'est jamais ajoutée à une liste déjà prise
        file.compute(uuid, (k, liste) -> {
            List<Attente> l = liste != null ? liste : new CopyOnWriteArrayList<>();
            l.add(attente);
            return l;
        });
        demanderEcriture();
    }

    /** Supprime les commandes en attente depuis plus de purge-after-days jours (joueurs connectés ignorés). Hors du fil principal. */
    private void purger() {
        long jours = purgeJours;
        if (jours <= 0) {
            return;
        }
        long limite = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(jours);
        boolean purgee = false;
        for (UUID uuid : file.keySet()) {
            if (Bukkit.getPlayer(uuid) != null) {
                continue;
            }
            int[] retirees = new int[1];
            // Sous le même verrou que l'ajout : une commande qui arrive pendant la purge n'est pas perdue avec la liste
            file.computeIfPresent(uuid, (k, commandes) -> {
                int avant = commandes.size();
                commandes.removeIf(a -> a.queuedAt() < limite);
                retirees[0] = avant - commandes.size();
                return commandes.isEmpty() ? null : commandes;
            });
            if (retirees[0] > 0) {
                purgee = true;
                plugin.getLogger().info(retirees[0] + " commande(s) en file depuis plus de " + jours + " jours purgée(s) pour " + nomLu(uuid) + ".");
            }
        }
        if (purgee) {
            demanderEcriture();
        }
    }

    /**
     * Joueur désigné par un pseudo, sans lecture de fichier ni requête réseau. Le cache des pseudos du serveur rétablit les
     * majuscules exactes, qui changent l'UUID.
     */
    private static Vise viser(String pseudo) {
        Player enLigne = Bukkit.getPlayerExact(pseudo);
        if (enLigne != null) {
            return new Vise(enLigne.getName(), enLigne.getUniqueId(), true);
        }
        OfflinePlayer connu = Bukkit.getOfflinePlayerIfCached(pseudo);
        String nom = connu != null && connu.getName() != null ? connu.getName() : pseudo;
        UUID enCache = connu == null ? null : connu.getUniqueId();
        UUID uuid = uuidSurCeServeur(nom, enCache);
        // Dans le cache sous l'UUID de ce serveur : il s'y est connecté, son fichier de joueur n'a rien à apprendre
        return new Vise(nom, uuid, uuid.equals(enCache));
    }

    /**
     * UUID d'un joueur sur ce serveur : celui que donne Floodgate à un joueur Bedrock (00000000-0000-0000-…), gardé dans le
     * cache des pseudos ; pour tous les autres, l'UUID hors ligne de leur pseudo. Le cache peut contenir l'UUID premium d'un
     * compte original : il ne sert pas ici.
     */
    static UUID uuidSurCeServeur(String nom, UUID enCache) {
        return enCache != null && enCache.getMostSignificantBits() == 0 ? enCache
            : UUID.nameUUIDFromBytes(("OfflinePlayer:" + nom).getBytes(StandardCharsets.UTF_8));
    }

    /** Lance une commande de la file pour un joueur connecté. Faux si aucun plugin ne connaît cette commande. */
    private static boolean executer(String commande, Player joueur) {
        String c = commande.replace("%player%", joueur.getName()).replace("%uuid%", joueur.getUniqueId().toString());
        return Bukkit.dispatchCommand(Bukkit.getConsoleSender(), c.startsWith("/") ? c.substring(1) : c);
    }

    /** Commande qu'aucun plugin ne connaît (plugin pas démarré ou retiré) : gardée pour la prochaine connexion du joueur. */
    private void garder(UUID uuid, String nom, Attente attente) {
        plugin.getLogger().warning("File d'attente : commande inconnue pour " + nom + ", gardée jusqu'à sa prochaine connexion : /" + attente.command());
        ajouter(uuid, attente);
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
        List<Attente> commandes = file.get(uuid);
        if (joueur == null || commandes == null) {
            return; // Reparti (la file est gardée pour sa prochaine connexion), ou commandes déjà lancées
        }
        jouer(joueur, List.copyOf(commandes), 0, 0);
    }

    /**
     * Lance les commandes à partir de {@code debut}, la suite au tick suivant. Chacune sort de la file juste avant de partir :
     * si le joueur s'en va ou si le serveur s'arrête, celles qui restent attendent sa prochaine connexion.
     */
    private void jouer(Player joueur, List<Attente> commandes, int debut, int dejaFaites) {
        UUID uuid = joueur.getUniqueId();
        int faites = dejaFaites;
        int fin = Math.min(commandes.size(), debut + PAR_TICK);
        for (Attente a : commandes.subList(debut, fin)) {
            if (Bukkit.getPlayer(uuid) != joueur) {
                break;
            }
            if (!retirer(file, uuid, a)) {
                continue; // Partie à une connexion précédente, ou effacée par /qc clear
            }
            try {
                if (executer(a.command(), joueur)) {
                    faites++;
                } else {
                    garder(uuid, joueur.getName(), a);
                }
            } catch (RuntimeException e) {
                // Une commande en erreur ne doit pas faire perdre les suivantes ; elle n'est pas relancée, elle a pu agir en partie
                plugin.getLogger().warning("Commande en file en erreur pour " + joueur.getName() + " (" + a.command() + ") : " + e.getMessage());
            }
        }
        // Après l'exécution, pour que les commandes retirées le soient aussi sur le disque
        demanderEcriture();
        if (fin < commandes.size() && Bukkit.getPlayer(uuid) == joueur) {
            int total = faites;
            Bukkit.getGlobalRegionScheduler().runDelayed(plugin, t -> jouer(joueur, commandes, fin, total), 1);
            return;
        }
        if (faites > 0) {
            envoyer(joueur, "file-attente.commands-executed-on-join", "%count%", String.valueOf(faites));
        }
        plugin.getLogger().info(joueur.getName() + " : " + faites + " commande(s) en attente exécutée(s) sur " + commandes.size() + ".");
    }

    /**
     * Retire une commande de la file d'un joueur, sous le même verrou que l'ajout ; faux si elle n'y est plus. Celle-là et pas
     * une pareille : deux votes dans la même milliseconde se ressemblent en tout, et après deux connexions rapprochées la
     * seconde partirait à la place de la première, avant son tour.
     */
    static boolean retirer(Map<UUID, List<Attente>> file, UUID uuid, Attente attente) {
        boolean[] retiree = new boolean[1];
        file.computeIfPresent(uuid, (k, commandes) -> {
            retiree[0] = commandes.removeIf(a -> a == attente);
            return commandes.isEmpty() ? null : commandes;
        });
        return retiree[0];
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
        Vise vise = viser(args[1]);
        Demande demande = new Demande(sender, args[1], vise.nom(), vise.uuid(), String.join(" ", Arrays.copyOfRange(args, 2, args.length)));
        if (vise.dejaVenu()) {
            demandes.ajouter(demande);
            return;
        }
        // hasPlayedBefore lit et décompresse tout le fichier du joueur : hors du fil principal
        Consumer<Boolean> reponse = demandes.attendre(demande);
        Bukkit.getAsyncScheduler().runNow(plugin, t -> {
            boolean dejaVenu = false;
            try {
                dejaVenu = Bukkit.getOfflinePlayer(vise.uuid()).hasPlayedBefore();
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
            if (!executer(d.commande(), enLigne)) {
                garder(enLigne.getUniqueId(), enLigne.getName(), new Attente(d.commande(), System.currentTimeMillis()));
                envoyerResultat(d.sender(), "file-attente.command-queued", "%player%", enLigne.getName(), "%command%", d.commande());
                return;
            }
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
            Vise vise = viser(args[1]);
            List<Attente> copie = List.copyOf(file.getOrDefault(vise.uuid(), List.of()));
            if (copie.isEmpty()) {
                envoyer(sender, "file-attente.list-player-none", "%player%", vise.nom());
                return;
            }
            envoyer(sender, "file-attente.list-player-header", "%player%", vise.nom(), "%count%", String.valueOf(copie.size()));
            int montrees = Math.min(max, copie.size());
            for (Attente a : copie.subList(0, montrees)) {
                envoyer(sender, "file-attente.list-command", "%command%", a.command(), "%age%", age(maintenant - a.queuedAt()));
            }
            if (copie.size() > montrees) {
                envoyer(sender, "file-attente.list-more", "%more%", String.valueOf(copie.size() - montrees));
            }
            return;
        }
        // Les pseudos se lisent dans les fichiers des joueurs : hors du fil principal
        Bukkit.getAsyncScheduler().runNow(plugin, t -> listerTout(sender, maintenant, max));
    }

    private void listerTout(CommandSender sender, long maintenant, int max) {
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
            envoyer(sender, "file-attente.list-player", "%player%", nomLu(entree.getKey()),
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
        Vise vise = viser(args[1]);
        List<Attente> retirees = file.remove(vise.uuid());
        if (retirees == null || retirees.isEmpty()) {
            envoyer(sender, "file-attente.list-player-none", "%player%", vise.nom());
            return;
        }
        plugin.getLogger().info(sender.getName() + " a retiré " + retirees.size() + " commande(s) en file de " + vise.nom());
        demanderEcriture();
        envoyer(sender, "file-attente.clear-done", "%player%", vise.nom(), "%count%", String.valueOf(retirees.size()));
    }

    /** Pseudo d'un joueur d'après son UUID, lu au besoin dans son fichier (hors du fil principal), sinon l'UUID. */
    private static String nomLu(UUID uuid) {
        String nom = Bukkit.getOfflinePlayer(uuid).getName();
        return nom != null ? nom : uuid.toString();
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
