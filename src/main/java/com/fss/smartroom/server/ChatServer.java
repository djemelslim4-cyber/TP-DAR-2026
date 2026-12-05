package com.fss.smartroom.server;

import com.fss.smartroom.common.ChatMessage;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Serveur de chat TCP multi-clients (mode connecte).
 * Un thread du pool par client ; les objets ChatMessage sont echanges par
 * serialisation (ObjectInputStream / ObjectOutputStream).
 */
public class ChatServer implements Runnable {

    private final int port;
    private final Map<String, ClientHandler> clients = new ConcurrentHashMap<>();
    private final ExecutorService pool = Executors.newCachedThreadPool();
    private volatile ServerSocket serverSocket;

    public ChatServer(int port) {
        this.port = port;
    }

    @Override
    public void run() {
        try (ServerSocket ss = new ServerSocket(port)) {
            serverSocket = ss;
            ServerMain.log("TCP  Serveur de chat en ecoute sur le port " + port);
            while (!ss.isClosed()) {
                Socket socket = ss.accept();
                pool.execute(new ClientHandler(socket, this));
            }
        } catch (IOException e) {
            if (serverSocket == null || !serverSocket.isClosed()) {
                ServerMain.log("TCP  ! erreur serveur : " + e.getMessage());
            }
        }
    }

    /** Enregistre un utilisateur ; renvoie false si le pseudo est deja connecte. */
    boolean register(String user, ClientHandler handler) {
        if (clients.putIfAbsent(user, handler) != null) {
            return false;
        }
        broadcast(new ChatMessage(ChatMessage.Kind.SYSTEM, "serveur", null, user + " a rejoint le chat"));
        broadcastUsers();
        ServerMain.log("TCP  + " + user + " connecte (" + clients.size() + " en ligne)");
        return true;
    }

    void unregister(String user) {
        if (user != null && clients.remove(user) != null) {
            broadcast(new ChatMessage(ChatMessage.Kind.SYSTEM, "serveur", null, user + " a quitte le chat"));
            broadcastUsers();
            ServerMain.log("TCP  - " + user + " deconnecte (" + clients.size() + " en ligne)");
        }
    }

    void broadcast(ChatMessage msg) {
        for (ClientHandler c : clients.values()) {
            c.send(msg);
        }
    }

    boolean sendPrivate(ChatMessage msg) {
        ClientHandler target = clients.get(msg.getTo());
        if (target == null) {
            return false;
        }
        target.send(msg);
        return true;
    }

    private void broadcastUsers() {
        List<String> names = new ArrayList<>(clients.keySet());
        names.sort(String.CASE_INSENSITIVE_ORDER);
        broadcast(new ChatMessage(ChatMessage.Kind.USERS, "serveur", null, null, names));
    }

    public int connectedCount() {
        return clients.size();
    }

    public void stop() {
        try {
            if (serverSocket != null) {
                serverSocket.close();
            }
        } catch (IOException ignored) {
            // arret
        }
        pool.shutdownNow();
    }
}
