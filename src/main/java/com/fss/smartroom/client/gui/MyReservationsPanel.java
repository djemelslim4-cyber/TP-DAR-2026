package com.fss.smartroom.client.gui;

import com.fss.smartroom.client.Session;
import com.fss.smartroom.common.Reservation;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;

/** Liste des reservations de l'utilisateur, avec annulation (RMI cancel). */
public class MyReservationsPanel extends JPanel {

    private final Session session;
    private final Runnable onChange;
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"N°", "Salle", "Date", "Debut", "Fin", "Motif", "Statut"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);

    public MyReservationsPanel(Session session, Runnable onChange) {
        super(new BorderLayout(8, 8));
        this.session = session;
        this.onChange = onChange;
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        table.setRowHeight(24);
        table.getColumnModel().getColumn(6).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean f, int r, int c) {
                Component comp = super.getTableCellRendererComponent(t, v, sel, f, r, c);
                if (!sel) {
                    String s = String.valueOf(v);
                    comp.setForeground(s.equals("CONFIRMED") ? Ui.OK : s.equals("WAITING") ? Ui.WAIT : Ui.KO);
                }
                return comp;
            }
        });
        JButton refresh = new JButton("Actualiser");
        JButton cancel = new JButton("Annuler la reservation");
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        actions.add(refresh);
        actions.add(cancel);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(actions, BorderLayout.SOUTH);
        refresh.addActionListener(e -> refresh());
        cancel.addActionListener(e -> cancelSelected());
        refresh();
    }

    public void refresh() {
        Ui.async(this, () -> session.getService().myReservations(session.getUser()), list -> {
            model.setRowCount(0);
            for (Reservation r : list) {
                model.addRow(new Object[]{r.getId(), r.getRoomName(), r.getDate(), r.getStart(), r.getEnd(),
                        r.getPurpose(), r.getStatus()});
            }
        });
    }

    private void cancelSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Selectionnez une reservation.");
            return;
        }
        long id = ((Number) model.getValueAt(row, 0)).longValue();
        if (JOptionPane.showConfirmDialog(this, "Annuler la reservation #" + id + " ?", "Confirmation",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        Ui.async(this, () -> session.getService().cancel(session.getUser(), id), ok -> {
            if (!ok) {
                JOptionPane.showMessageDialog(this, "Annulation impossible (deja annulee ?)");
            }
            refresh();
            onChange.run();
        });
    }
}
