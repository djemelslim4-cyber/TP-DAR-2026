package com.fss.smartroom.client;

import com.fss.smartroom.client.gui.LoginDialog;
import com.fss.smartroom.client.gui.MainFrame;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** Point d'entree du client graphique Swing. Usage : ClientMain [adresseServeur] */
public final class ClientMain {

    private ClientMain() { }

    public static void main(String[] args) {
        String defaultHost = args.length > 0 ? args[0] : "localhost";
        SwingUtilities.invokeLater(() -> {
            try {
                for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                    if ("Nimbus".equals(info.getName())) {
                        UIManager.setLookAndFeel(info.getClassName());
                    }
                }
            } catch (Exception ignored) {
                // look & feel par defaut
            }
            LoginDialog login = new LoginDialog(defaultHost);
            login.setVisible(true);
            if (login.getSession() != null) {
                new MainFrame(login.getSession()).setVisible(true);
            } else {
                System.exit(0);
            }
        });
    }
}
