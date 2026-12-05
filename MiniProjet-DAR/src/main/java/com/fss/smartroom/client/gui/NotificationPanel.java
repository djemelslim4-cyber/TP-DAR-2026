package com.fss.smartroom.client.gui;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListCellRenderer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.time.LocalTime;

/** Fil des notifications JMS recues en temps reel. */
public class NotificationPanel extends JPanel {

    private final DefaultListModel<String[]> model = new DefaultListModel<>();

    public NotificationPanel() {
        super(new BorderLayout());
        JList<String[]> list = new JList<>(model);
        list.setCellRenderer(new Renderer());
        JScrollPane scroll = new JScrollPane(list);
        scroll.setPreferredSize(new Dimension(320, 100));
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        add(scroll, BorderLayout.CENTER);
        Ui.titled(this, "Notifications (JMS Topic)");
    }

    public void add(String type, String text) {
        model.add(0, new String[]{type, LocalTime.now().withNano(0).toString(), text});
        if (model.size() > 200) {
            model.remove(model.size() - 1);
        }
    }

    static Color colorOf(String type) {
        if (type == null) {
            return Color.DARK_GRAY;
        }
        switch (type) {
            case "CONFIRMED":
            case "PROMOTED":
                return Ui.OK;
            case "CANCEL":
                return new Color(0, 110, 170);
            case "WAITING":
            case "REMINDER":
                return Ui.WAIT;
            case "ALERT":
                return Ui.KO;
            default:
                return Ui.PRIMARY;
        }
    }

    private static class Renderer extends JLabel implements ListCellRenderer<String[]> {
        Renderer() {
            setOpaque(true);
            setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends String[]> list, String[] v, int index,
                                                      boolean selected, boolean focus) {
            setText("<html><b>" + v[0] + "</b> <small>" + v[1] + "</small><br>" + escape(v[2]) + "</html>");
            setForeground(colorOf(v[0]));
            setBackground(selected ? new Color(225, 235, 250) : Color.WHITE);
            setFont(getFont().deriveFont(Font.PLAIN, 12f));
            setPreferredSize(null);
            return this;
        }

        private static String escape(String s) {
            String text = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
            return "<div style='width:240px'>" + text + "</div>";
        }
    }
}
