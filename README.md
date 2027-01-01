<div align="center">

<img src="assets/logo.png" alt="SkyHand" width="140">

# SHCommands

*Commandes du quotidien (/ec, /craft, /heal, /repair, /condense…), kits, commandes d'équipe, messages colorés (/sm, /sbc), titres et barres d'action (/st, /sbt, /sa, /sba) avec titre d'accueil et rappels, sons (/ps), commande lancée pour tous (/giveall), masquer les joueurs (/hide), commandes à condition (/ccmd), toasts (/shtoast), annonces automatiques (/msa), commandes personnalisées, tirages au sort de commandes (/rc) et commandes en attente des joueurs hors ligne (/qc).*

<img src="https://img.shields.io/badge/Paper-26.4-f2a900?style=for-the-badge" alt="Paper 26.4"> <img src="https://img.shields.io/badge/Java-25-e76f00?style=for-the-badge" alt="Java 25"> <img src="https://img.shields.io/badge/SkyHand-Opale%20%C2%B7%20Lobby-3aa655?style=for-the-badge" alt="SkyHand Opale · Lobby">

</div>

---

## Présentation

Les commandes du quotidien des joueurs et de l'équipe, les kits, le message d'accueil du chat, et des outils pour les menus et les récompenses : messages colorés (/sm, /sbc), titres et barres d'action (/st, /sbt, /sa, /sba) avec titre d'accueil et rappels, sons (/ps), commande lancée pour tous (/giveall), masquer les joueurs (/hide), commandes à condition (/ccmd), toasts (/shtoast), annonces automatiques (/msa), commandes personnalisées, tirages au sort de commandes (/rc) et commandes en attente des joueurs hors ligne (/qc).

`/sm` envoie un message coloré à un joueur, `/sbc` le même à tout le serveur, `/st` et `/sbt` un titre avec son sous-titre, `/sa` et `/sba` un texte en barre d'action, `/ps` lui joue un son ou une catégorie de la palette de sons, `/giveall` lance une commande pour tous les joueurs connectés, `/hide` masque les autres joueurs à celui qui le tape (et les lui montre de nouveau quand il le retape ; son choix suit le joueur d'une connexion à l'autre). Le plugin peut aussi montrer un titre et une barre d'action à chaque joueur qui se connecte, et faire défiler des lignes en barre d'action à intervalle régulier. Six modules ont chacun leur fichier : `/ccmd` lance une commande seulement si une condition est vraie, `/shtoast` envoie une notification de type progrès, `/shmessageannouncer` (alias `/msa`) diffuse des annonces automatiques, `/shcustomscommands` gère des commandes qui affichent un texte, `/rc` tire au sort un lot de commandes dans une liste, `/shqueuecommands` (alias `/qc`) garde les commandes destinées aux joueurs hors ligne.

Utilisé sur : **Opale · Lobby**.

### Commandes du quotidien (`pratiques.yml`)

`/ec` (`/enderchest`), `/craft`, `/anvil`, `/stonecutter`, `/grindstone`, `/trash` (`/disposal`), `/condense` (un objet, `hand`, `inventory` ou rien), `/feed` et `/heal` (un délai commun), `/repair` (`hand` ou `all`), `/speed`, `/hat`, `/ptime`, `/pweather`, `/ext`. Chacune a son droit `shcommands.<commande>` ; `.others` pour agir sur un autre joueur. Un mot d'argument mal tapé est compris quand une seule réponse est proche. `pratiques.yml` règle le délai des soins, la vitesse maximale, la réparation des objets enchantés, le chapeau au clic, l'attente sans combat à la connexion et des noms courts d'objets.

### Commandes d'équipe

`/invsee <joueur>` et `/ec <joueur>` : avec les droits d'inventaire de SHMod, ils ouvrent sa vue ; sinon une copie en lecture seule, où rien ne se déplace. `/gamemode` et ses formes (`gmc`, `gms`, `gmsp`, `sp`…), `/give` et `/item` (`/i`), `/seen`, `/time` (`/day`, `/night`), `/shcommands kick <joueur> <message>` pour les menus, `/broadcast` et `/bc` (les mêmes que `/sbc`).

### Kits (`kits.yml`)

