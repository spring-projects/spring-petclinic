# Règles de date des visites

## Objectif
Empêcher la saisie de visites impossibles ou en double.

## Règle 1 : pas de visite dans le passé
- Date d'hier : refusée, le formulaire se réaffiche avec une erreur sur la date
- Date d'aujourd'hui : acceptée (le code actuel la refuse, ce comportement est remplacé)
- Date de demain : acceptée
- Message : « La date de la visite ne peut pas être passée »
- Message en anglais : « Visit date cannot be in the past »
- Le calendrier du navigateur bloque aussi les dates passées : sa date minimale est aujourd'hui

## Règle 2 : une seule visite par jour et par animal
Exemple : Rex a déjà une visite le 10 janvier.
- Rex, 10 janvier : refusée, le formulaire se réaffiche avec une erreur sur la date
- Mina (même propriétaire), 10 janvier : acceptée
- Rex, 11 janvier : acceptée
- Message : « On ne peut réserver qu'une seule visite par jour et par animal »
- Message en anglais : « A pet can only have one visit per day »

## Règle 3 : date obligatoire
- Date vide : refusée, le formulaire se réaffiche avec une erreur sur la date
- Message : « La date de la visite est obligatoire »
- Message en anglais : « Visit date is required »

## Si les règles 1 et 2 sont enfreintes
Seule l'erreur de la règle 1 s'affiche sur la date.
Une erreur sur la description reste affichée à côté de celle de la date.

## Langues des messages
- Les messages sont traduits dans toutes les langues déjà présentes dans l'application
- Le français n'est pas ajouté : les textes de cette spec et leurs versions anglaises servent de référence pour les traductions

## Hors sujet
- Annuler ou modifier une visite
- Vérifier les visites déjà enregistrées
- Gérer des horaires
- Empêcher les doublons lors d'envois simultanés : la règle 2 est contrôlée dans le code seulement, sans contrainte en base
- Gérer les fuseaux horaires : « aujourd'hui » est la date du serveur
