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

