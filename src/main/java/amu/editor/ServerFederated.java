package amu.editor;

import java.io.*;
import java.net.*;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class ServerFederated {
    private static final List<String> document = new CopyOnWriteArrayList<>();
    private static final List<PrintWriter> localClients = new CopyOnWriteArrayList<>();
    private static final List<PrintWriter> peerServers = new CopyOnWriteArrayList<>();

    public static void main(String[] args) {
        if (args.length < 1) {
            System.out.println("Usage: java ServerFederated <mon_port> [port_peer1] [port_peer2] ...");
            return;
        }

        int myPort = Integer.parseInt(args[0]);

        new Thread(() -> startServer(myPort)).start();

        for (int i = 1; i < args.length; i++) {
            int peerPort = Integer.parseInt(args[i]);
            connectToPeer("127.0.0.1", peerPort);
        }
    }

    private static void startServer(int port) {
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("Serveur federe demarre sur le port " + port);
            while (true) {
                Socket socket = serverSocket.accept();
                new Thread(new ClientHandler(socket)).start();
            }
        } catch (IOException e) {
            System.out.println("Erreur serveur: " + e.getMessage());
        }
    }

    private static void connectToPeer(String host, int port) {
        new Thread(() -> {
            try {
                Thread.sleep(2000); // Laisse le temps a l'autre serveur de demarrer
                Socket socket = new Socket(host, port);
                PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                
                out.println("IAM SERVER");
                peerServers.add(out);
                
                System.out.println("Connecte au serveur pair sur le port " + port);
                
                BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                String request;
                while ((request = in.readLine()) != null) {
                    String[] parts = request.split(" ", 3);
                    String command = parts[0];
                    
                    // Si le pair nous previent d'une modification
                    if (command.equals("ADDL") || command.equals("MDFL") || command.equals("RMVL")) {
                        processModification(command, parts);
                        broadcastToClients(request); // On previent NOS clients
                    }
                }
                
            } catch (Exception e) {
                System.out.println("Liaison avec le pair " + port + " perdue.");
            }
        }).start();
    }

    private static void broadcastToClients(String message) {
        for (PrintWriter client : localClients) {
            client.println(message);
        }
    }

    private static void broadcastToPeers(String message) {
        for (PrintWriter peer : peerServers) {
            peer.println(message);
        }
    }

    private static void processModification(String command, String[] parts) {
        if (parts.length < 2) return;
        int index = Integer.parseInt(parts[1]);
        
        if (command.equals("ADDL") && parts.length >= 3) {
            if (index >= 0 && index <= document.size()) document.add(index, parts[2]);
        } else if (command.equals("MDFL") && parts.length >= 3) {
            if (index >= 0 && index < document.size()) document.set(index, parts[2]);
        } else if (command.equals("RMVL")) {
            if (index >= 0 && index < document.size()) document.remove(index);
        }
    }

    private static class ClientHandler implements Runnable {
        private final Socket socket;
        private boolean isPeerServer = false;

        public ClientHandler(Socket socket) {
            this.socket = socket;
        }

        @Override
        public void run() {
            PrintWriter out = null;
            try (BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
                out = new PrintWriter(socket.getOutputStream(), true);
                
                String request;
                while ((request = in.readLine()) != null) {
                    
                    if (request.equals("IAM SERVER")) {
                        isPeerServer = true;
                        peerServers.add(out);
                        continue;
                    }

                    if (!isPeerServer && !localClients.contains(out)) {
                        localClients.add(out);
                    }

                    String[] parts = request.split(" ", 3);
                    String command = parts[0];

                    switch (command) {
                        case "GETD":
                            for (int i = 0; i < document.size(); i++) {
                                out.println("LINE " + i + " " + document.get(i));
                            }
                            out.println("DONE");
                            break;
                        case "ADDL":
                        case "MDFL":
                        case "RMVL":
                            processModification(command, parts);
                            broadcastToClients(request);
                            
                            // On ne transmet aux autres serveurs que si ca vient d'un vrai client
                            if (!isPeerServer) {
                                broadcastToPeers(request);
                            }
                            break;
                    }
                }
            } catch (IOException e) {
                // Client ou serveur deconnecte
            } finally {
                if (out != null) {
                    localClients.remove(out);
                    peerServers.remove(out);
                }
            }
        }
    }
}