# Notes de conception

## 1. Où vit chaque règle ?

Une règle vit au plus près des informations dont elle a besoin. Celles qui ne concernent qu'une mission sont des invariants du record `Mission` (nom et équipage non vides) : une mission invalide ne peut même pas être construite. R2 ne dépend que du vaisseau et de la taille de l'équipage : le calcul « un pilote + les passagers » est porté par `Vaisseau` (`peutEmbarquer`), et `MissionService` s'en sert pour lever `EquipageTropNombreuxException`.
R1 et R3 ont besoin d'informations extérieures à la mission : le catalogue pour R1, **toutes** les missions pour R3. Une mission seule ne peut pas savoir si une autre utilise déjà son vaisseau. Ces règles vivent donc dans `MissionService`, le seul à accéder aux repositories. Pour R3, il interroge le stockage (`findByVaisseauId`) avant d'enregistrer la nouvelle mission.

## 2. Qui génère l'identifiant d'une mission, et pourquoi à cet endroit ?

C'est le stockage (`MissionRepository.save`) : il reçoit une mission sans identifiant et la renvoie avec un identifiant attribué par un compteur. C'est lui qui connaît les missions déjà enregistrées, il est donc le seul à pouvoir garantir l'unicité, comme une base de données avec un auto-incrément.
Le service et le record n'ont pas à connaître ce mécanisme : si l'on change de stockage, la génération d'identifiant change avec lui, sans modifier les règles métier.

## 3. La liste des missions : tableau JSON nu ou objet qui la contient ?

Un objet : `GET /v1/missions` renvoie `{"missions": [...]}`, et les listes du catalogue suivent le même format (`{"vaisseaux": [...]}`…).
Pour ajouter un total ou une pagination, il suffit d'ajouter des champs à côté de la liste (`{"missions": [...], "total": 42, "page": 1}`) : les clients existants continuent de lire `missions` sans rien changer.
Avec un tableau nu, aucun champ ne peut être ajouté : il faudrait changer le format de la réponse (ou passer ces informations dans des en-têtes HTTP), et tous les clients devraient être modifiés.

## 4. Quel code HTTP pour quelle erreur ? (et pourquoi 409 pour R3, 422 pour R2)

Le code dit au client **ce qui ne va pas**, pour qu'il sache comment réagir. Nous avons tranché ainsi :

- **400 : la forme.** La requête est mal faite (nom vide, champ absent, JSON illisible). Elle est refusée par la validation du DTO, avant même d'atteindre le service.
- **404 : la ressource demandée n'existe pas.** `GET /v1/missions/99` : c'est l'adresse elle-même qui ne désigne rien.
- **422 : le fond.** La requête est bien formée, mais refusée par une règle métier. C'est le cas de R2 (équipage trop nombreux), et aussi de R1 lors d'une création : avec `POST /v1/missions` et `"planeteId": 999`, l'adresse `/v1/missions` existe bien, c'est le **contenu** de la demande qui désigne un élément inexistant. Un 404 laisserait croire que la route n'existe pas. D'où deux exceptions distinctes : `ElementIntrouvableException` (404) et `ReferenceInconnueException` (422). La consigne associe le 404 à toute ressource introuvable ; nous le réservons volontairement à la ressource désignée par l'URL, pour la raison ci-dessus.
- **409 : l'état.** R3, R5 et R6 : la demande est valide en soi, mais entre en conflit avec l'état actuel (le vaisseau est déjà engagé, la mission est déjà terminée, la limite de missions en cours est atteinte). Pour R3 et R6, la même requête réussira dès qu'une mission sera terminée.

**Pourquoi 409 pour R3 et 422 pour R2 ?** La différence tient à ce qui pourrait faire passer la requête. Un équipage de 2 personnes ne tiendra **jamais** dans un X-wing : le client doit changer sa demande (422). Un vaisseau engagé, lui, sera libéré quand sa mission se terminera : la demande, identique, sera alors acceptée. Ce n'est pas la demande qui est fausse, c'est le moment (409).
- **500 : un bug.** Tout le reste. Le client reçoit un message neutre ; le détail (cause, stack trace) ne va que dans les logs, pour ne rien divulguer de l'intérieur de l'application.

