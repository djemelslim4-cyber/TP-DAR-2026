package com.fss.smartroom.server;

import com.fss.smartroom.common.ChatMessage;

import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

/** Gere un client du chat dans son propre thread. */
class ClientHandler implements Runnable {

    private final Socket socket;
    private final ChatServer server;
    private ObjectOutputStream out;
    private String user;

    ClientHandler(Socket socket, ChatServer server) {
        this.socket = socket;
        this.server = server;
    }

    @Override
    public void run() {
        try (Socket s = socket) {
            out = new ObjectOutputStream(s.getOutputStream());
            out.flush();
            ObjectInputStream in = new ObjectInputStream(s.getInputStream());

            ChatMessage hello = (ChatMessage) in.readObject();
            if (hello.getKind() != ChatMessage.Kind.HELLO || hello.getFrom() == null || hello.getFrom().trim().isEmpty()) {
                send(new ChatMessage(ChatMessage.Kind.SYSTEM, "serveur", null, "Protocole invalide"));
                return;
            }
            if (!server.register(hello.getFrom().trim(), this)) {
                send(new ChatMessage(ChatMessage.Kind.SYSTEM, "serveur", null,
                        "Pseudo deja utilise : " + hello.getFrom()));
                return;
            }
            user = hello.getFrom().trim();

            while (true) {
                ChatMessage msg = (ChatMessage) in.readObject();
                if (msg.getKind() == ChatMessage.Kind.BYE) {
                    break;
                }
                if (msg.getKind() == ChatMessage.Kind.PRIVATE) {
                    ChatMessage pm = new ChatMessage(ChatMessage.Kind.PRIVATE, user, msg.getTo(), msg.getContent());
                    if (server.sendPrivate(pm)) {
                        send(pm); // copie pour l'expediteur
                    } else {
                        send(new ChatMessage(ChatMessage.Kind.SYSTEM, "serveur", user,
                                msg.getTo() + " n'est pas connecte"));
                    }
                } else if (msg.getKind() == ChatMessage.Kind.PUBLIC) {
                    server.broadcast(new ChatMessage(ChatMessage.Kind.PUBLIC, user, null, msg.getContent()));
                }
            }
        } catch (EOFException e) {
            // le client a ferme la connexion
        } catch (IOException | ClassNotFoundException e) {
            ServerMain.log("TCP  ! " + (user == null ? "client" : user) + " : " + e.getMessage());
        } finally {
            server.unregister(user);
        }
    }

    /** Plusieurs threads peuvent ecrire vers ce client : l'ecriture est synchronisee. */
    synchronized void send(ChatMessage msg) {
        try {
            out.writeObject(msg);
            out.reset();
            out.flush();
        } catch (IOException e) {
            // client deja deconnecte : ignore, le thread de lecture fera le menage
        }
    }
}
