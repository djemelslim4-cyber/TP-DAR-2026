package com.fss.smartroom.client.gui;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JWindow;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Window;

/** Petite fenetre ephemere en bas a droite pour les notifications personnelles. */
final class Toast {

    private Toast() { }

    static void show(Window owner, String type, String text) {
        JWindow w = new JWindow(owner);
        JLabel label = new JLabel("<html><b>" + type + "</b><br><div style='width:260px'>"
                + text.replace("<", "&lt;") + "</div></html>");
        label.setOpaque(true);
        label.setBackground(new Color(255, 255, 240));
        label.setForeground(NotificationPanel.colorOf(type));
        label.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(NotificationPanel.colorOf(type), 2),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));
        w.add(label);
        w.pack();
        w.setLocation(owner.getX() + owner.getWidth() - w.getWidth() - 20,
                owner.getY() + owner.getHeight() - w.getHeight() - 20);
        w.setVisible(true);
        Timer t = new Timer(5000, e -> w.dispose());
        t.setRepeats(false);
        t.start();
    }
}