Toutes ces réponses passent par un seul `@RestControllerAdvice` et suivent le même format, `ProblemDetail` (RFC 9457). Les contrôleurs n'ont aucun `try/catch`, et le format des erreurs reste identique partout, y compris pour celles que Spring gère seul (URL inconnue, JSON illisible).

## 5. Pourquoi une action « terminer » plutôt qu'une modification du statut par le client ?

Terminer est exposé comme une action : `POST /v1/missions/{id}/terminer`, sans corps. Le client ne peut pas écrire le statut lui-même (pas de `PATCH {"statut": "TERMINEE"}`).

- **Le serveur garde la main sur les transitions.** Seules les transitions prévues existent : on ne peut pas repasser une mission terminée à planifiée, ni inventer un statut. Avec un statut libre, il faudrait vérifier chaque combinaison « ancien statut → nouveau statut » reçue.
- **Une action déclenche des effets métier.** Terminer libère le vaisseau (R3) et une place dans la limite (R6). Une action nommée rend cet effet explicite ; une simple modification de champ le cacherait.
- **L'API dit ce qui est possible.** Chaque action a son code d'erreur clair (`409 Mission déjà terminée`) et ajouter une action (démarrer, annuler…) ne change pas les autres.

## 6. Ce qui a changé dans les règles d'hier

