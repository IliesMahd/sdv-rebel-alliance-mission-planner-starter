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
