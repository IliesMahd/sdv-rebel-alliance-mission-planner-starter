# TP Jour 3 · Rebel Alliance Mission Planner : brancher le vrai monde

## Contexte

Hier, votre application est devenue une API REST. Mais ses données sont encore des « bouchons » : le catalogue est écrit en dur, et les missions disparaissent au redémarrage.

**Objectif du jour :** remplacer ces bouchons par la réalité, **sans toucher ni aux règles métier ni à l'API** :

1. **Le matin** : les missions sont **sauvegardées dans un fichier JSON**.
2. **L'après-midi** : les **vaisseaux** viennent de l'**API SWAPI**.

En fin de journée : le **rendu** du projet.

> Un bon indicateur de la qualité de votre conception : la quantité de code métier et de contrôleurs que vous devez modifier aujourd'hui. Idéalement, aucune.

---

## 🎯 Partie A · Conserver les missions dans un fichier

### Ce que l'application doit savoir faire

1. **Conserver les missions dans un fichier JSON** : après un redémarrage, elles sont toujours là, et l'API les renvoie.
2. **Choisir par configuration**, sans recompiler, le stockage des missions : **en mémoire** (comme hier) ou **dans le fichier**.

### Contraintes

- Les **règles métier** et les **contrôleurs** ne sont **pas modifiés**.
- Le **chemin du fichier** et le choix du **stockage** sont dans `application.yml`.
- Le format du fichier JSON est **libre**, mais **documenté** dans le `README.md`.
- Le fichier de données n'est **pas versionné**.

### Critères d'acceptation

- [ ] Redémarrage : les missions créées avant sont toujours présentes, et R3 s'applique toujours (un vaisseau engagé avant le redémarrage l'est encore après).
- [ ] **Fichier absent** au premier lancement : l'application démarre avec une liste vide et crée le fichier (et son dossier) à la première écriture.
- [ ] La bascule mémoire ↔ fichier se fait **uniquement par configuration**.

### ⭐ Bonus

- **Fichier corrompu** : une erreur explicite dans les logs, qui indique le chemin du fichier ; le client reçoit un **500** sans ce détail.
- La persistance est testée sur un **dossier temporaire** (`@TempDir`), jamais sur le vrai fichier.
- `NOTES.md` : votre stockage relit-il le fichier à chaque opération, ou garde-t-il une copie en mémoire ? Quelles limites (deux instances en même temps, arrêt brutal pendant l'écriture) ?
- `NOTES.md` : sérialisez-vous votre modèle directement, ou un objet dédié au fichier ? Que se passe-t-il si vous renommez un champ du modèle ?
