# Règles de date des visites

## Objectif
Empêcher la saisie de visites impossibles ou en double.

## Règle 1 : pas de visite dans le passé
- Date d'hier : refusée, le formulaire se réaffiche avec une erreur sur la date
- Date d'aujourd'hui : acceptée
- Date de demain : acceptée
- Message : « La date de la visite ne peut pas être passée »

## Règle 2 : une seule visite par jour et par animal
Exemple : Rex a déjà une visite le 10 janvier.
- Rex, 10 janvier : refusée, le formulaire se réaffiche avec une erreur sur la date
- Mina (même propriétaire), 10 janvier : acceptée
- Rex, 11 janvier : acceptée
- Message : « On ne peut réserver qu'une seule visite par jour et par animal »

## Si les deux règles sont enfreintes
Seule l'erreur de la règle 1 s'affiche.

## Hors sujet
- Annuler ou modifier une visite
- Vérifier les visites déjà enregistrées
- Gérer des horaires
