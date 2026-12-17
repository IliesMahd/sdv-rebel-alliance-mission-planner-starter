# Rebel Alliance Mission Planner

Application Spring Boot de préparation des missions de l'Alliance rebelle (TP du module M1). Les énoncés sont dans `docs/consignes/`.

## Technologies

- Java 25
- Spring Boot 4.2
- Maven (wrapper fourni pour Windows : `mvnw.cmd`)
- springdoc-openapi (documentation Swagger)

## Lancer

Depuis IntelliJ IDEA (classe `RebelAllianceMissionPlannerApplication`), ou en ligne de commande :

```bash
mvn spring-boot:run      # sous Windows : mvnw.cmd spring-boot:run
mvn clean test           # sous Windows : mvnw.cmd clean test
```

L'application écoute sur `http://localhost:8080`.

### Configuration

| Propriété (`application.yml`) | Défaut | Rôle |
|---|---|---|
| `mission-planner.missions.limite-en-cours` | `4` | Nombre maximal de missions en cours, c'est-à-dire non terminées (R6) |

Une propriété se surcharge sans recompiler par une variable d'environnement, par exemple `MISSION_PLANNER_MISSIONS_LIMITE_EN_COURS=6`.

## API REST

Toutes les routes sont versionnées sous `/v1`. Les corps de requête et de réponse sont en JSON.

### Documentation interactive

- Interface Swagger : http://localhost:8080/swagger-ui.html
- Description OpenAPI (JSON) : http://localhost:8080/v3/api-docs

Le fichier [`missions.http`](missions.http) contient des requêtes prêtes à lancer depuis IntelliJ IDEA.

### Routes

