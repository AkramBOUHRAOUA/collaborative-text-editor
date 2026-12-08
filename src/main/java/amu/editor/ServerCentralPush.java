package amu.editor;

import java.io.*;
import java.net.*;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class ServerCentralPush {
    private static final List<String> document = new CopyOnWriteArrayList<>();
    private static final List<PrintWriter> clients = new CopyOnWriteArrayList<>();

    public static void main(String[] args) {
        int port = 8080;
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("Serveur PUSH demarre sur le port " + port);
            while (true) {
                Socket clientSocket = serverSocket.accept();
                new Thread(new ClientHandler(clientSocket)).start();
            }
        } catch (IOException e) {
            System.out.println("Erreur serveur: " + e.getMessage());
        }
    }

    private static void broadcast(String message) {
        for (PrintWriter client : clients) {
            client.println(message);
        }
    }

    private static class ClientHandler implements Runnable {
        private final Socket socket;

        public ClientHandler(Socket socket) {
            this.socket = socket;
        }

        @Override
        public void run() {
            PrintWriter out = null;
            try (BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
                out = new PrintWriter(socket.getOutputStream(), true);
                clients.add(out);

                String request;
                while ((request = in.readLine()) != null) {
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
                            if (parts.length >= 3) {
                                int index = Integer.parseInt(parts[1]);
                                String text = parts[2];
                                if (index >= 0 && index <= document.size()) {
                                    document.add(index, text);
                                    broadcast("ADDL " + index + " " + text);
                                }
                            }
                            break;
                        case "MDFL":
                            if (parts.length >= 3) {
                                int index = Integer.parseInt(parts[1]);
                                String text = parts[2];
                                if (index >= 0 && index < document.size()) {
                                    document.set(index, text);
                                    broadcast("MDFL " + index + " " + text);
                                }
                            }
                            break;
                        case "RMVL":
                            if (parts.length >= 2) {
                                int index = Integer.parseInt(parts[1]);
                                if (index >= 0 && index < document.size()) {
                                    document.remove(index);
                                    broadcast("RMVL " + index);
                                }
                            }
                            break;
                    }
                }
            } catch (IOException e) {
                // Client deconnecte
            } finally {
                if (out != null) clients.remove(out);
            }
        }
    }
}