#!/bin/bash

echo " Compilation du projet "
./gradlew classes

echo " Demarrage du ServerDispatch (Port 7000) "
java -cp build/classes/java/main amu.editor.ServerDispatch &
DISPATCH_PID=$!
sleep 1 # On attend 1 seconde pour etre sûr qu'il est bien lance

echo " Demarrage du Serveur Maitre (Port 8080) "
java -cp build/classes/java/main amu.editor.ServerNode 8080 &
MASTER_PID=$!
sleep 2 # On laisse le temps au maître de demarrer avant de lancer les pairs

echo " Demarrage des Serveurs Pairs (Ports 8081 et 8082) "
java -cp build/classes/java/main amu.editor.ServerNode 8081 &
PEER1_PID=$!
java -cp build/classes/java/main amu.editor.ServerNode 8082 &
PEER2_PID=$!

echo ""
echo " Tous les serveurs sont en ligne !"
echo "-> Dispatch: 7000 | Maitre: 8080 | Pairs: 8081, 8082"
echo " Appuyez sur [ENTREE] pour arreter tous les serveurs."
read

# Quand on appuie sur Entree, on tue tous les processus
echo "Arret des serveurs..."
kill $DISPATCH_PID $MASTER_PID $PEER1_PID $PEER2_PID
echo "Termine."