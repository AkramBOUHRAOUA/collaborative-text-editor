#!/bin/bash

# Par defaut, on lance 2 clients, sauf si on precise un nombre en argument
NB_CLIENTS=${1:-2}

echo "Lancement de $NB_CLIENTS clients..."

for i in $(seq 1 $NB_CLIENTS); do
    echo "Demarrage du client $i..."
    ./gradlew run &
    sleep 1 # Petite pause pour ne pas surcharger Gradle
done

echo " Les $NB_CLIENTS clients ont ete lances en arrière-plan."