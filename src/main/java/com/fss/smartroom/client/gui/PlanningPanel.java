package com.fss.smartroom.client.gui;

import com.fss.smartroom.client.Session;
import com.fss.smartroom.common.Reservation;
import com.fss.smartroom.common.Room;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Planning visuel d'une salle sur une journee (frise 8h-20h dessinee en Java2D). */
public class PlanningPanel extends JPanel {

    private final Session session;
    private final JComboBox<Room> roomBox = new JComboBox<>();
    private final JSpinner date = Ui.dateSpinner();
    private final Timeline timeline = new Timeline();

    public PlanningPanel(Session session) {
        super(new BorderLayout(8, 8));
        this.session = session;
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Salle :"));
        top.add(roomBox);
        top.add(new JLabel("Date :"));
        top.add(date);
        JButton show = new JButton("Afficher le planning");
        top.add(show);
        add(top, BorderLayout.NORTH);
        add(timeline, BorderLayout.CENTER);
        show.addActionListener(e -> refresh());
        roomBox.addActionListener(e -> refresh());
        Ui.async(this, () -> session.getService().listRooms(), rooms -> {
            rooms.forEach(roomBox::addItem);
        });
    }

    public void refresh() {
        Room room = (Room) roomBox.getSelectedItem();
        if (room == null) {
            return;
        }
        LocalDate d = Ui.dateOf(date);
        Ui.async(this, () -> session.getService().planning(room.getId(), d), list -> {
            timeline.show(room.getName() + " - " + d, list, session.getUser());
        });
    }

    /** Composant de dessin : une barre horaire avec les creneaux occupes. */
    private static class Timeline extends JPanel {
        private String title = "Choisissez une salle";
        private List<Reservation> items = new ArrayList<>();
        private String me = "";

        Timeline() {
            setPreferredSize(new Dimension(800, 260));
            setBackground(Color.WHITE);
        }

        void show(String title, List<Reservation> items, String me) {
            this.title = title;
            this.items = items;
            this.me = me;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0;
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int left = 40;
            int right = getWidth() - 40;
            int top = 70;
            int height = 70;
            double perMinute = (right - left) / (12.0 * 60);

            g.setColor(Ui.PRIMARY);
            g.setFont(Ui.TITLE);
            g.drawString(title, left, 35);

            g.setColor(new Color(235, 245, 235));
            g.fillRect(left, top, right - left, height);
            for (Reservation r : items) {
                int x1 = left + (int) ((r.getStart().toSecondOfDay() / 60 - 480) * perMinute);
                int x2 = left + (int) ((r.getEnd().toSecondOfDay() / 60 - 480) * perMinute);
                g.setColor(r.getUser().equalsIgnoreCase(me) ? Ui.ACCENT : Ui.KO);
                g.fillRoundRect(x1, top, x2 - x1, height, 10, 10);
                g.setColor(Color.WHITE);
                g.setFont(g.getFont().deriveFont(11f));
                g.drawString(r.getUser(), x1 + 4, top + 20);
                g.drawString(r.getStart() + "-" + r.getEnd(), x1 + 4, top + 38);
                g.drawString(r.getPurpose(), x1 + 4, top + 56);
            }
            g.setColor(Color.GRAY);
            g.setStroke(new BasicStroke(1f));
            g.drawRect(left, top, right - left, height);
            g.setFont(g.getFont().deriveFont(11f));
            for (int h = 8; h <= 20; h++) {
                int x = left + (int) ((h - 8) * 60 * perMinute);
                g.drawLine(x, top + height, x, top + height + 6);
                g.drawString(h + "h", x - 8, top + height + 20);
            }
            int ly = top + height + 50;
            legend(g, left, ly, new Color(235, 245, 235), "Libre");
            legend(g, left + 110, ly, Ui.KO, "Occupe");
            legend(g, left + 230, ly, Ui.ACCENT, "Mes reservations");
            g.setColor(Color.DARK_GRAY);
            g.drawString(items.size() + " reservation(s) confirmee(s)", left, ly + 35);
        }

        private void legend(Graphics2D g, int x, int y, Color c, String label) {
            g.setColor(c);
            g.fillRect(x, y - 11, 14, 14);
            g.setColor(Color.GRAY);
            g.drawRect(x, y - 11, 14, 14);
            g.setColor(Color.DARK_GRAY);
            g.drawString(label, x + 20, y);
        }
    }
}
