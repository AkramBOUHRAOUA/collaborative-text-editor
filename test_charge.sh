#!/bin/bash

if [ "$#" -ne 2 ]; then
    echo "Usage: ./test_charge.sh <nombre_de_robots> <operations_par_robot>"
    echo "Exemple: ./test_charge.sh 5 100"
    exit 1
fi

echo " Lancement du test de charge "
echo "Robots: $1 | Operations: $2"
echo "-----------------------------------"

java -cp build/classes/java/main amu.editor.RobotClient $1 $2