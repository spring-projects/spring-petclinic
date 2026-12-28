---
name: nouvelle-regle
description: Ajoute une règle métier en partant d'une spec et de tests qui échouent.
disable-model-invocation: true
---

Règle demandée : $ARGUMENTS

Travaille en quatre phases. À la fin de chaque phase, arrête-toi et attends mon accord.

## 1. Spec
- Lis le code concerné et dis-moi ce qui existe déjà
- Pose-moi tes questions sur les cas ambigus, sans écrire de code
- Écris mes décisions dans `specs/<nom-de-la-regle>.md` : règles avec exemples, messages, hors sujet

## 2. Tests
- Écris les tests qui manquent et adapte ceux qui contredisent la spec
- Ne touche pas au code de production
- Lance-les et explique pourquoi chacun échoue

## 3. Implémentation
- Fais passer les tests avec le plus petit changement possible, sans modifier les tests
- Si un test te semble faux, arrête-toi et explique pourquoi au lieu de le contourner
- Lance toute la suite

## 4. Compte rendu
- Donne le résultat de la suite : tests lancés, échoués, ignorés
- Liste chaque fichier modifié et la raison du changement
- Signale ce que tu n'as pas pu vérifier et les tests qui passent pour une mauvaise raison