| Méthode | Route | Description | Réponse |
|---|---|---|---|
| `GET` | `/v1/vaisseaux` | Lister les vaisseaux du catalogue | `200` |
| `GET` | `/v1/planetes` | Lister les planètes du catalogue | `200` |
| `GET` | `/v1/personnages` | Lister les personnages du catalogue | `200` |
| `POST` | `/v1/missions` | Créer une mission | `201` + en-tête `Location` |
| `GET` | `/v1/missions` | Lister les missions, avec le nombre de missions en cours et la limite autorisée | `200` |
| `GET` | `/v1/missions/{id}` | Consulter une mission (statut, noms de la planète, du vaisseau et de l'équipage) | `200` |
| `POST` | `/v1/missions/{id}/terminer` | Terminer une mission : action qui libère son vaisseau (R5) | `200` |

Une mission créée est `PLANIFIEE` ; terminée, elle passe à `TERMINEE` et ne compte plus pour R3 ni pour R6.

Les listes sont renvoyées dans un objet (`{"missions": [...]}`), et non en tableau JSON nu.

### Exemples

**Lister les vaisseaux**

```bash
curl http://localhost:8080/v1/vaisseaux
```

```json
{"vaisseaux":[{"id":10,"nom":"Millennium Falcon","capacitePassagers":6},{"id":12,"nom":"X-wing","capacitePassagers":0},{"id":17,"nom":"Rebel transport","capacitePassagers":90},{"id":9,"nom":"Death Star","capacitePassagers":843342}]}
```

**Créer une mission** : la planète, le vaisseau et l'équipage sont désignés par leurs identifiants dans le catalogue.

```bash
curl -i -X POST http://localhost:8080/v1/missions \
  -H "Content-Type: application/json" \
  -d '{"nom":"Sauver Leia","planeteId":2,"vaisseauId":10,"equipageIds":[13,14]}'
```

```
HTTP/1.1 201
Location: http://localhost:8080/v1/missions/1
```

```json
{"id":1,"nom":"Sauver Leia","statut":"PLANIFIEE","planete":{"id":2,"nom":"Alderaan"},"vaisseau":{"id":10,"nom":"Millennium Falcon","capacitePassagers":6},"equipage":[{"id":13,"nom":"Chewbacca"},{"id":14,"nom":"Han Solo"}]}
```

**Consulter une mission**

```bash
curl http://localhost:8080/v1/missions/1
```

Même corps que la réponse de création.

**Lister les missions**

```bash
curl http://localhost:8080/v1/missions
```

```json
{"missions":[{"id":1,"nom":"Sauver Leia","statut":"PLANIFIEE","planete":{"id":2,"nom":"Alderaan"},"vaisseau":{"id":10,"nom":"Millennium Falcon","capacitePassagers":6},"equipage":[{"id":13,"nom":"Chewbacca"},{"id":14,"nom":"Han Solo"}]}],"missionsEnCours":1,"limiteMissionsEnCours":4}
```

`missionsEnCours` et `limiteMissionsEnCours` avertissent l'appelant de la limite (R6) avant qu'il ne l'atteigne.

**Terminer une mission puis réengager son vaisseau**

```bash
curl -X POST http://localhost:8080/v1/missions/1/terminer
```

```json
{"id":1,"nom":"Sauver Leia","statut":"TERMINEE","planete":{"id":2,"nom":"Alderaan"},"vaisseau":{"id":10,"nom":"Millennium Falcon","capacitePassagers":6},"equipage":[{"id":13,"nom":"Chewbacca"},{"id":14,"nom":"Han Solo"}]}
```

Le Millennium Falcon est libéré : une nouvelle mission peut l'utiliser (`201`). Terminer une seconde fois la mission 1 renvoie `409`.

### Erreurs

Toutes les erreurs sont renvoyées au format standard **ProblemDetail** (RFC 9457), avec le type de contenu `application/problem+json` :

```json
{"type":"about:blank","title":"Vaisseau déjà engagé","status":409,"detail":"Le vaisseau Millennium Falcon (10) est déjà engagé sur la mission « Sauver Leia » (1)","instance":"/v1/missions"}
```

| Situation | Code | `title` |
|---|---|---|
| Champ absent ou invalide (nom vide, équipage vide, identifiant nul ou négatif) | `400` | `Requête invalide` (+ champ `erreurs` par champ fautif) |
| JSON illisible, identifiant non numérique (`/v1/missions/abc`) | `400` | `Requête invalide` |
| Mission inexistante (`GET /v1/missions/99`) | `404` | `Élément introuvable` |
| La mission désigne une planète, un vaisseau ou un personnage inexistant (R1) | `422` | `Référence inconnue` |
| Équipage plus grand que la capacité du vaisseau (R2) | `422` | `Équipage trop nombreux` |
| Vaisseau déjà engagé sur une autre mission non terminée (R3) | `409` | `Vaisseau déjà engagé` |
| Mission déjà terminée (R5) | `409` | `Mission déjà terminée` |
| Limite de missions en cours atteinte (R6) | `409` | `Limite de missions atteinte` (+ champ `limite`) |
| Erreur inattendue | `500` | `Erreur interne` (message neutre, détail dans les logs) |

**Exemple : requête invalide**

```bash
curl -i -X POST http://localhost:8080/v1/missions \
  -H "Content-Type: application/json" \
  -d '{"nom":"","planeteId":2,"equipageIds":[]}'
```

```
HTTP/1.1 400
Content-Type: application/problem+json
```

```json
{"detail":"La requête contient des champs invalides","instance":"/v1/missions","status":400,"title":"Requête invalide","erreurs":{"equipageIds":"L'équipage doit contenir au moins un personnage","nom":"Le nom de la mission est obligatoire","vaisseauId":"L'identifiant du vaisseau est obligatoire"}}
```

## Logs

| Niveau | Quand | Exemple |
|---|---|---|
| `INFO` | une mission est créée ou terminée | `Mission 1 « Sauver Leia » créée : vaisseau Millennium Falcon (10), 2 membre(s) d'équipage` |
| `WARN` | une requête est refusée (4xx) | `Requête refusée (409) POST /v1/missions : Le vaisseau Millennium Falcon (10) est déjà engagé…` |
| `ERROR` | erreur inattendue (500), avec la stack trace | `Erreur inattendue sur GET /v1/missions` |
| `DEBUG` | détail d'une demande de création | `Demande de création de la mission « Sauver Leia » : planète 2, vaisseau 10, équipage [13, 14]` |

Les erreurs sont journalisées à un seul endroit, le gestionnaire d'erreurs. Le niveau par défaut est `INFO` (`application.yml`) ; pour afficher le `DEBUG` de l'application sans modifier le code, définir la variable d'environnement (dans IntelliJ : *Run Configuration → Environment variables*) :

```
LOGGING_LEVEL_COM_SUPDEVINCI_REBELALLIANCEMISSIONPLANNER=DEBUG
```

## Tests

```bash
mvn clean test
```

Les tests suivent la pyramide : beaucoup de tests rapides en bas, très peu de tests lents en haut.

| Niveau | Outil | Ce qui est vérifié | Classes |
|---|---|---|---|
| Unitaire | JUnit seul | règles métier, invariants, stockage, JSON des DTO, messages d'erreur | `MissionTest`, `VaisseauTest`, `MissionServiceTest`, `CatalogueServiceTest`, `MissionRepositoryInMemoryTest`, `ExceptionsMetierTest`, `DtoTest` |
| Tranche web | `@WebMvcTest` + MockMvc + `@MockitoBean` | URL, JSON, codes HTTP, erreurs et validation, avec un service simulé | `MissionControllerTest`, `CatalogueControllerTest`, `GestionnaireErreursTest`, `ValidationRequetesTest` |
| Intégration | `@SpringBootTest` + MockMvc | l'assemblage de toutes les couches, la documentation OpenAPI | `MissionScenarioTest`, `OpenApiDocumentationTest` |

## Architecture

Le code est organisé en couches ; les dépendances vont toujours `api → service → repository`.

| Package | Rôle |
|---|---|
| `model` | Données métier (`record`) et leurs invariants : `Mission` (et son `StatutMission`), `Vaisseau`, `Planete`, `Personnage` |
| `exception` | Exceptions métier, toutes filles de `MissionPlannerException` |
| `repository` | Contrats de stockage et implémentations en mémoire (catalogue en dur, missions) |
| `service` | Règles métier : `MissionService` (R1, R2, R3, R5, R6), `CatalogueService` |
| `api.controller` | Contrôleurs REST : traduction HTTP ↔ métier, sans règle métier |
| `api.dto.request` / `api.dto.response` | Objets JSON reçus et renvoyés par l'API, distincts du modèle ; contraintes de validation sur les requêtes |
| `api.error` | Gestionnaire d'erreurs centralisé (`@RestControllerAdvice`) : exceptions → codes HTTP et `ProblemDetail` |
| `config` | Configuration (documentation OpenAPI) ; les valeurs métier sont dans `application.yml` |

Les choix de conception sont expliqués dans [`NOTES.md`](NOTES.md).
