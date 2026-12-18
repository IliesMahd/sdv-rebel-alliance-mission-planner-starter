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

---

## 🎯 Partie B · Les vaisseaux depuis SWAPI

> 💡 Avant de commencer, arrêtez l'application et renommez le fichier de missions du matin pour le conserver. Vous repartirez sans mission : certains vaisseaux du catalogue en dur peuvent manquer sur la première page de SWAPI.

### Ce que l'application doit savoir faire

1. **Lire les vaisseaux depuis SWAPI** : la première page de `https://swapi.dev/api/starships/` suffit. L'API du catalogue renvoie désormais ces vaisseaux.
2. **Créer des missions** avec ces vaisseaux, contrôlées par les mêmes règles. Les planètes et les personnages restent **en dur** : leurs identifiants sont ceux de SWAPI, tout concorde.
3. **Choisir par configuration**, sans recompiler, la source des vaisseaux : **SWAPI**, ou en dur.

### Découvrir SWAPI

Avant de coder, **explorez** l'API avec votre navigateur ou `curl` : `https://swapi.dev/api/starships/` (une page de vaisseaux) et `https://swapi.dev/api/starships/10/` (un vaisseau).

Notez dans `NOTES.md` **au moins trois** caractéristiques des données qui posent problème pour votre modèle. Pistes : comment trouver l'identifiant d'un vaisseau ? comment sont représentés les nombres ? que vaut la capacité quand elle est inconnue ?

> ⚠️ SWAPI est un service public : il peut être **lent** ou **indisponible**. Derrière un proxy d'entreprise, Java n'utilise pas les réglages du navigateur : renseignez-vous sur les propriétés système `https.proxyHost` / `https.proxyPort`.

> 💡 **Si swapi.dev est indisponible** : un clone de SWAPI, au même format, est disponible sur [github.com/amouchere/swapi](https://github.com/amouchere/swapi). Clonez-le et lancez-le en local (`mvn spring-boot:run`, sur un **autre port** que votre application : voir son README), puis changez simplement l'adresse de SWAPI dans votre `application.yml`, sans toucher au code.

### Contraintes

- Les **règles métier** et les **contrôleurs** ne sont **pas modifiés**.
- Les particularités de SWAPI (format, URL, valeurs spéciales) **ne sortent pas** de la partie de l'application qui dialogue avec SWAPI.
- L'adresse de SWAPI, les **délais d'attente** et le choix de la source sont dans `application.yml`.
- Une indisponibilité de SWAPI se traduit par une **exception métier** explicite, qui conserve la **cause** d'origine. Elle ne doit **pas** être confondue avec « vaisseau introuvable ».

| Situation (en plus du contrat d'erreurs d'hier) | Code HTTP |
|---|---|
| SWAPI injoignable ou trop lent | **503** |

### Critères d'acceptation

- [ ] Les vaisseaux de SWAPI sont renvoyés par l'API du catalogue.
- [ ] Une mission créée avec un vrai vaisseau SWAPI respecte les règles (ex. : Han Solo et Chewbacca sur le Millennium Falcon, 10).
- [ ] Un vaisseau dont les données ne correspondent pas à votre modèle (capacité inconnue, nombre mal formé…) ne fait pas planter l'application. La décision est **libre** (convertir, exclure le vaisseau, le déclarer non engageable…), **documentée** dans `NOTES.md` et prise **à un seul endroit**.
- [ ] La bascule SWAPI ↔ en dur se fait **uniquement par configuration**.
- [ ] Avec une adresse SWAPI qui ne répond pas, l'API répond **503** en moins de quelques secondes, sans divulguer l'URL de SWAPI.
- [ ] Le test du scénario d'hier passe **sans modification**, avec la configuration en dur.
- [ ] `mvn clean test` est vert, **sans connexion réseau** : aucun test n'appelle SWAPI.

> 💡 Vos tests `@SpringBootTest` lisent la même configuration que l'application. Si celle-ci pointe vers SWAPI, vos tests aussi : comment leur imposer les vaisseaux en dur ?

### Question de conception

À traiter dans `NOTES.md` : où avez-vous placé la conversion des données SWAPI vers votre modèle ? Avez-vous des objets distincts pour la réponse SWAPI et pour votre modèle ? Qu'est-ce qui changerait si demain les vaisseaux venaient d'un fichier local ?

### ⭐ Bonus

- **Planètes et personnages depuis SWAPI** eux aussi, avec la même bascule par configuration.
- Le dialogue avec SWAPI est **testé sans réseau** (`MockRestServiceServer`) : réponse normale, ressource inconnue, erreur serveur.
- La décision sur la capacité inconnue est **testée**.
- `NOTES.md` : combien de requêtes votre application envoie-t-elle à SWAPI pour créer une mission ? Comment l'éviter ?

---

## 📦 Rendu du projet

**En fin de journée, transmettez à l’enseignant le lien vers votre dépôt GitHub public.** Un seul dépôt par binôme.

Avant d’envoyer le lien, vérifiez les points suivants :

- [ ] Le dépôt est accessible sans connexion à GitHub et sa branche principale contient la dernière version du projet.
- [ ] Le `README.md` indique les noms des deux étudiants, les étapes de lancement, les routes, les paramètres de configuration et le format du fichier JSON.
- [ ] Le `NOTES.md` répond aux questions de conception des trois jours.
- [ ] Le `.gitignore` exclut `target/`, les fichiers générés par l’IDE et les fichiers de données de l’application. Aucun de ces fichiers n’est versionné.
- [ ] Le dépôt et son historique ne contiennent aucun mot de passe, jeton d’accès ou clé d’API.
- [ ] Le projet compile et `mvn clean test` réussit sans accès au réseau, une fois les dépendances Maven téléchargées.

> 💡 Clonez le dépôt dans un nouveau répertoire et vérifiez que vous pouvez lancer le projet en suivant uniquement le `README.md`.

Le socle suffit pour obtenir **10/10** au projet. Les bonus sont valorisés dans cette limite. Une limite **connue et expliquée** dans `NOTES.md` vaut mieux qu’une limite cachée.

---

## ⭐⭐ Pour aller plus loin

- Charger **tous** les vaisseaux, en paginant sur toutes les pages.
- **Convertir** chaque valeur spéciale de SWAPI plutôt que d'exclure le vaisseau (`"n/a"`, `"unknown"`, séparateurs de milliers).
- Un **mode hors ligne** : un catalogue local (fichier JSON dans les ressources) utilisé quand SWAPI ne répond pas.
- Un test de **bout en bout** qui rejoue le scénario sans réseau, avec un fichier de missions temporaire.
