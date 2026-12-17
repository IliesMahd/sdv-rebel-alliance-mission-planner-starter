# TP Jour 2 · Rebel Alliance Mission Planner : exposer l'application

## Contexte

Hier, votre application a appris à créer des missions valides, à partir du catalogue en dur, gardées en mémoire. Mais personne d'autre que vos tests ne peut s'en servir.

**Objectif du jour :** une **API REST** que l'on peut lancer et interroger, des **erreurs** propres, et des missions que l'on peut **terminer**. Le catalogue en dur et le stockage en mémoire d'hier **restent en place** : demain, on les remplacera sans toucher à l'API.

> Rappel : le **🎯 socle** suffit pour aborder le jour 3. Les **⭐ bonus** et le **⭐⭐ pour aller plus loin** sont à traiter ensuite.

| Moment | Durée | Partie |
|---|---|---|
| Matin | ≈ 60 min | **Partie A** : l'API |
| Après-midi | ≈ 125 min | **Partie B** : erreurs, cycle de vie et tests |

---

## 🎯 Partie A · L'API

### Ce que l'API doit permettre

**Consulter le catalogue** : la liste des vaisseaux, des planètes, des personnages.

**Gérer les missions**
- créer une mission ;
- consulter une mission : planète, vaisseau et équipage avec leurs **noms**, et non de simples identifiants ;
- lister les missions.

Les URL, les noms de champs JSON et la langue sont **à votre choix**, mais ils respectent les conventions REST vues en cours (ressources au pluriel, verbes HTTP adaptés, identité dans le chemin) et sont **documentés** dans le `README.md` (tableau des routes + exemples `curl` ou fichier `.http`).

> 💡 Ce matin, une mission invalide fait répondre **500** : c'est normal, la traduction des erreurs arrive cet après-midi.

### Contraintes

- **Aucune règle métier dans les contrôleurs** : ils traduisent HTTP ↔ métier, rien de plus.
- Le modèle métier **n'est pas exposé tel quel** en JSON : l'API a ses propres objets de réponse.

### Critères d'acceptation

- [ ] Toutes les routes ci-dessus fonctionnent et sont décrites dans le `README.md`.
- [ ] Une création réussie renvoie **201**, avec l'adresse de la nouvelle ressource dans l'en-tête `Location`.
- [ ] La consultation d'une mission renvoie les **noms** de la planète, du vaisseau et de l'équipage.

### Question de conception

À traiter dans `NOTES.md` : votre liste de missions est-elle un tableau JSON nu ou un objet qui la contient ? Que se passerait-il si vous deviez ajouter un total ou une pagination ?

### ⭐ Bonus

- Le **détail d'un vaisseau** (avec ses pilotes, si vous avez traité R4).
- Documentation OpenAPI générée (`springdoc-openapi`).

---

## 🎯 Partie B · Erreurs, cycle de vie et tests

### Terminer une mission (R5)

Une mission créée est **planifiée**. Elle peut être **terminée** ; une mission terminée ne peut plus l'être une seconde fois.

- Une mission terminée **libère son vaisseau** : R3 devient « un vaisseau ne peut pas être engagé sur deux missions **non terminées** ».
- Terminer est une **action** de l'API, et non une modification libre du statut par le client.

### Limiter le nombre de mission (R6)

L'alliance rebelle a des ressources limitées et le nombre de mission en cours est donc  limité à 4 missions. (Nouvelle exception).

Avertir l'appelant du nombre de mission autorisé. 


### Gérer les erreurs

Seul le code HTTP est imposé :

| Situation | Code HTTP |
|---|---|
| Ressource introuvable (mission, vaisseau, planète, personnage) | **404** |
| Vaisseau déjà engagé (R3), mission déjà terminée (R5) | **409** |
| Équipage trop nombreux (R2) | **422** |

- Un **gestionnaire d'erreurs centralisé** (`@RestControllerAdvice`) traduit chaque exception métier en réponse HTTP, à un seul endroit.
- Le client reçoit un **message lisible**, jamais de trace ni de nom de classe.

### Contraintes

- Les règles et les tests d'hier ne sont modifiés que pour ajouter R5 (à signaler dans `NOTES.md`).

### Critères d'acceptation

- [ ] Chaque ligne du tableau des erreurs (404, 409, 422) est démontrable par une requête.
- [ ] Scénario vérifié **à la main** avec un client HTTP (curl, Postman, ou le fichier `.http` du README) : consulter le catalogue, créer une mission, la terminer, **réengager le vaisseau** sur une nouvelle mission.
- [ ] Ce même scénario est rejoué par **un test automatique** `@SpringBootTest` avec `MockMvc`.
- [ ] `mvn clean test` est vert.

> 💡 Tous les tests `@SpringBootTest` partagent le **même contexte Spring**, même dans des classes différentes : les missions créées par un test sont encore là dans le suivant. Si vous écrivez plusieurs tests, pensez-y (et notez dans `NOTES.md` comment vous l'avez géré).

### Questions de conception

À traiter dans `NOTES.md` :

1. Pourquoi **409** pour un vaisseau déjà engagé, et **422** pour un équipage trop nombreux ?
2. Pourquoi une **action** « terminer » plutôt qu'une modification du statut par le client ?

### ⭐ Bonus

#### Le cycle de vie complet (R5)

```text
          démarrer             terminer
PLANIFIÉE ────────▶ EN COURS ─────────▶ TERMINÉE
    │                   │
    │ annuler           │ échouer
    ▼                   ▼
 (annulée)           ÉCHOUÉE
```

| Depuis | Action | Vers |
|---|---|---|
| planifiée | démarrer | en cours |
| planifiée | annuler | annulée (ou supprimée : à vous de décider) |
| en cours | terminer | terminée |
| en cours | échouer | échouée |
| terminée, échouée, annulée | toute action | **interdit** (409) |

- Une mission terminée, échouée ou annulée libère son vaisseau.
- Chaque transition valide est testée, ainsi qu'au moins un refus par état terminal.

> ⚠️ Le cycle complet remplace la règle simplifiée du socle : `terminer` n'est plus possible depuis « planifiée ». Mettez à jour votre scénario (démarrer, puis terminer).

#### Requêtes invalides et format d'erreur

- Une requête invalide (corps illisible, nom vide, équipage absent) renvoie **400** (`@Valid`).
- Le corps d'erreur suit **un format unique** pour toute l'API : le format standard `ProblemDetail`.
- Le détail de chaque erreur va dans les **logs** (niveau adapté, message paramétré, cause conservée).

#### Question de conception

- Une mission est-elle **modifiable**, ou chaque transition produit-elle une nouvelle mission ? Conséquences sur le code et les tests.

---

## ⭐⭐ Pour aller plus loin

- Tester les contrôleurs **en tranche** (`@WebMvcTest`), le service remplacé par un mock.
- Compléter la matrice des transitions R5 de façon exhaustive (chaque statut × chaque action).
- Tester le filet de sécurité **500** (erreur inattendue) par un test dédié.
- Filtrer la liste des missions par statut (paramètre de requête).
- Exposer une **statistique** (par exemple le nombre de missions par statut), calculée avec les **Streams**.
