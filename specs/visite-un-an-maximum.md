# Visite à un an maximum

Complète les règles de [dates-visites.md](dates-visites.md), qui restent valables.

## Objectif
Empêcher de prendre une visite plus d'un an à l'avance.

## Règle : pas de visite à plus d'un an
La dernière date acceptée est aujourd'hui + 1 an, inclus.

Exemple : on est le 28 décembre 2026.
- 28 décembre 2027 : acceptée
- 29 décembre 2027 : refusée, le formulaire se réaffiche avec une erreur sur la date et rien n'est enregistré

Cas du 29 février : le 29 février 2028, la dernière date acceptée est le 28 février 2029.

## Calendrier du navigateur
- La date maximale du champ de date de la visite est aujourd'hui + 1 an
- Le champ de date de naissance d'un animal n'a pas de date maximale

## Si plusieurs règles sont enfreintes
- Date à plus d'un an et animal ayant déjà une visite ce jour-là : seule l'erreur « plus d'un an » s'affiche sur la date
- Une erreur sur la description reste affichée à côté de celle de la date

## Message
- Texte fixe, sans la date limite
- Français (référence) : « La date de la visite ne peut pas être à plus d'un an »
- Anglais : « Visit date cannot be more than one year ahead »
- Le message est traduit dans toutes les langues déjà présentes dans l'application ; le français n'est pas ajouté

## Hors sujet
- Vérifier ou modifier les visites déjà enregistrées à plus d'un an
- Rendre la durée d'un an configurable
- Gérer les fuseaux horaires : « aujourd'hui » est la date du serveur
