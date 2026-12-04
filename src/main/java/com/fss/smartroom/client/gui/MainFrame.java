package com.fss.smartroom.client.gui;

import com.fss.smartroom.client.Session;
import com.fss.smartroom.client.net.NotificationSubscriber;
import com.fss.smartroom.common.Config;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/** Fenetre principale : onglets fonctionnels + fil de notifications JMS. */
public class MainFrame extends JFrame {

    private final Session session;
    private final SearchPanel search;
    private final MyReservationsPanel mine;
    private final PlanningPanel planning;
    private final DashboardPanel dashboard;
    private final ChatPanel chat;
    private final NotificationPanel notifications = new NotificationPanel();
    private NotificationSubscriber subscriber;

    public MainFrame(Session session) {
        super("SmartRoom FSS - " + session.getUser() + " @ " + session.getHost());
        this.session = session;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        mine = new MyReservationsPanel(session, this::refreshAll);
        search = new SearchPanel(session, this::refreshAll);
        planning = new PlanningPanel(session);
        dashboard = new DashboardPanel(session);
        chat = new ChatPanel(session);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Rechercher & reserver", search);
        tabs.addTab("Mes reservations", mine);
        tabs.addTab("Planning des salles", planning);
        tabs.addTab("Tableau de bord", dashboard);
        tabs.addTab("Chat", chat);

        JLabel header = new JLabel("  SmartRoom FSS  |  connecte en tant que " + session.getUser()
                + "  |  RMI + JNDI + JMS + Sockets TCP");
        header.setOpaque(true);
        header.setBackground(Ui.PRIMARY);
        header.setForeground(Color.WHITE);
        header.setFont(header.getFont().deriveFont(Font.BOLD, 14f));
        header.setBorder(BorderFactory.createEmptyBorder(8, 4, 8, 4));

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, tabs, notifications);
        split.setResizeWeight(0.75);

        JPanel root = new JPanel(new BorderLayout());
        root.add(header, BorderLayout.NORTH);
        root.add(split, BorderLayout.CENTER);
        setContentPane(root);
        setSize(1280, 720);
        setLocationRelativeTo(null);

        subscribe();
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                chat.close();
                if (subscriber != null) {
                    subscriber.close();
                }
                System.exit(0);
            }
        });
    }

    private void subscribe() {
        try {
            subscriber = new NotificationSubscriber(session.getHost(), session.getUser(),
                    (type, text, roomId) -> SwingUtilities.invokeLater(() -> onNotification(type, text)));
            notifications.add("INFO", "Abonne au Topic " + Config.EVENTS_TOPIC + " via JNDI");
        } catch (Exception e) {
            notifications.add("ALERT", "Notifications JMS indisponibles : " + e.getMessage());
        }
    }

    /** Reaction aux evenements : rafraichissement des vues et toast pour les messages personnels. */
    private void onNotification(String type, String text) {
        notifications.add(type, text);
        if ("CONFIRMED".equals(type) || "PROMOTED".equals(type) || "REMINDER".equals(type)
                || "WAITING".equals(type)) {
            Toast.show(this, type, text);
        }
        if (!"REMINDER".equals(type)) {
            refreshAll();
        }
    }

    private void refreshAll() {
        mine.refresh();
        search.refresh();
        planning.refresh();
        dashboard.refresh();
    }
}