- **R3** : un vaisseau ne peut pas être engagé sur deux missions **non terminées** (R5). Le service ne regarde plus que les missions actives.
- **`Mission`** reçoit un statut (`PLANIFIEE` par défaut, puis `TERMINEE`). Un constructeur sans statut est conservé : les tests du modèle d'hier n'ont pas changé.
- **`MissionRepository`** : `findByVaisseauId` renvoie désormais **toutes** les missions du vaisseau (un vaisseau peut en avoir eu plusieurs, les terminées l'ayant libéré), et `update` enregistre la nouvelle version d'une mission. Les deux tests de `findByVaisseauId` ont été adaptés.
- **`MissionService`** reçoit la limite de R6 dans son constructeur : la préparation des tests du service a été adaptée.
- Avant la partie B, les tests R1 du service avaient été modifiés pour distinguer `ReferenceInconnueException` (voir §4).

Les autres tests d'hier sont inchangés ; les nouveaux cas (R5, R6) sont dans des tests ajoutés.

## 7. R6 : où et comment ?

- La limite (4) est dans `application.yml` (`mission-planner.missions.limite-en-cours`) et injectée par `@Value` : elle se change sans recompiler, y compris par variable d'environnement. Les tests du service l'utilisent pour essayer d'autres valeurs.
- R6 est vérifiée **avant** R3 : c'est la raison la plus globale. De plus, le catalogue ne compte que 4 vaisseaux : vérifiée après R3, la limite de 4 ne serait jamais atteinte.
- L'appelant est averti de deux façons : à l'avance, dans la liste (`"missionsEnCours": 3, "limiteMissionsEnCours": 4`, ajoutés sans casser les clients grâce à l'objet de liste, voir §3) ; et lors du refus, par un `409` dont le `ProblemDetail` porte un champ `"limite": 4`.

## 8. Les tests `@SpringBootTest` et le contexte partagé

Spring réutilise le même contexte entre les tests qui ont la même configuration : le stockage en mémoire, qui est un bean, garde les missions d'un test à l'autre. Nous l'avons géré ainsi :

- très peu de tests chargent toute l'application : `MissionScenarioTest` (les scénarios de bout en bout) et `OpenApiDocumentationTest` (qui ne crée aucune mission). Les contrôleurs sont testés en tranche (`@WebMvcTest`, service simulé) et le service en test unitaire, avec un stockage neuf à chaque test ;
- `MissionScenarioTest` porte `@DirtiesContext(AFTER_EACH_TEST_METHOD)` : chaque scénario repart d'une application neuve, sans les missions du précédent.

## 9. Une mission est-elle modifiable ?

Non : `Mission` est un `record` immuable. `terminer()` renvoie une **nouvelle** mission au statut `TERMINEE`, que le service fait enregistrer par `update`, comme `avecId` pour l'identifiant. Conséquences : une mission ne peut pas changer « dans le dos » de celui qui la détient (la liste renvoyée par le stockage reste juste), les tests comparent simplement deux valeurs, et toute modification passe forcément par le service, donc par ses règles.

## 10. SWAPI : ce qui ne colle pas avec notre modèle

En explorant `https://swapi.dev/api/starships/` et `https://swapi.dev/api/starships/10/` :

1. **Pas d'identifiant.** Un vaisseau n'a pas de champ `id` : son identifiant est le dernier segment de son URL (`"url": "https://swapi.dev/api/starships/10/"`). Il faut l'extraire.
2. **Les nombres sont du texte.** `"passengers": "6"`, et non `6`. Pire : avec des séparateurs de milliers à l'anglaise (`"843,342"` pour l'Étoile Noire), qu'un simple `Integer.parseInt` refuse.
3. **Des valeurs spéciales à la place des nombres.** `"n/a"` (Star Destroyer : pas de passagers prévus) et `"unknown"` (Naboo Royal Starship, H-type Nubian yacht… sur la page 2). D'autres champs mélangent même des intervalles (`"crew": "30-165"`).
4. **Noms anglais et champs inutiles.** `name`, `passengers`, plus une quinzaine de champs (`model`, `films`, `cost_in_credits`…) dont nous n'avons pas besoin.
5. **Pagination.** La liste est découpée en pages de 10 (`count: 36`, `next: "...?page=2"`) : la première page ne contient pas tous les vaisseaux.

## 11. Données inexploitables : notre décision, à un seul endroit

Toute la conversion SWAPI → `Vaisseau` est dans `VaisseauSwapi.versVaisseau()`, et nulle part ailleurs :

| Valeur de `passengers` | Décision | Pourquoi |
|---|---|---|
| `"6"`, `"38000"` | convertie | cas normal |
| `"843,342"` | convertie en `843342` | ce n'est qu'une mise en forme |
| `"n/a"` | **0 passager** (seul le pilote embarque) | « non applicable » : le vaisseau n'est pas prévu pour des passagers. R2 reste vérifiable, du côté prudent |
| `"unknown"`, valeur mal formée, nombre trop grand | **vaisseau exclu** du catalogue, avec un `WARN` | inventer une capacité ferait accepter ou refuser des équipages au hasard ; mieux vaut ne pas proposer ce vaisseau |

Un vaisseau sans identifiant exploitable dans son URL, ou sans nom, est exclu de la même façon. L'application ne plante jamais à cause d'un vaisseau : il disparaît simplement du catalogue. Une mission qui le désigne reçoit un `422` (R1, référence inconnue), comme pour un vaisseau qui n'existe pas. Ces décisions sont testées dans `VaisseauSwapiTest`.

## 12. Où est la conversion, et que changerait une autre source ?

- **Deux objets distincts.** `VaisseauSwapi` et `PageVaisseauxSwapi` reflètent la réponse de SWAPI (noms anglais, texte) ; `Vaisseau` est notre modèle. Les objets SWAPI sont **package-private** dans `repository.swapi` : aucune autre classe ne peut s'en servir, les particularités de SWAPI ne sortent pas de ce package.
- **La conversion est dans le package SWAPI**, sur l'objet SWAPI lui-même (`versVaisseau()`). Le modèle ne sait pas que SWAPI existe, le service non plus : il ne voit que l'interface `VaisseauRepository`.
- **Même un échec reste métier.** SWAPI injoignable, trop lent, ou une réponse illisible deviennent une `CatalogueIndisponibleException` (503), qui garde l'erreur d'origine en cause pour les logs. Elle n'est **pas** confondue avec « vaisseau introuvable » : seul un `404` de SWAPI donne un vaisseau absent (`Optional.empty()`, donc `422` pour R1). Son nom ne parle pas de SWAPI : c'est le catalogue qui est indisponible, quelle que soit sa source.
- **Si demain les vaisseaux venaient d'un fichier local**, on écrirait une troisième implémentation de `VaisseauRepository` (par exemple `VaisseauRepositoryFichier`) avec ses propres objets de lecture et sa conversion, plus une valeur de `mission-planner.vaisseaux.source`. Le service, les contrôleurs, les règles et leurs tests ne changeraient pas : c'est exactement ce qui s'est passé aujourd'hui pour SWAPI, et ce matin pour les missions.

Le choix de la source suit le même principe que le stockage des missions : `@ConditionalOnProperty` sur chaque implémentation. Le catalogue en dur reste la valeur par défaut si rien n'est précisé (`matchIfMissing`) : l'application peut toujours tourner sans réseau. Le client HTTP (`SwapiConfiguration`) n'est créé qu'en mode `swapi` ; il a un délai de connexion et un délai de lecture lus dans `application.yml`. Sans eux, un SWAPI qui ne répond pas bloquerait la requête indéfiniment.

## 13. Les tests et SWAPI

- **Aucun test n'appelle SWAPI** : `mvn clean test` passe sans réseau.
  - Les tests du dialogue avec SWAPI utilisent `MockRestServiceServer`, qui remplace SWAPI et vérifie les requêtes envoyées. Ils couvrent :
    - une réponse normale (une vraie page de SWAPI enregistrée dans `src/test/resources/swapi/`) ;
    - une ressource inconnue (`404`) ;
    - une erreur serveur ;
    - un délai dépassé ;
    - une réponse illisible.
  - Le test du `503` de bout en bout démarre la vraie application contre un **faux SWAPI local muet**, qui accepte la connexion et ne répond jamais. Il vérifie que la réponse arrive en moins de 3 secondes, sans l'adresse de SWAPI.
- **Les tests `@SpringBootTest` utilisent les vaisseaux en dur.**
  - **Le problème :** ils lisent la même configuration que l'application, qui pointe vers SWAPI.
  - **La solution :** un fichier `src/test/resources/application.properties`, présent seulement dans le classpath des tests. Spring le charge **en plus** de `application.yml`, et, à emplacement égal, un `.properties` l'emporte sur un `.yml`. Il impose `vaisseaux.source=en-dur` et `missions.stockage=memoire` à tous les tests, sans modifier les tests eux-mêmes.
  - **Ce que ça a permis :** le test du scénario d'hier (`MissionScenarioTest`) a retrouvé **exactement** sa version d'hier, et il passe. Ce matin, nous lui avions ajouté une propriété pour le stockage ; le fichier commun la rend inutile.
  - `SourceVaisseauxParConfigurationTest` vérifie que cette configuration de test s'applique bien.

## 14. Combien de requêtes vers SWAPI ?

Il n'y a aucune copie locale : chaque lecture d'un vaisseau interroge SWAPI.

- **Créer une mission : 2 requêtes.** Une pour vérifier R1, R2 et R3 (`findById` dans le service), une seconde pour afficher le nom du vaisseau dans la réponse (`detailler`).
- **Lister les missions : 1 requête par mission.** `GET /v1/missions` avec 4 missions envoie 4 requêtes. Consulter ou terminer une mission en envoie 1.
- **Lister le catalogue : 1 requête** (la première page).

Pour l'éviter, on peut garder les vaisseaux en **cache**. Ils ne changent pratiquement jamais, donc une copie en mémoire avec une durée de vie (par exemple `@Cacheable` de Spring, ou une `Map` rechargée toutes les heures) ramènerait la plupart des appels à zéro. Cela rend aussi l'application plus robuste quand SWAPI est lent. Nous ne l'avons pas fait : ce n'était pas demandé, et un cache pose ses propres questions (durée de vie, données périmées, comportement si SWAPI tombe pendant le rechargement).

**Autre limite connue :** le catalogue (`GET /v1/vaisseaux`) ne montre que la **première page** de SWAPI (10 vaisseaux), comme le demande la consigne. En revanche, `findById` interroge directement `/starships/{id}/`. Une mission peut donc utiliser un vrai vaisseau d'une autre page (par exemple Slave 1, 21), qui n'apparaît pas dans la liste. Nous l'acceptons : c'est un vrai vaisseau de SWAPI, et il passe par la même conversion et les mêmes règles.
