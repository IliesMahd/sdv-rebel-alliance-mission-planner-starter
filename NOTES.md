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
