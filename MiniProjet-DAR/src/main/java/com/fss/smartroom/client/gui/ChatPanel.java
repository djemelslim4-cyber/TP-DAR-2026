package com.fss.smartroom.client.gui;

import com.fss.smartroom.client.Session;
import com.fss.smartroom.client.net.ChatClient;
import com.fss.smartroom.common.ChatMessage;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.JTextPane;
import javax.swing.SwingUtilities;
import javax.swing.text.BadLocationException;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;

/**
 * Messagerie instantanee entre utilisateurs (Socket TCP).
 * Double-clic sur un utilisateur pour lui ecrire en prive.
 */
public class ChatPanel extends JPanel implements ChatClient.Listener {

    private final Session session;
    private final JTextPane messages = new JTextPane();
    private final DefaultListModel<String> usersModel = new DefaultListModel<>();
    private final JList<String> users = new JList<>(usersModel);
    private final JTextField input = new JTextField();
    private final JLabel target = new JLabel("A : tout le monde");
    private final JButton reconnect = new JButton("Se connecter au chat");
    private String privateTarget;
    private ChatClient client;

    public ChatPanel(Session session) {
        super(new BorderLayout(8, 8));
        this.session = session;
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        messages.setEditable(false);
        JScrollPane usersScroll = new JScrollPane(users);
        usersScroll.setPreferredSize(new Dimension(170, 100));
        Ui.titled(usersScroll, "En ligne");

        JButton send = new JButton("Envoyer");
        JButton toAll = new JButton("Public");
        JPanel bottom = new JPanel(new BorderLayout(5, 5));
        JPanel left = new JPanel(new BorderLayout(5, 5));
        left.add(target, BorderLayout.WEST);
        left.add(toAll, BorderLayout.EAST);
        bottom.add(left, BorderLayout.WEST);
        bottom.add(input, BorderLayout.CENTER);
        bottom.add(send, BorderLayout.EAST);

        JPanel top = new JPanel(new BorderLayout());
        top.add(new JLabel("Chat TCP (ObjectStreams) - port 5050"), BorderLayout.WEST);
        top.add(reconnect, BorderLayout.EAST);

        add(top, BorderLayout.NORTH);
        add(new JScrollPane(messages), BorderLayout.CENTER);
        add(usersScroll, BorderLayout.EAST);
        add(bottom, BorderLayout.SOUTH);

        send.addActionListener(e -> send());
        input.addActionListener(e -> send());
        toAll.addActionListener(e -> setTarget(null));
        reconnect.addActionListener(e -> connect());
        users.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && users.getSelectedValue() != null
                        && !users.getSelectedValue().equals(session.getUser())) {
                    setTarget(users.getSelectedValue());
                }
            }
        });
        connect();
    }

    private void connect() {
        try {
            client = new ChatClient(session.getHost(), session.getUser(), this);
            reconnect.setVisible(false);
            append("[systeme] connecte au serveur de chat", Color.GRAY, false);
        } catch (IOException e) {
            append("[systeme] chat indisponible : " + e.getMessage(), Ui.KO, false);
            reconnect.setVisible(true);
        }
    }

    private void setTarget(String user) {
        privateTarget = user;
        target.setText(user == null ? "A : tout le monde" : "A : " + user + " (prive)");
        input.requestFocusInWindow();
    }

    private void send() {
        String text = input.getText().trim();
        if (text.isEmpty() || client == null) {
            return;
        }
        try {
            if (privateTarget == null) {
                client.sendPublic(text);
            } else {
                client.sendPrivate(privateTarget, text);
            }
            input.setText("");
        } catch (IOException e) {
            append("[systeme] envoi impossible : " + e.getMessage(), Ui.KO, false);
        }
    }

    @Override
    public void onMessage(ChatMessage m) {
        SwingUtilities.invokeLater(() -> {
            switch (m.getKind()) {
                case USERS:
                    usersModel.clear();
                    m.getUsers().forEach(usersModel::addElement);
                    break;
                case SYSTEM:
                    append("[" + m.getTime() + "] " + m.getContent(), Color.GRAY, false);
                    break;
                case PRIVATE:
                    String who = m.getFrom().equals(session.getUser()) ? "moi -> " + m.getTo() : m.getFrom() + " -> moi";
                    append("[" + m.getTime() + "] (prive) " + who + " : " + m.getContent(), new Color(128, 0, 128), true);
                    break;
                default:
                    boolean mine = m.getFrom().equals(session.getUser());
                    append("[" + m.getTime() + "] " + m.getFrom() + " : " + m.getContent(),
                            mine ? Ui.PRIMARY : Color.BLACK, mine);
            }
        });
    }

    @Override
    public void onDisconnected(String reason) {
        SwingUtilities.invokeLater(() -> {
            append("[systeme] deconnecte du chat : " + reason, Ui.KO, false);
            usersModel.clear();
            reconnect.setVisible(true);
        });
    }

    private void append(String text, Color color, boolean bold) {
        StyledDocument doc = messages.getStyledDocument();
        SimpleAttributeSet attrs = new SimpleAttributeSet();
        StyleConstants.setForeground(attrs, color);
        StyleConstants.setBold(attrs, bold);
        try {
            doc.insertString(doc.getLength(), text + "\n", attrs);
            messages.setCaretPosition(doc.getLength());
        } catch (BadLocationException ignored) {
            // ne doit pas arriver
        }
    }

    public void close() {
        if (client != null) {
            client.close();
        }
    }
}
