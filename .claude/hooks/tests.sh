#!/bin/bash
# Rien de modifie dans src ou pom.xml : inutile de lancer les tests
if [ -z "$(git status --porcelain -- src/main pom.xml)" ]; then
  exit 0
fi

# Java introuvable : probleme de poste, l'agent ne peut pas le corriger
if [ -z "$JAVA_HOME" ] && ! command -v java >/dev/null; then
  echo "Tests non lances : JAVA_HOME n'est pas defini." >&2
  exit 1
fi

if ! ./mvnw -q test -Dmaven.test.redirectTestOutputToFile=true 1>&2; then
  echo "Les tests echouent. Corrige le code de production sans modifier les tests, puis termine." >&2
  exit 2
fi
