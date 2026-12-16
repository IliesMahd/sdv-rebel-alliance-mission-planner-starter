# TP Jour 1 · Rebel Alliance Mission Planner : préparer une mission

## Contexte

L'Alliance rebelle a besoin d'un outil pour **préparer ses missions**. Une mission envoie un équipage, à bord d'un vaisseau, vers une planète. Les données de référence (vaisseaux, planètes, personnages) viennent de [SWAPI](https://swapi.dev), l'API publique de Star Wars.

Pendant trois jours, vous construisez cette application, un jour après l'autre :

| Jour | L'application sait… |
|---|---|
| **1** | créer des missions **valides**, en mémoire |
| 2 | exposer ses données au travers d'une API REST |
| 3 | conserver ses missions dans un fichier, et lire les vaisseaux depuis SWAPI |

**Objectif du jour :** le cœur métier. Une application Spring Boot qui démarre, et qui sait créer, contrôler et retrouver des missions. Pas encore de réseau, pas encore de HTTP.

> Travail en binôme ou individuel. Dépôt Git obligatoire, commits réguliers.

### Comment est organisé chaque TP

- **🎯 Socle** : ce qu'il faut avoir fini dans la journée. Le socle de demain ne s'appuie **que** sur le socle d'aujourd'hui.
- **⭐ Bonus** : dans le prolongement direct, si le socle est terminé.
- **⭐⭐ Pour aller plus loin** : pour approfondir.

Un bonus non fait ne vous bloquera **jamais** le lendemain.

---

## Le starter

Partez du projet **starter** fourni (Spring Boot 4, Maven, Java 21). Il contient déjà le **catalogue écrit en dur** : vaisseaux, planètes et personnages, chacun derrière un contrat (une interface) et une implémentation en mémoire. Voir son `README.md`.

> Les noms des classes, attributs et méthodes du starter **ne sont pas imposés** : renommez, déplacez, complétez librement. Pour tout le reste, les noms et la langue du code sont **à votre choix** : soyez cohérents.

---

## 🎯 Socle

### Ce que l'application doit savoir faire ce soir

1. **Créer une mission** : un nom, une planète cible, un vaisseau et un équipage (une liste de personnages), désignés par leurs identifiants dans le catalogue.
2. **Retrouver une mission** à partir de son identifiant, et **lister** toutes les missions.
3. **Refuser toute mission invalide** (règles ci-dessous).

Les missions sont conservées **en mémoire** : elles disparaissent au redémarrage. C'est voulu, cela changera au jour 3.

### Les règles métier

| Réf. | Règle |
|---|---|
| **R1** | La planète, le vaisseau et chaque membre de l'équipage doivent **exister** dans le catalogue. |
| **R2** | L'équipage ne peut pas dépasser la **capacité** du vaisseau : **un pilote + ses passagers**. |
| **R3** | Un vaisseau ne peut pas être engagé sur **deux missions** à la fois. |

> ⚠️ **Capacité de passagers = places hors pilote.** Un équipage compte toujours **un pilote**, qui ne prend pas de place passager. Un vaisseau de capacité *N* accepte donc un équipage de **N + 1** personnes au plus : 7 pour le Millennium Falcon, **1** pour le X-wing (le pilote seul).

> 💡 Au jour 2, une mission pourra être **terminée** : son vaisseau redeviendra disponible. Pour aujourd'hui, une mission créée engage son vaisseau pour de bon.

### Les erreurs

Chaque règle violée se traduit par **sa propre exception métier**, et toutes partagent un **ancêtre commun** propre à votre application : **trois exceptions** au minimum (élément introuvable, équipage trop nombreux, vaisseau déjà engagé).

Pourquoi distinctes ? Demain, l'API devra répondre un code HTTP **différent** pour chacune. Avec une seule exception pour tout, impossible de les distinguer.

Le message doit permettre de comprendre le problème sans lire le code (quel vaisseau, quelle valeur).

### Contraintes

- Le code est organisé **en couches** : les règles métier ne dépendent ni de Spring, ni de la façon dont les données sont stockées.
- Le **stockage des missions** est accessible derrière un **contrat**, comme le catalogue : au jour 3, on le remplacera sans modifier les règles.
- Les règles métier sont testées par des **tests unitaires qui ne démarrent pas Spring**.

### Critères d'acceptation

- [ ] `mvn clean test` est vert, et l'application démarre sans erreur.
- [ ] Une mission valide peut être créée, retrouvée par son identifiant, et apparaît dans la liste.
- [ ] **R1** : un élément inexistant dans le catalogue est refusé (au moins un test).
- [ ] **R2** : les **cas limites** sont testés : équipage de capacité + 1 (accepté), capacité + 2 (refusé).
- [ ] **R3** : deux missions sur le même vaisseau, la seconde est refusée.
- [ ] Chaque test de refus vérifie **l'exception attendue**.
- [ ] Le dépôt contient un `.gitignore` propre (pas de `target/`, pas de fichiers d'IDE).

### Questions de conception

Répondez dans un fichier `NOTES.md` à la racine du dépôt (3 à 6 lignes par question).

1. Où vit chaque règle ? R2 ne concerne qu'une mission ; R3 dépend de **toutes** les missions. Cela change-t-il l'endroit où on la vérifie ?
2. Qui génère l'identifiant d'une mission, et pourquoi à cet endroit ?

---

## ⭐ Bonus

- **Une mission toujours valide** : un nom non vide, un équipage non vide. Une mission invalide ne doit pas pouvoir être construite.
- **Un test de scénario** qui se lit comme une histoire : créer des missions valides, voir des missions invalides refusées (et pourquoi), retrouver et lister les missions.
- **Vérifier le câblage Spring** : rejouer ce scénario dans un test annoté `@SpringBootTest`. Cette fois, c'est Spring qui crée les objets et les relie : le test prouve que l'application est correctement **câblée**, pas seulement que vos classes fonctionnent isolément.
- `NOTES.md` : une mission doit-elle stocker les noms (du vaisseau, de la planète…) ou seulement les identifiants ? Pourquoi ?

---

## ⭐⭐ Pour aller plus loin

### Les pilotes (R4)

| Réf. | Règle |
|---|---|
| **R4** | L'équipage doit compter **au moins un pilote** du vaisseau choisi. |

| Vaisseau | Pilotes (ids de personnages) |
|---|---|
| 10 · Millennium Falcon | 13, 14, 25, 31 |
| 12 · X-wing | 1, 9, 18, 19 |
| 17 · Rebel transport | *aucun* |
| 9 · Death Star | *aucun* |

- R4 a sa propre exception métier et au moins un test qui la viole.
- Dans `NOTES.md` : un vaisseau doit-il connaître ses pilotes sous forme d'identifiants, ou d'objets personnage complets ?

### Autres pistes

- Un équipage peut-il contenir deux fois le même personnage ? Décidez, testez.
- Lister les missions **d'un vaisseau** ou **vers une planète** donnée.
- Lister les vaisseaux **disponibles** (engagés sur aucune mission).
