package com.fss.smartroom.client.net;

import com.fss.smartroom.common.ChatMessage;
import com.fss.smartroom.common.Config;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

/** Client du chat TCP : un thread lit en continu les objets ChatMessage envoyes par le serveur. */
public class ChatClient implements AutoCloseable {

    public interface Listener {
        void onMessage(ChatMessage msg);
        void onDisconnected(String reason);
    }

    private final Socket socket;
    private final ObjectOutputStream out;
    private volatile boolean closing;

    public ChatClient(String host, String user, Listener listener) throws IOException {
        socket = new Socket(host, Config.CHAT_PORT);
        out = new ObjectOutputStream(socket.getOutputStream());
        out.flush();
        ObjectInputStream in = new ObjectInputStream(socket.getInputStream());
        send(new ChatMessage(ChatMessage.Kind.HELLO, user, null, null));

        Thread reader = new Thread(() -> {
            try {
                while (true) {
                    listener.onMessage((ChatMessage) in.readObject());
                }
            } catch (IOException | ClassNotFoundException e) {
                if (!closing) {
                    listener.onDisconnected(e.getMessage() == null ? "connexion fermee" : e.getMessage());
                }
            }
        }, "chat-reader");
        reader.setDaemon(true);
        reader.start();
    }

    public void sendPublic(String text) throws IOException {
        send(new ChatMessage(ChatMessage.Kind.PUBLIC, null, null, text));
    }

    public void sendPrivate(String to, String text) throws IOException {
        send(new ChatMessage(ChatMessage.Kind.PRIVATE, null, to, text));
    }

    private synchronized void send(ChatMessage msg) throws IOException {
        out.writeObject(msg);
        out.reset();
        out.flush();
    }

    @Override
    public void close() {
        closing = true;
        try {
            send(new ChatMessage(ChatMessage.Kind.BYE, null, null, null));
        } catch (IOException ignored) {
            // deja ferme
        }
        try {
            socket.close();
        } catch (IOException ignored) {
            // fermeture
        }
    }
}
