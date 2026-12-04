package com.fss.smartroom.client.gui;

import com.fss.smartroom.client.Session;
import com.fss.smartroom.client.net.ServerGateway;
import com.fss.smartroom.common.ReservationService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/** Fenetre de connexion : pseudo + adresse du serveur, test via RMI hello(). */
public class LoginDialog extends JDialog {

    private final JTextField userField = new JTextField(System.getProperty("user.name"), 16);
    private final JTextField hostField;
    private final JLabel status = new JLabel(" ");
    private final JButton connect = new JButton("Se connecter");
    private Session session;

    public LoginDialog(String defaultHost) {
        super((java.awt.Frame) null, "SmartRoom FSS - Connexion", true);
        hostField = new JTextField(defaultHost, 16);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JLabel title = new JLabel("SmartRoom FSS", SwingConstants.CENTER);
        title.setFont(Ui.TITLE.deriveFont(22f));
        title.setForeground(Ui.PRIMARY);
        JLabel subtitle = new JLabel("Reservation repartie de salles et equipements", SwingConstants.CENTER);

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 5, 5, 5);
        c.anchor = GridBagConstraints.WEST;
        c.gridx = 0; c.gridy = 0; form.add(new JLabel("Utilisateur :"), c);
        c.gridx = 1; form.add(userField, c);
        c.gridx = 0; c.gridy = 1; form.add(new JLabel("Serveur (IP) :"), c);
        c.gridx = 1; form.add(hostField, c);
        c.gridx = 0; c.gridy = 2; c.gridwidth = 2; c.anchor = GridBagConstraints.CENTER; form.add(connect, c);
        c.gridy = 3; form.add(status, c);

        JPanel header = new JPanel(new BorderLayout());
        header.add(title, BorderLayout.CENTER);
        header.add(subtitle, BorderLayout.SOUTH);

        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));
        root.add(header, BorderLayout.NORTH);
        root.add(form, BorderLayout.CENTER);
        setContentPane(root);

        connect.addActionListener(e -> doConnect());
        getRootPane().setDefaultButton(connect);
        pack();
        setLocationRelativeTo(null);
    }

    private void doConnect() {
        String user = userField.getText().trim();
        String host = hostField.getText().trim();
        if (user.isEmpty() || !user.matches("[\\p{L}0-9_.-]{2,20}")) {
            status.setText("Pseudo invalide (2-20 caracteres, sans espace)");
            return;
        }
        connect.setEnabled(false);
        status.setText("Lookup JNDI rmi://" + host + " ...");
        new SwingWorker<ReservationService, Void>() {
            private String welcome;

            @Override
            protected ReservationService doInBackground() throws Exception {
                ReservationService svc = ServerGateway.lookup(host);
                welcome = svc.hello(user);
                return svc;
            }

            @Override
            protected void done() {
                try {
                    session = new Session(user, host, get());
                    status.setText(welcome);
                    dispose();
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    status.setText("<html>Connexion impossible : " + cause.getClass().getSimpleName()
                            + "<br>Le serveur est-il demarre ?</html>");
                    connect.setEnabled(true);
                    pack();
                }
            }
        }.execute();
    }

    public Session getSession() {
        return session;
    }
}
