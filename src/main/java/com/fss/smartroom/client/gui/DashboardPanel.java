package com.fss.smartroom.client.gui;

import com.fss.smartroom.client.Session;
import com.fss.smartroom.common.Stats;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.util.Map;

/** Tableau de bord : indicateurs + histogramme des heures reservees et occupation du jour. */
public class DashboardPanel extends JPanel {

    private final Session session;
    private final JLabel confirmed = kpi();
    private final JLabel waiting = kpi();
    private final JLabel cancelled = kpi();
    private final JLabel online = kpi();
    private final Chart hours = new Chart("Heures reservees par salle", false);
    private final Chart occupancy = new Chart("Taux d'occupation aujourd'hui (8h-20h)", true);

    public DashboardPanel(Session session) {
        super(new BorderLayout(8, 8));
        this.session = session;
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        JPanel kpis = new JPanel(new GridLayout(1, 4, 10, 10));
        kpis.add(card("Confirmees", confirmed, Ui.OK));
        kpis.add(card("En attente", waiting, Ui.WAIT));
        kpis.add(card("Annulees", cancelled, Ui.KO));
        kpis.add(card("En ligne (chat TCP)", online, Ui.PRIMARY));
        JPanel charts = new JPanel(new GridLayout(1, 2, 10, 10));
        charts.add(hours);
        charts.add(occupancy);
        JButton refresh = new JButton("Actualiser");
        JPanel south = new JPanel(new FlowLayout(FlowLayout.LEFT));
        south.add(refresh);
        add(kpis, BorderLayout.NORTH);
        add(charts, BorderLayout.CENTER);
        add(south, BorderLayout.SOUTH);
        refresh.addActionListener(e -> refresh());
        refresh();
    }

    private static JLabel kpi() {
        JLabel l = new JLabel("-", JLabel.CENTER);
        l.setFont(new Font("SansSerif", Font.BOLD, 28));
        return l;
    }

    private static JPanel card(String title, JLabel value, Color color) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBorder(BorderFactory.createMatteBorder(0, 0, 4, 0, color));
        JLabel t = new JLabel(title, JLabel.CENTER);
        value.setForeground(color);
        p.add(t, BorderLayout.NORTH);
        p.add(value, BorderLayout.CENTER);
        return p;
    }

    public void refresh() {
        Ui.async(this, () -> session.getService().stats(), (Stats s) -> {
            confirmed.setText(String.valueOf(s.confirmed));
            waiting.setText(String.valueOf(s.waiting));
            cancelled.setText(String.valueOf(s.cancelled));
            online.setText(String.valueOf(s.connectedChatUsers));
            hours.setData(s.hoursPerRoom);
            occupancy.setData(s.todayOccupancy);
        });
    }

    /** Histogramme horizontal minimaliste dessine en Java2D. */
    private static class Chart extends JPanel {
        private final String title;
        private final boolean percent;
        private Map<String, Double> data;

        Chart(String title, boolean percent) {
            this.title = title;
            this.percent = percent;
            setBackground(Color.WHITE);
            setBorder(BorderFactory.createLineBorder(new Color(220, 220, 220)));
        }

        void setData(Map<String, Double> data) {
            this.data = data;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0;
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(Ui.PRIMARY);
            g.setFont(new Font("SansSerif", Font.BOLD, 13));
            g.drawString(title, 12, 22);
            if (data == null || data.isEmpty()) {
                return;
            }
            double max = percent ? 1.0 : Math.max(1.0, data.values().stream().mapToDouble(Double::doubleValue).max().orElse(1));
            int labelW = 120;
            int barMax = getWidth() - labelW - 70;
            int rowH = Math.max(16, Math.min(28, (getHeight() - 45) / data.size()));
            int y = 40;
            g.setFont(new Font("SansSerif", Font.PLAIN, 11));
            for (Map.Entry<String, Double> e : data.entrySet()) {
                g.setColor(Color.DARK_GRAY);
                g.drawString(e.getKey(), 10, y + rowH / 2 + 4);
                int w = (int) (barMax * Math.min(1.0, e.getValue() / max));
                g.setColor(new Color(0, 90, 160));
                g.fillRoundRect(labelW, y + 3, Math.max(w, 1), rowH - 6, 6, 6);
                g.setColor(Color.DARK_GRAY);
                String v = percent ? Math.round(e.getValue() * 100) + " %" : String.format("%.1f h", e.getValue());
                g.drawString(v, labelW + w + 6, y + rowH / 2 + 4);
                y += rowH;
            }
        }
    }
}
