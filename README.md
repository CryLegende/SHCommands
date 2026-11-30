<div align="center">

<img src="assets/logo.png" alt="SkyHand" width="140">

# SHCommands

*Commandes utilitaires : messages colorés (/sm, /sbc), sons et palette de sons (/ps), give du staff et commande pour tous les joueurs (/giveall).*

<img src="https://img.shields.io/badge/Paper-26.3-f2a900?style=for-the-badge" alt="Paper 26.3"> <img src="https://img.shields.io/badge/Java-25-e76f00?style=for-the-badge" alt="Java 25"> <img src="https://img.shields.io/badge/SkyHand-Opale-3aa655?style=for-the-badge" alt="SkyHand Opale">

</div>

---

## Présentation

Commandes utilitaires : messages colorés (/sm, /sbc), sons et palette de sons (/ps), give du staff et commande pour tous les joueurs (/giveall).

`/sm` envoie un message coloré à un joueur, `/sbc` le même à tout le serveur, `/ps` lui joue un son ou une catégorie de la palette de sons, `/giveall` donne des items depuis un menu ou lance une commande pour tous les joueurs connectés.

Utilisé sur : **Opale**.

### /giveall

- **Sans argument** : un menu où le staff se donne des items (clés de box, chèques, spawners...). Il clique un item, répond dans le chat à chaque paramètre demandé (quantité, type...), donne une raison, et la commande de l'item part de la console. Chaque give est écrit dans `plugins/SHCommands/logs/<jj-mm-aaaa>.log`. Les items, leurs paramètres et leurs limites se règlent dans `giveall.yml`.
- **Avec une commande** : `/giveall give %player% diamond 1` lance `give <pseudo> diamond 1` depuis la console pour chaque joueur connecté. `%player%` devient son pseudo et `%me%` celui du staff. Réservé aux joueurs : la console est refusée.
- **`/giveall reload`** relit `giveall.yml` et `messages.yml` (permission `shcommands.admin.reload`).

### Mode réseau

Avec **SHNetwork** (facultatif), un joueur connecté sur un autre serveur du réseau reçoit le message, le son ou la commande de `/giveall` là où il se trouve : la commande est exécutée par la console de son serveur, une seule fois, et les placeholders du message sont résolus pour lui. Pour `/giveall <commande>`, les joueurs de ce serveur la reçoivent d'ici, ceux des autres serveurs par `runFor` de SHNetwork (attendue jusqu'à ce que le joueur soit prêt, gardée jusqu'à sa prochaine connexion s'il est en transit). Le menu reste local : le staff se donne les items sur le serveur où il se trouve. Sans SHNetwork, ou avec `reseau.actif: false`, seuls les joueurs du serveur sont atteints.

## Dépendances

- Optionnelles : `SHNetwork` (mode réseau)

## Commandes

| Commande | Alias | Description | Permission |
|---|---|---|---|
| `/sm <joueur> <message>` | — | Envoie un message coloré à un joueur (codes `&` et `&#rrggbb`, `\n` ou `%nl%` pour un retour à la ligne, `[/commande]` et `[adresse.fr]` cliquables) | `shcommands.use` |
| `/sbc <message>` | — | Même message pour tous les joueurs connectés, avec une copie dans la console | `shcommands.broadcast` |
| `/ps <joueur> <son ou catégorie> [volume] [pitch]` | — | Joue un son, ou le son d'une catégorie de la section `sons` de `config.yml`, pour un joueur | `shcommands.use` |
| `/giveall` | `/giveall` | Menu de give du staff, ou commande lancée pour chaque joueur connecté | `shcommands.giveall.menu` |
| `/shcommands reload` | — | Relit `config.yml`, `messages.yml` et `giveall.yml`. Si l'un des trois est invalide, rien n'est remplacé. | `shcommands.admin.reload` |

## Permissions

| Permission | Description | Par défaut |
|---|---|---|
| `shcommands.use` | Permet d'utiliser /sm et /ps | `op` |
| `shcommands.broadcast` | Permet d'utiliser /sbc | `op` |
| `shcommands.admin` | Toutes les sous-commandes de /shcommands | `op` |
| `shcommands.admin.reload` | `/shcommands reload` | `op` |
| `shcommands.giveall` | Menu et commande de `/giveall` | `op` |
| `shcommands.giveall.menu` | Ouvre le menu de `/giveall` ; exigée pour utiliser `/giveall` | `op` |
| `shcommands.giveall.command` | `/giveall <commande>` : lance la commande pour chaque joueur connecté | `op` |

## Configuration

Fichiers par défaut, avec des valeurs d'exemple. Cliquez sur un fichier pour l'ouvrir :

<pre>
plugins/SHCommands/
├── <a href="src/main/resources/config.yml">config.yml</a>
├── <a href="src/main/resources/giveall.yml">giveall.yml</a>
├── <a href="src/main/resources/messages.yml">messages.yml</a>
└── logs/
    └── jj-mm-aaaa.log
</pre>

`giveall.yml` est créé au premier démarrage s'il manque : réglages du menu (`menu.title`, `menu.time-limit`, `menu.cancel-word`, `menu.logs`) et items (`items.<id>` : nom, icône, commande, paramètres). Son en-tête décrit chaque champ.

La clé `reseau.actif` (par défaut `true`) active l'envoi vers les autres serveurs quand SHNetwork est présent. Elle se lit au démarrage.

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
