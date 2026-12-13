<div align="center">

<img src="assets/logo.png" alt="SkyHand" width="140">

# SHCommands

*Commandes utilitaires : messages colorés (/sm, /sbc), titres et barres d'action (/st, /sbt, /sa, /sba) avec titre d'accueil et rappels, sons et palette de sons (/ps), commande lancée pour tous les joueurs (/giveall), masquer les autres joueurs (/hide).*

<img src="https://img.shields.io/badge/Paper-26.3-f2a900?style=for-the-badge" alt="Paper 26.3"> <img src="https://img.shields.io/badge/Java-25-e76f00?style=for-the-badge" alt="Java 25"> <img src="https://img.shields.io/badge/SkyHand-Opale%20%C2%B7%20Lobby-3aa655?style=for-the-badge" alt="SkyHand Opale · Lobby">

</div>

---

## Présentation

Commandes utilitaires : messages colorés (/sm, /sbc), titres et barres d'action (/st, /sbt, /sa, /sba) avec titre d'accueil et rappels, sons et palette de sons (/ps), commande lancée pour tous les joueurs (/giveall), masquer les autres joueurs (/hide).

`/sm` envoie un message coloré à un joueur, `/sbc` le même à tout le serveur, `/st` et `/sbt` un titre avec son sous-titre, `/sa` et `/sba` un texte en barre d'action, `/ps` lui joue un son ou une catégorie de la palette de sons, `/giveall` lance une commande pour tous les joueurs connectés, `/hide` masque les autres joueurs à celui qui le tape (et les lui montre de nouveau quand il le retape ; son choix suit le joueur d'une connexion à l'autre). Le plugin peut aussi montrer un titre et une barre d'action à chaque joueur qui se connecte, et faire défiler des lignes en barre d'action à intervalle régulier.

Utilisé sur : **Opale · Lobby**.

### Titres et barres d'action

