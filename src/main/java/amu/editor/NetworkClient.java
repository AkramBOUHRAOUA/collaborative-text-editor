package amu.editor;

import javafx.application.Platform;
import java.io.*;
import java.net.*;

public class NetworkClient {
    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private ClientController controller;

    public NetworkClient(ClientController controller) {
        this.controller = controller;
    }

    public void connect(String host, int port) throws IOException {
        socket = new Socket(host, port);
        out = new PrintWriter(socket.getOutputStream(), true);
        in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

        new Thread(() -> {
            try {
                String response;
                while ((response = in.readLine()) != null) {
                    String finalResponse = response;
                    Platform.runLater(() -> controller.processServerMessage(finalResponse));
                }
            } catch (IOException e) {
                System.out.println("Connexion au serveur perdue.");
            }
        }).start();
    }

    public void connectViaDispatch(String dispatchHost, int dispatchPort) throws IOException {
        // 1. On interroge le Dispatch
        Socket dispatchSocket = new Socket(dispatchHost, dispatchPort);
        BufferedReader dispatchIn = new BufferedReader(new InputStreamReader(dispatchSocket.getInputStream()));
        
        String serverInfo = dispatchIn.readLine();
        dispatchSocket.close(); // On ferme la connexion au dispatch
        
        if (serverInfo == null) {
            throw new IOException("Le dispatch n'a renvoye aucun serveur");
        }
        
        String[] parts = serverInfo.split(" ");
        String targetHost = parts[0];
        int targetPort = Integer.parseInt(parts[1]);
        
        System.out.println("Le Dispatch m'a redirige vers : " + targetHost + ":" + targetPort);
        
        // 3. On se connecte au vrai serveur
        connect(targetHost, targetPort);
    }

    public void getDocument() {
        out.println("GETD");
    }

    public void addLine(int index, String text) {
        out.println("ADDL " + index + " " + text);
    }

    public void modifyLine(int index, String text) {
        out.println("MDFL " + index + " " + text);
    }

    public void removeLine(int index) {
        out.println("RMVL " + index);
    }
}