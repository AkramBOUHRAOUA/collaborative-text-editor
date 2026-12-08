package amu.editor;

import java.io.*;
import java.net.*;
import java.util.ArrayList;
import java.util.List;

public class ServerDispatch {
    private static final List<String> availableServers = new ArrayList<>();
    private static int nextServerIndex = 0;

    public static void main(String[] args) {
        int dispatchPort = 7000; // Port par défaut du Dispatch
        
        // 1. Lire la liste des serveurs depuis peers.cfg
        try (BufferedReader br = new BufferedReader(new FileReader("peers.cfg"))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split(" ");
                if (parts.length >= 3) {
                    // On stocke sous la forme "IP PORT"
                    availableServers.add(parts[1] + " " + parts[2]); 
                }
            }
        } catch (IOException e) {
            System.err.println("Erreur lecture peers.cfg");
            return;
        }

        // 2. Écouter les requêtes des clients
        try (ServerSocket serverSocket = new ServerSocket(dispatchPort)) {
            System.out.println("ServerDispatch démarré sur le port " + dispatchPort);
            while (true) {
                Socket clientSocket = serverSocket.accept();
                handleClient(clientSocket);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static void handleClient(Socket clientSocket) {
        try (PrintWriter out = new PrintWriter(clientSocket.getOutputStream(), true)) {
            // Algorithme Round-Robin pour répartir la charge
            String serverAddress = availableServers.get(nextServerIndex);
            nextServerIndex = (nextServerIndex + 1) % availableServers.size();
            
            // On renvoie l'adresse et on ferme la connexion
            out.println(serverAddress); 
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}