`/st [options] <joueur> <titre>[\n<sous-titre>]` envoie un titre à un joueur, `/sbt [options] <titre>[\n<sous-titre>]` à tous les joueurs du serveur. Un retour à la ligne (`\n` tapé, vrai retour à la ligne d'un texte YAML entre guillemets, ou `%nl%`) sépare le titre du sous-titre. Sans rien après lui, seul le titre est montré ; un titre vide devant un sous-titre ne montre que le sous-titre.

Les options se tapent avant le joueur ou le texte : `-fadein=N`, `-stay=N` et `-fadeout=N` règlent en ticks l'apparition, la durée et la disparition de ce titre. Sans option, ce sont les valeurs de la section `titres` de `config.yml` (20, 20, 20). Toute autre option (`-silent`...) est acceptée et ignorée.

`/sa <joueur> <texte>` envoie un texte en barre d'action à un joueur, `/sba <texte>` à tous les joueurs du serveur.

Les textes prennent les codes `&` et `&#rrggbb`, rien n'y est cliquable. Les placeholders PlaceholderAPI sont résolus pour chaque joueur qui reçoit le texte, et un texte vide une fois résolu n'envoie rien. Quand la console lance la commande (menus, récompenses, tâches planifiées), rien n'est affiché en retour ; un joueur qui la tape reçoit une ligne de confirmation.

### Titre et barre d'accueil

La section `accueil` de `config.yml` montre un titre (avec sous-titre) et une barre d'action à chaque joueur qui se connecte, au bout de `delai` ticks. Un joueur parti avant ne reçoit rien. Un joueur qui n'est jamais venu sur ce serveur reçoit les textes de `premiere-connexion` à la place, sauf s'ils sont vides.

### Rappels

La section `rappels` envoie, toutes les `intervalle` secondes, la ligne suivante de `lignes` en barre d'action à tous les joueurs du serveur, dans l'ordre puis de nouveau depuis la première. `/shcommands reload` relance le cycle depuis la première ligne.

### /giveall

`/giveall give %player% diamond 1` lance `give <pseudo> diamond 1` depuis la console pour chaque joueur connecté. `%player%` devient son pseudo et `%me%` celui du staff. Réservé aux joueurs : la console est refusée. Sans commande, une ligne d'usage s'affiche.

## Dépendances

- Optionnelles : `PlaceholderAPI` (placeholders dans les textes)

## Commandes

| Commande | Alias | Description | Permission |
|---|---|---|---|
| `/sm <joueur> <message>` | — | Envoie un message coloré à un joueur (codes `&` et `&#rrggbb`, `\n` ou `%nl%` pour un retour à la ligne, `[/commande]` et `[adresse.fr]` cliquables) | `shcommands.use` |
| `/sbc <message>` | — | Même message pour tous les joueurs connectés, avec une copie dans la console | `shcommands.broadcast` |
| `/st [options] <joueur> <titre>[\n<sous-titre>]` | — | Envoie un titre et un sous-titre à un joueur (options `-fadein=`, `-stay=`, `-fadeout=` en ticks) | `shcommands.use` |
| `/sbt [options] <titre>[\n<sous-titre>]` | — | Même titre pour tous les joueurs de ce serveur | `shcommands.broadcast` |
| `/sa <joueur> <texte>` | — | Envoie un texte en barre d'action à un joueur | `shcommands.use` |
| `/sba <texte>` | — | Même texte pour tous les joueurs de ce serveur | `shcommands.broadcast` |
| `/ps <joueur> <son ou catégorie> [volume] [pitch]` | — | Joue un son, ou le son d'une catégorie de la section `sons` de `config.yml`, pour un joueur | `shcommands.use` |
| `/giveall <commande>` | — | Lance la commande pour chaque joueur connecté | `shcommands.giveall.command` |
| `/hide` | — | Masque les autres joueurs à celui qui la tape, ou les lui montre de nouveau (section `visibilite`, éteinte par défaut) | `shcommands.hide` |
| `/shcommands reload` | — | Relit `config.yml` et `messages.yml`. Si l'un des deux est invalide, rien n'est remplacé. | `shcommands.admin.reload` |

## Permissions

| Permission | Description | Par défaut |
|---|---|---|
| `shcommands.use` | Permet d'utiliser /sm, /st, /sa et /ps | `op` |
| `shcommands.broadcast` | Permet d'utiliser /sbc, /sbt et /sba | `op` |
| `shcommands.hide` | `/hide` | tous |
| `shcommands.admin` | Toutes les sous-commandes de /shcommands | `op` |
| `shcommands.admin.reload` | `/shcommands reload` | `op` |
| `shcommands.giveall` | `/giveall` | `op` |
| `shcommands.giveall.command` | `/giveall <commande>` : lance la commande pour chaque joueur connecté | `op` |

## Configuration

Fichiers par défaut, avec des valeurs d'exemple. Cliquez sur un fichier pour l'ouvrir :

<pre>
plugins/SHCommands/
├── <a href="src/main/resources/config.yml">config.yml</a>
└── <a href="src/main/resources/messages.yml">messages.yml</a>
</pre>

| Section de `config.yml` | Rôle |
|---|---|
| `titres` | Durées par défaut, en ticks, de `/st` et `/sbt` : `apparition`, `duree`, `disparition` |
| `accueil.titre` | `actif`, `titre`, `sous-titre`, `premiere-connexion` (`titre`, `sous-titre`), `delai`, `apparition`, `duree`, `disparition` |
| `accueil.barre` | `actif`, `texte`, `premiere-connexion`, `delai` |
| `rappels` | `actif`, `intervalle` (secondes), `lignes` (liste de textes) |
| `visibilite` | `/hide` : `actif` (éteint par défaut), `cecite` (ticks), `son-masque`, `son-affiche` |
| `sons` | Palette de sons jouée par `/ps <joueur> <catégorie>` |

`titres`, `accueil`, `rappels`, `visibilite` et `sons` se relisent avec `/shcommands reload`.

## Compilation

Java 25 et Maven :

```bash
mvn clean package
```

Le jar est généré dans `target/`.

---

<div align="center">

<sub>Développé par <b>Cry_Legende</b> pour le serveur <b>SkyHand</b> · Tous droits réservés</sub>

</div>