`/kit` liste les kits du joueur, ceux en attente barrés avec le temps restant ; `/kit <nom>` en prend un, `/kit <nom> <joueur>` le donne (`shcommands.kit.others`, console et menus : sans droit ni délai). Un kit demande `shcommands.kits.<nom>`. Son contenu est une liste de lignes : un objet écrit comme dans `/give`, une commande de console (`/… {player}`), ou `@…`, un objet exact enregistré en jeu. Inventaire plein : ce qui ne tient pas est mis de côté pour le joueur, rien ne tombe au sol pour les autres. Le délai court de la prise et suit le joueur.

En jeu (`shcommands.admin.kits`), sous `/shcommands kit` : `save <nom> [délai]` (son inventaire devient le contenu), `delay <nom> <durée>` (`7j`, `12h`, `1j12h`, `90`, `0`, `once`), `command add <nom> <commande>`, `command clear <nom>`, `delete <nom>`, `show <nom>`, `reset <nom> <joueur>`, `give <nom> <joueur>`.

Placeholders : `%shcommands_kit_dispo_<nom>%` (`yes` ou `no`) et `%shcommands_kit_temps_<nom>%` (le temps qui reste, vide s'il est libre).

### Accueil du chat, panneaux, serveur plein

La section `accueil.message` de `config.yml` envoie le fichier `motd.txt` à la connexion (droit `shcommands.motd`, donné à tous), sauf au joueur qui revient d'un redémarrage. Les codes `&` sur les panneaux demandent `shcommands.signs.color`, `.format`, `.magic` ou `.rgb`. `shcommands.joinfullserver` laisse entrer quand le serveur est plein. Personne ne peut frapper un joueur pendant les 5 secondes qui suivent sa connexion. `shcommands.keepinv` et `shcommands.keepxp` gardent l'inventaire ou les niveaux à la mort.

### Titres et barres d'action

`/st [options] <joueur> <titre>[\n<sous-titre>]` envoie un titre à un joueur, `/sbt [options] <titre>[\n<sous-titre>]` à tous les joueurs du serveur. Un retour à la ligne (`\n` tapé, vrai retour à la ligne d'un texte YAML entre guillemets, ou `%nl%`) sépare le titre du sous-titre. Sans rien après lui, seul le titre est montré ; un titre vide devant un sous-titre ne montre que le sous-titre.

Les options se tapent avant le joueur ou le texte : `-fadein=N`, `-stay=N` et `-fadeout=N` règlent en ticks l'apparition, la durée et la disparition de ce titre. Sans option, ce sont les valeurs de la section `titres` de `config.yml` (20, 20, 20). Toute autre option (`-silent`...) est acceptée et ignorée.

`/sa <joueur> <texte>` envoie un texte en barre d'action à un joueur, `/sba <texte>` à tous les joueurs du serveur.

Les textes prennent les codes `&` et `&#rrggbb`, rien n'y est cliquable. Les placeholders PlaceholderAPI sont résolus pour chaque joueur qui reçoit le texte, et un texte vide une fois résolu n'envoie rien. Quand la console lance la commande (menus, récompenses, tâches planifiées), rien n'est affiché en retour ; un joueur qui la tape reçoit une ligne de confirmation.

### Titre et barre d'accueil

La section `accueil` de `config.yml` montre un titre (avec sous-titre) et une barre d'action à chaque joueur qui se connecte, au bout de `delai` ticks. Un joueur parti avant ne reçoit rien. Celui qui était là quand le serveur a redémarré ne les revoit pas en revenant (`apres-redemarrage`). Un joueur qui n'est jamais venu sur ce serveur reçoit les textes de `premiere-connexion` à la place, sauf s'ils sont vides.

### Rappels

La section `rappels` envoie, toutes les `intervalle` secondes, la ligne suivante de `lignes` en barre d'action à tous les joueurs du serveur, dans l'ordre puis de nouveau depuis la première. `/shcommands reload` relance le cycle depuis la première ligne.

### /giveall

`/giveall give %player% diamond 1` lance `give <pseudo> diamond 1` depuis la console pour chaque joueur connecté. `%player%` devient son pseudo et `%me%` celui du staff. Réservé aux joueurs : la console est refusée. Sans commande, une ligne d'usage s'affiche.

### Commandes à condition (`conditions.yml`)

`/ccmd <joueur> if|unless <condition> do <commande>` lance la commande seulement si la condition est vraie (`unless` : si elle est fausse). Une condition ne contient pas d'espace : elle compare des nombres avec `>`, `=` et `<`, les relie avec `&`, `|` et `!`, et se groupe avec des parenthèses. Les valeurs écrites entre tirets sont remplacées par un nombre : `-ping-`, `-tps-`, `-time_online-`, `-uptime-`, `-player_count-`, `-perm:<permission>-`, `-perm_count:<permission>-`, `-chance:<pourcentage>%-` et `-cooldown:<clé>-` (le temps écoulé depuis `/ccmd cooldown <clé>`). Plusieurs commandes se suivent avec `/<ticks>/` devant chacune (après une espace) pour les décaler. Une condition incomplète (`5=`, un placeholder qui rend un texte vide) est refusée, jamais prise pour vraie. La commande est lancée par celui qui tape `/ccmd` (la console, depuis une récompense).

```
/ccmd Cry if -perm:vip-=0 do give Cry diamond 1
/ccmd Cry unless -ping->200 do /0/ msg Cry Bonjour /40/ msg Cry Deux secondes plus tard
```

### Toasts (`toasts.yml`)

`/shtoast <item> <TASK|GOAL|CHALLENGE> <joueur|global> <message>` envoie la notification de type progrès qui s'affiche en haut à droite de l'écran, avec l'icône de l'item, à un joueur ou à tous les joueurs du serveur. Il passe par PacketEvents ; sans lui, le module reste éteint.

### Annonces automatiques (`annonces.yml`)

Du texte MiniMessage (les codes `&` sont admis) envoyé à tous les joueurs à intervalle régulier, avec un son et les placeholders de PlaceholderAPI évalués pour chaque joueur. La rotation est la liste `interval_announcement_list` ; aucune annonce n'est envoyée à un serveur vide. `/shmessageannouncer start|stop|reload|list|announce|send` pilote le tout, depuis le jeu comme depuis la console. Les clés du fichier gardent leur nom : les fiches d'évènement posent et retirent des annonces par leur chemin. La valeur d'un placeholder n'apporte que des couleurs : un pseudo ou un nom d'île ne peut pas rendre l'annonce cliquable (même règle pour `[/commande]` et `[adresse.fr]` dans `/sm` et `/sbc`).

Une annonce peut avoir une **condition d'envoi** (section `conditions`, même écriture que `/ccmd`) : elle ne part alors qu'aux joueurs pour qui la condition est vraie, évaluée pour chacun à chaque envoi. Exemple : `300votes: "%shvotesreward_votes_monthly%<300 & -perm:group.vip+-=0"` ne parle du grade VIP+ qu'aux joueurs sous 300 votes ce mois-ci qui ne l'ont pas déjà. Une condition illisible n'envoie l'annonce à personne et le dit une fois en console ; `/msa send` ne regarde pas la condition. Dans `-perm:<permission>-`, une permission peut contenir un `+` (`group.vip+`).

### Commandes personnalisées (`commandes.yml`)

Chaque entrée de `commands-list` est une commande qui affiche un texte (lignes colorées, placeholders, liens cliquables, info-bulles) et prend la place d'une commande du serveur qui porterait le même nom. `/shcustomscommands list` (ou `/shcommands list`) montre les commandes chargées et celles qu'un autre plugin a reprises.

### Tirages au sort (`tirages.yml`)

Une liste contient des lots ; chaque lot a un `poids` et des `commandes`. `/rc <liste> [joueur]` choisit un lot selon son poids (chance = poids divisé par la somme des poids de la liste) et lance toutes ses commandes depuis la console, dans le fil de celui qui l'appelle : les plugins qui lancent `/rc` (boîtes, lucky blocks, PNJ, quêtes, bons, menus) regardent ce que le joueur a reçu juste après. `{joueur}` est remplacé par le joueur donné ; un poids de 0 met un lot de côté. `/rc info [liste]` montre les listes, ou les lots d'une liste avec leur chance. Une commande refusée ou en erreur est signalée à celui qui a lancé le tirage (la console pour les plugins). Les noms de listes ne tiennent pas compte des majuscules ; `info` et `reload` sont réservés.

```yaml
listes:
  exemple:
    - poids: 3
      commandes:
        - "give {joueur} diamond 1"
    - poids: 1
      commandes:
        - "give {joueur} emerald 2"
```

### Commandes en attente (`file-attente.yml`)

`/qc queue <joueur> <commande...>` exécute la commande tout de suite si le joueur est en ligne, sinon la garde dans `donnees/file-attente.yml` : elle part de la console `execution-delay-ticks` ticks après sa prochaine connexion (`%player%` et `%uuid%` y sont remplacés). Les commandes qui attendent depuis plus de `purge-after-days` jours sont supprimées, au démarrage, toutes les heures et à `/qc reload`. `/qc list [joueur]` montre le total et les files les plus longues, ou les commandes d'un joueur ; `/qc clear <joueur>` les retire. Les joueurs Java sont reconnus par leur UUID hors ligne, les joueurs Bedrock par celui de Floodgate (dans le cache des pseudos du serveur, un mois après leur dernière connexion) ; un pseudo que le serveur n'a pas en mémoire est vérifié hors du fil principal (déjà venu, ou refusé avec un message), et les demandes sont traitées dans l'ordre où elles arrivent. Une commande qu'aucun plugin ne connaît (plugin arrêté) est signalée dans la console et reste en file pour la connexion suivante. Le fichier est réécrit hors du fil principal, par regroupement des demandes proches ; s'il est illisible au démarrage, il est mis de côté dans `donnees/` au lieu d'être écrasé.

## Dépendances

- Optionnelles : `PlaceholderAPI` (placeholders dans les textes et ceux des kits), `packetevents` (toasts), `LuckPerms` (serveur plein et `/seen` d'un absent), `SHMod` (`/invsee` et `/ec` d'un autre avec le droit de modifier)

## Commandes

| Commande | Alias | Description | Permission |
|---|---|---|---|
| `/enderchest [joueur]` | `/ec`, `/echest`, `/eec` | Son coffre de l'End, ou celui d'un autre | `shcommands.enderchest`, `.others` |
| `/craft`, `/anvil`, `/stonecutter`, `/grindstone` | `/workbench` | Ouvre l'établi demandé | `shcommands.<commande>` |
| `/trash` | `/disposal` | Une poubelle | `shcommands.trash` |
| `/condense [objet\|hand\|inventory\|all]` | `/compact`, `/blocks`, `/toblocks` | Compacte les objets en blocs (SHTweaks ajoute `allpages`) | `shcommands.condense` |
| `/feed [joueur]`, `/heal [joueur]` | `/eat`, `/efeed` | Rassasie, soigne | `shcommands.feed`, `shcommands.heal`, `.others` |
| `/repair [hand\|all]` | `/fix` | Répare | `shcommands.repair`, `.all` |
| `/speed [fly\|walk] <1-10> [joueur]` | `/flyspeed`, `/walkspeed` | Vitesse de vol ou de marche | `shcommands.speed`, `.fly`, `.walk` |
| `/hat [remove]` | — | Porte l'objet en main sur la tête | `shcommands.hat` |
| `/ptime`, `/pweather` | — | L'heure et la météo que voit un joueur | `shcommands.ptime`, `shcommands.pweather` |
| `/ext [joueur]` | `/eext` | Éteint le feu | `shcommands.ext`, `.others` |
| `/kit [nom] [joueur]` | `/kits`, `/ekit`, `/ekits` | Liste, prend ou donne un kit | `shcommands.kit`, `shcommands.kits.<nom>` |
| `/invsee <joueur>` | — | L'inventaire d'un joueur | `shcommands.invsee` |
| `/gamemode <mode> [joueur]` | `/gm`, `/gmc`, `/gms`, `/gmsp`, `/sp` | Mode de jeu | `shcommands.gamemode`, `.<mode>`, `.others` |
| `/give <joueur> <objet> [n]`, `/item <objet> [n]` | `/i` | Donne un objet | `shcommands.give`, `shcommands.item` |
| `/seen <joueur>` | — | En ligne ou parti depuis quand | `shcommands.seen` |
| `/time [set\|add] <heure> [monde]` | `/day`, `/night` | Heure des mondes | `shcommands.time`, `shcommands.time.set` |
| `/shcommands kit …` | — | Crée et modifie les kits | `shcommands.admin.kits` |
| `/shcommands kick <joueur> <message>` | — | Expulse avec un message | `shcommands.kick` |
| `/sm <joueur> <message>` | — | Envoie un message coloré à un joueur (codes `&` et `&#rrggbb`, `\n` ou `%nl%` pour un retour à la ligne, `[/commande]` et `[adresse.fr]` cliquables) | `shcommands.<commande>` | Les commandes du quotidien et d'équipe : voir le tableau des commandes et `plugin.yml` | `op` |
| `shcommands.kits.<nom>` | Prendre ce kit | personne |
| `shcommands.motd` | Recevoir le message d'accueil | tous |
| `shcommands.keepinv`, `.keepxp` | Garder inventaire ou niveaux à la mort | personne |
| `shcommands.use` |
| `/sbc <message>` | `/broadcast`, `/bc` | Même message pour tous les joueurs connectés, avec une copie dans la console | `shcommands.broadcast` |
| `/st [options] <joueur> <titre>[\n<sous-titre>]` | — | Envoie un titre et un sous-titre à un joueur (options `-fadein=`, `-stay=`, `-fadeout=` en ticks) | `shcommands.use` |
| `/sbt [options] <titre>[\n<sous-titre>]` | — | Même titre pour tous les joueurs de ce serveur | `shcommands.broadcast` |
| `/sa <joueur> <texte>` | — | Envoie un texte en barre d'action à un joueur | `shcommands.use` |
| `/sba <texte>` | — | Même texte pour tous les joueurs de ce serveur | `shcommands.broadcast` |
| `/ps <joueur> <son ou catégorie> [volume] [pitch]` | — | Joue un son, ou le son d'une catégorie de la section `sons` de `config.yml`, pour un joueur | `shcommands.use` |
| `/giveall <commande>` | — | Lance la commande pour chaque joueur connecté | `shcommands.giveall.command` |
| `/hide` | — | Masque les autres joueurs à celui qui la tape, ou les lui montre de nouveau (section `visibilite`, éteinte par défaut) | `shcommands.hide` |
| `/ccmd <joueur> if\|unless <condition> do <commande>` | `/cc` (si `/clearchat` ne l'a pas pris) | Lance la commande seulement si la condition est vraie | `shcommands.conditions` |
| `/ccmd cooldown <clé>` | `/cc` | Fait repartir de zéro le temps de `-cooldown:<clé>-` | `shcommands.conditions` |
| `/shtoast <item> <TASK\|GOAL\|CHALLENGE> <joueur\|global> <message>` | — | Envoie une notification de type progrès | `shcommands.toast` |
| `/shmessageannouncer start\|stop\|list\|announce\|send` | `/msa` | Annonces automatiques : démarrer, arrêter, lister, envoyer à tous ou à un joueur | `shcommands.admin.annonces.<sous-commande>` |
| `/shmessageannouncer reload`, `/ccmd reload`, `/shtoast reload`, `/shcustomscommands reload` | — | Relit le fichier du module | `shcommands.admin.reload` |
| `/shcustomscommands list` | — | Liste les commandes personnalisées chargées | `shcommands.admin.list` |
| `/rc <liste> [joueur]` | — | Tire un lot de la liste et lance ses commandes depuis la console | `shcommands.random` |
| `/rc info [liste]` | — | Les listes, ou les lots d'une liste avec leur chance | `shcommands.admin.random` |
| `/shqueuecommands queue <joueur> <commande...>` | `/qc`, `/shqueuecommand` | Lance la commande tout de suite si le joueur est connecté, sinon la met en attente | `shcommands.queue` |
| `/shqueuecommands list [joueur]`, `clear <joueur>` | `/qc` | Commandes en attente : consulter, retirer celles d'un joueur | `shcommands.admin.queue.list`, `shcommands.admin.queue.clear` |
| `/rc reload`, `/shqueuecommands reload` | `/qc` | Relit le fichier du module | `shcommands.admin.reload` |
| `/shcommands reload` | — | Relit `config.yml`, `messages.yml` et les fichiers des modules. Si l'un d'eux est invalide, rien n'est remplacé. | `shcommands.admin.reload` |
| `/shcommands list` | — | Liste les commandes personnalisées chargées | `shcommands.admin.list` |

## Permissions

| Permission | Description | Par défaut |
|---|---|---|
| `shcommands.use` | Permet d'utiliser /sm, /st, /sa et /ps | `op` |
| `shcommands.broadcast` | Permet d'utiliser /sbc, /sbt et /sba | `op` |
| `shcommands.hide` | `/hide` | tous |
| `shcommands.conditions` | `/ccmd` (la console l'utilise toujours) | `op` |
| `shcommands.toast` | `/shtoast` (la console l'utilise toujours) | `op` |
| `shcommands.admin` | Toutes les sous-commandes d'administration | `op` |
| `shcommands.admin.reload` | `/shcommands reload` et le `reload` de chaque module | `op` |
| `shcommands.admin.list` | `/shcommands list` et `/shcustomscommands list` | `op` |
| `shcommands.random` | `/rc <liste> [joueur]` (les commandes tirées partent de la console : jamais aux joueurs) | `op` |
| `shcommands.admin.random` | `/rc info` | `op` |
| `shcommands.queue` | `/shqueuecommands queue` (la commande part de la console : jamais aux joueurs) | `op` |
| `shcommands.admin.queue` | `/shqueuecommands list` et `clear` | `op` |
| `shcommands.admin.queue.list` | `/shqueuecommands list` | `op` |
| `shcommands.admin.queue.clear` | `/shqueuecommands clear` | `op` |
| `shcommands.admin.annonces` | Toutes les sous-commandes de `/shmessageannouncer` | `op` |
| `shcommands.admin.annonces.start` | `/shmessageannouncer start` | `op` |
| `shcommands.admin.annonces.stop` | `/shmessageannouncer stop` | `op` |
| `shcommands.admin.annonces.list` | `/shmessageannouncer list` | `op` |
| `shcommands.admin.annonces.announce` | `/shmessageannouncer announce` | `op` |
| `shcommands.admin.annonces.send` | `/shmessageannouncer send` | `op` |
| `shcommands.giveall` | `/giveall` | `op` |
| `shcommands.giveall.command` | `/giveall <commande>` : lance la commande pour chaque joueur connecté | `op` |

## Configuration

Fichiers par défaut, avec des valeurs d'exemple. Cliquez sur un fichier pour l'ouvrir :

<pre>
plugins/SHCommands/
├── <a href="src/main/resources/config.yml">config.yml</a>
├── <a href="src/main/resources/messages.yml">messages.yml</a>
├── <a href="src/main/resources/conditions.yml">conditions.yml</a>
├── <a href="src/main/resources/toasts.yml">toasts.yml</a>
├── <a href="src/main/resources/annonces.yml">annonces.yml</a>
├── <a href="src/main/resources/commandes.yml">commandes.yml</a>
├── <a href="src/main/resources/tirages.yml">tirages.yml</a>
├── <a href="src/main/resources/file-attente.yml">file-attente.yml</a>
├── <a href="src/main/resources/pratiques.yml">pratiques.yml</a>
├── <a href="src/main/resources/kits.yml">kits.yml</a>
├── motd.txt
├── donnees/file-attente.yml
└── donnees/kits-repris.yml
</pre>

| Section de `config.yml` | Rôle |
|---|---|
| `titres` | Durées par défaut, en ticks, de `/st` et `/sbt` : `apparition`, `duree`, `disparition` |
| `accueil.titre` | `actif`, `titre`, `sous-titre`, `premiere-connexion` (`titre`, `sous-titre`), `delai`, `apparition`, `duree`, `disparition` |
| `accueil.barre` | `actif`, `texte`, `premiere-connexion`, `delai` |
| `rappels` | `actif`, `intervalle` (secondes), `lignes` (liste de textes) |
| `visibilite` | `/hide` : `actif` (éteint par défaut), `cecite` (ticks), `son-masque`, `son-affiche` |
| `sons` | Palette de sons jouée par `/ps <joueur> <catégorie>` |

`titres`, `accueil`, `rappels`, `visibilite` et `sons` se relisent avec `/shcommands reload`, comme les fichiers de module : chacun des six modules d'outils a `actif` pour l'allumer ou l'éteindre sur un serveur.

| Fichier | Contenu |
|---|---|
| `conditions.yml` | `actif`, `dev` (détail de ce que lit et décide `/ccmd`), `anciennes-formes` |
| `toasts.yml` | `actif` |
| `annonces.yml` | `actif`, `announcer_enabled`, `announcer_random`, `announce_interval`, `sound`, `interval_announcement_list`, `conditions`, `announcements` |
| `commandes.yml` | `actif`, `commands-list` (par commande : `settings` et `message`) |
| `tirages.yml` | `listes` (par liste : des lots avec `poids` et `commandes`) |
| `pratiques.yml` | `soins`, `vitesse`, `reparation`, `chapeau`, `combat`, `objets`, `alias-objets` |
| `kits.yml` | `kits` (par kit : `delai`, `objets`) |
| `file-attente.yml` | `execution-delay-ticks`, `purge-after-days`, `list-lines` ; la file elle-même est dans `donnees/file-attente.yml` |

## Compilation

Java 25 et Maven :

```bash
mvn clean package
```

Le pom parent et les classes communes viennent de [SHSocle](https://github.com/CryLegende/SHSocle) : `mvn install` dans son dossier avant la première compilation.

Le jar est généré dans `target/`.

---

<div align="center">

<sub>Développé par <b>Cry_Legende</b> pour le serveur <b>SkyHand</b> · Tous droits réservés</sub>

</div>
