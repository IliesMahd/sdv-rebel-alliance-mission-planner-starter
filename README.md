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
| `GET` | `/v1/missions` | Lister les missions | `200` |
| `GET` | `/v1/missions/{id}` | Consulter une mission, avec les noms de la planète, du vaisseau et de l'équipage | `200` |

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
{"id":1,"nom":"Sauver Leia","planete":{"id":2,"nom":"Alderaan"},"vaisseau":{"id":10,"nom":"Millennium Falcon","capacitePassagers":6},"equipage":[{"id":13,"nom":"Chewbacca"},{"id":14,"nom":"Han Solo"}]}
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
{"missions":[{"id":1,"nom":"Sauver Leia","planete":{"id":2,"nom":"Alderaan"},"vaisseau":{"id":10,"nom":"Millennium Falcon","capacitePassagers":6},"equipage":[{"id":13,"nom":"Chewbacca"},{"id":14,"nom":"Han Solo"}]}]}
```

## Architecture

Le code est organisé en couches ; les dépendances vont toujours `api → service → repository`.

| Package | Rôle |
|---|---|
| `model` | Données métier (`record`) et leurs invariants : `Mission`, `Vaisseau`, `Planete`, `Personnage` |
| `exception` | Exceptions métier, toutes filles de `MissionPlannerException` |
| `repository` | Contrats de stockage et implémentations en mémoire (catalogue en dur, missions) |
| `service` | Règles métier : `MissionService` (R1, R2, R3), `CatalogueService` |
| `api.controller` | Contrôleurs REST : traduction HTTP ↔ métier, sans règle métier |
| `api.dto.request` / `api.dto.response` | Objets JSON reçus et renvoyés par l'API, distincts du modèle |
| `config` | Configuration (documentation OpenAPI) |

Les choix de conception sont expliqués dans [`NOTES.md`](NOTES.md).
