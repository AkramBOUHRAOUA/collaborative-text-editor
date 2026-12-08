package amu.editor;

import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

public class ServerNode {
    private static final List<String> document = new CopyOnWriteArrayList<>();
    private static final List<PrintWriter> localConnections = new CopyOnWriteArrayList<>();

    private static boolean isMaster = false;
    private static PrintWriter masterOut = null; // Utilise par les pairs pour parler au maitre
    private static int myPort;

    public static void main(String[] args) {
        if (args.length < 1) {
            System.out.println("Veuillez indiquer le port de ce serveur en argument.");
            return;
        }
        myPort = Integer.parseInt(args[0]);
        loadConfig("peers.cfg");

        if (isMaster) {
            new Thread(() -> {
                try {
                    long startTime = System.currentTimeMillis();
                    while (true) {
                        Thread.sleep(15000);

                        long elapsedTime = System.currentTimeMillis() - startTime;
                        if (elapsedTime > 3 * 60 * 1000) { // Au bout de 3 minutes
                            System.out.println("le serveur maitre s'arrete");
                            System.exit(1);
                        }

                        System.out.println("5s...");
                        Thread.sleep(5000);
                        System.out.println("Le maitre reprend.");
                    }
                } catch (InterruptedException e) {
                }
            }).start();
        }

        try (ServerSocket serverSocket = new ServerSocket(myPort)) {
            while (true) {
                Socket socket = serverSocket.accept();
                new Thread(new NodeHandler(socket, false)).start();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static void loadConfig(String configFile) {
        try (BufferedReader br = new BufferedReader(new FileReader(configFile))) {
            String line;
            String masterIp = null;
            int masterPort = -1;

            while ((line = br.readLine()) != null) {
                String[] parts = line.split(" ");
                if (parts.length >= 3 && parts[0].equals("master")) {
                    masterIp = parts[1];
                    masterPort = Integer.parseInt(parts[2]);
                }
            }

            // Si mon port correspond au port du maitre dans le fichier, je suis le maitre
            if (masterPort == myPort) {
                isMaster = true;
                System.out.println("Je suis le serveur MAITRE sur le port " + myPort);
                document.add(" c'est moi le maitre qui gere");
            } else if (masterIp != null) {
                isMaster = false;
                System.out.println("Je suis un PAIR (port " + myPort + "). Connexion au maitre...");
                connectToMaster(masterIp, masterPort);
            }
        } catch (Exception e) {
            System.err.println("Erreur config: " + e.getMessage());
        }
    }

    private static void connectToMaster(String ip, int port) {
        try {
            Socket socket = new Socket(ip, port);
            masterOut = new PrintWriter(socket.getOutputStream(), true);
            // On lance un thread pour ecouter les ordres du Maitre (isConnectionToMaster =
            // true)
            new Thread(new NodeHandler(socket, true)).start();
            masterOut.println("GETD"); // On demande l'etat initial
        } catch (IOException e) {
            System.err.println("Impossible de joindre le maitre.");
        }
    }

    public static void broadcastToLocals(String message) {
        for (PrintWriter writer : localConnections) {
            writer.println(message);
        }
    }

    static class NodeHandler implements Runnable {
        private Socket socket;
        private boolean isConnectionToMaster;
        private PrintWriter out;

        public NodeHandler(Socket socket, boolean isConnectionToMaster) {
            this.socket = socket;
            this.isConnectionToMaster = isConnectionToMaster;
        }

        @Override
        public void run() {
            try {
                BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                out = new PrintWriter(socket.getOutputStream(), true);

                if (!isConnectionToMaster) {
                    localConnections.add(out); // On l'ajoute à nos diffusions
                }

                String request;
                while ((request = in.readLine()) != null) {
                    processRequest(request, out);
                }
            } catch (IOException e) {
            } finally {
                if (out != null)
                    localConnections.remove(out);
            }
        }

        private void processRequest(String request, PrintWriter senderOut) {
            String[] parts = request.split(" ", 3);
            String command = parts[0];

            // LE CŒUR DE LA LOGIQUE MAiTRE/PAIR :
            // Si je suis un PAIR et qu'un client local m'envoie une modif, je transfère au
            // MAiTRE.
            if (!isMaster && !isConnectionToMaster
                    && (command.equals("ADDL") || command.equals("RMVL") || command.equals("MDFL"))) {
                if (masterOut != null)
                    masterOut.println(request);
                return; // Je ne l'applique pas moi-même, j'attends l'ordre du Maitre
            }

            try {
                switch (command) {
                    case "GETD":
                        for (int i = 0; i < document.size(); i++) {
                            senderOut.println("LINE " + i + " " + document.get(i));
                        }
                        senderOut.println("DONE");
                        break;
                    case "ADDL":
                        int idxA = Integer.parseInt(parts[1]);
                        String txtA = parts.length > 2 ? parts[2] : "";
                        if (idxA > document.size())
                            idxA = document.size();
                        document.add(idxA, txtA);

                        if (isMaster)
                            broadcastToLocals(request); // Le maitre valide et ordonne
                        else if (isConnectionToMaster)
                            broadcastToLocals(request); // Le pair reçoit l'ordre et l'applique à ses clients
                        break;
                    case "RMVL":
                        int idxR = Integer.parseInt(parts[1]);
                        if (idxR < document.size())
                            document.remove(idxR);

                        if (isMaster)
                            broadcastToLocals(request);
                        else if (isConnectionToMaster)
                            broadcastToLocals(request);
                        break;
                    case "MDFL":
                        int idxM = Integer.parseInt(parts[1]);
                        String txtM = parts.length > 2 ? parts[2] : "";
                        if (idxM < document.size())
                            document.set(idxM, txtM);

                        if (isMaster)
                            broadcastToLocals(request);
                        else if (isConnectionToMaster)
                            broadcastToLocals(request);
                        break;
                    case "LINE": // Reception lors de la synchro initiale
                        if (isConnectionToMaster) {
                            if (parts.length == 3)
                                document.add(Integer.parseInt(parts[1]), parts[2]);
                            else if (parts.length == 2)
                                document.add("");
                        }
                        break;
                }
            } catch (Exception e) {
                senderOut.println("ERRL " + e.getMessage());
            }
        }
    }
}