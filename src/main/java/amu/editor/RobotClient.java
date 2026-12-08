package amu.editor;

import java.io.*;
import java.net.*;
import java.util.UUID;

public class RobotClient implements Runnable {
    private int numOperations;
    private String dispatchHost;
    private int dispatchPort;
    private int robotId;

    public RobotClient(int id, int numOperations, String dispatchHost, int dispatchPort) {
        this.robotId = id;
        this.numOperations = numOperations;
        this.dispatchHost = dispatchHost;
        this.dispatchPort = dispatchPort;
    }

    @Override
    public void run() {
        try {
            // 1. Connexion via le Dispatch
            Socket dispatchSocket = new Socket(dispatchHost, dispatchPort);
            BufferedReader dispatchIn = new BufferedReader(new InputStreamReader(dispatchSocket.getInputStream()));
            String serverInfo = dispatchIn.readLine();
            dispatchSocket.close();

            if (serverInfo == null) return;
            String[] parts = serverInfo.split(" ");
            String targetHost = parts[0];
            int targetPort = Integer.parseInt(parts[1]);

            // 2. Connexion au serveur attribue
            Socket socket = new Socket(targetHost, targetPort);
            PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

            long totalLatency = 0;
            String uniqueId = "ROBOT_" + robotId + "_";

            System.out.println("Robot " + robotId + " commence ses " + numOperations + " operations sur " + targetPort);

            long globalStart = System.currentTimeMillis();

            // 3. Boucle de test (Envoi et attente de reception)
            for (int i = 0; i < numOperations; i++) {
                String expectedText = uniqueId + i;
                
                long reqStart = System.currentTimeMillis();
                out.println("ADDL 0 " + expectedText);

                // On attend que le serveur nous confirme l'ajout (mode PUSH)
                String response;
                while ((response = in.readLine()) != null) {
                    if (response.contains(expectedText)) {
                        break; // Le serveur a bien traite notre ligne
                    }
                }
                long reqEnd = System.currentTimeMillis();
                totalLatency += (reqEnd - reqStart);
            }

            long globalEnd = System.currentTimeMillis();
            long totalTime = globalEnd - globalStart;
            
            // Calcul de la latence moyenne et du debit
            double avgLatency = (double) totalLatency / numOperations;
            double throughput = (numOperations * 1000.0) / totalTime;

            System.out.println("--- Bilan Robot " + robotId + " ---");
            System.out.println("Latence moyenne : " + String.format("%.2f", avgLatency) + " ms");
            System.out.println("Debit : " + String.format("%.2f", throughput) + " operations/sec");

            socket.close();

        } catch (Exception e) {
            System.out.println("Erreur Robot " + robotId + " : " + e.getMessage());
        }
    }

    // Le main permet de lancer plusieurs robots en parallele
    public static void main(String[] args) {
        if (args.length < 2) {
            System.out.println("Usage: java RobotClient <nombre_de_robots> <operations_par_robot>");
            return;
        }

        int numRobots = Integer.parseInt(args[0]);
        int opsPerRobot = Integer.parseInt(args[1]);

        for (int i = 0; i < numRobots; i++) {
            new Thread(new RobotClient(i, opsPerRobot, "127.0.0.1", 7000)).start();
        }
    }
}