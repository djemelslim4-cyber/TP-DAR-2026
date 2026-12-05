package com.fss.smartroom.client.gui;

import com.fss.smartroom.client.Session;
import com.fss.smartroom.common.Reservation;
import com.fss.smartroom.common.ReservationConflictException;
import com.fss.smartroom.common.Room;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutionException;

/**
 * Recherche multicritere + reservation. En cas de conflit, le serveur renvoie
 * des salles alternatives et l'utilisateur peut aussi rejoindre la liste d'attente.
 */
public class SearchPanel extends JPanel {

    private static final String[] EQUIPMENTS = {"Projecteur", "PC", "Visio", "Tableau interactif", "Micro", "Reseau"};

    private final Session session;
    private final Runnable onReservationChange;
    private final JSpinner date = Ui.dateSpinner();
    private final JComboBox<LocalTime> start = Ui.timeCombo(LocalTime.of(10, 0));
    private final JComboBox<LocalTime> end = Ui.timeCombo(LocalTime.of(12, 0));
    private final JSpinner capacity = new JSpinner(new SpinnerNumberModel(0, 0, 500, 5));
    private final Map<String, JCheckBox> equipmentBoxes = new LinkedHashMap<>();
    private final JCheckBox showAll = new JCheckBox("Afficher aussi les salles occupees", true);
    private final JTextField purpose = new JTextField("Seance de TP", 22);
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Id", "Salle", "Batiment", "Type", "Capacite", "Equipements", "Disponibilite"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final JLabel info = new JLabel(" ");

    public SearchPanel(Session session, Runnable onReservationChange) {
        super(new BorderLayout(8, 8));
        this.session = session;
        this.onReservationChange = onReservationChange;
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JPanel criteria = new JPanel(new GridLayout(3, 1));
        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT));
        row1.add(new JLabel("Date :"));
        row1.add(date);
        row1.add(new JLabel("De :"));
        row1.add(start);
        row1.add(new JLabel("A :"));
        row1.add(end);
        row1.add(new JLabel("Capacite min :"));
        row1.add(capacity);
        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT));
        row2.add(new JLabel("Equipements :"));
        for (String eq : EQUIPMENTS) {
            JCheckBox box = new JCheckBox(eq);
            equipmentBoxes.put(eq, box);
            row2.add(box);
        }
        JButton search = new JButton("Rechercher");
        JPanel row3 = new JPanel(new FlowLayout(FlowLayout.LEFT));
        row3.add(showAll);
        row3.add(search);
        criteria.add(row1);
        criteria.add(row2);
        criteria.add(row3);
        Ui.titled(criteria, "Criteres de recherche (appel RMI searchAvailable)");

        table.setRowHeight(24);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getColumnModel().getColumn(6).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean f, int r, int c) {
                Component comp = super.getTableCellRendererComponent(t, v, sel, f, r, c);
                if (!sel) {
                    comp.setForeground("Libre".equals(v) ? Ui.OK : Ui.KO);
                }
                return comp;
            }
        });

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        actions.add(new JLabel("Motif :"));
        actions.add(purpose);
        JButton reserve = new JButton("Reserver la salle selectionnee");
        JButton waitlist = new JButton("Liste d'attente");
        actions.add(reserve);
        actions.add(waitlist);
        actions.add(info);

        add(criteria, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(actions, BorderLayout.SOUTH);

        search.addActionListener(e -> refresh());
        reserve.addActionListener(e -> reserveSelected());
        waitlist.addActionListener(e -> waitlistSelected());
        refresh();
    }

    private Set<String> selectedEquipments() {
        Set<String> s = new HashSet<>();
        equipmentBoxes.forEach((name, box) -> {
            if (box.isSelected()) {
                s.add(name);
            }
        });
        return s;
    }

    /** Recharge la liste : toutes les salles (listRooms) marquees libres/occupees (searchAvailable). */
    public void refresh() {
        LocalDate d = Ui.dateOf(date);
        LocalTime s = (LocalTime) start.getSelectedItem();
        LocalTime e = (LocalTime) end.getSelectedItem();
        int cap = (Integer) capacity.getValue();
        Set<String> eq = selectedEquipments();
        boolean all = showAll.isSelected();
        Ui.async(this, () -> {
            List<Room> free = session.getService().searchAvailable(d, s, e, cap, eq);
            List<Room> rooms = all ? session.getService().listRooms() : free;
            Set<String> freeIds = new HashSet<>();
            free.forEach(r -> freeIds.add(r.getId()));
            List<Object[]> rows = new ArrayList<>();
            for (Room r : rooms) {
                if (r.getCapacity() < cap || !r.hasAll(eq)) {
                    continue;
                }
                rows.add(new Object[]{r.getId(), r.getName(), r.getBuilding(), r.getType(), r.getCapacity(),
                        String.join(", ", r.getEquipments()), freeIds.contains(r.getId()) ? "Libre" : "Occupee"});
            }
            return rows;
        }, rows -> {
            model.setRowCount(0);
            rows.forEach(model::addRow);
            info.setText(rows.size() + " salle(s) - creneau " + d + " " + s + "-" + e);
        });
    }

    private String selectedRoomId() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Selectionnez une salle dans le tableau.");
            return null;
        }
        return (String) model.getValueAt(row, 0);
    }

    private void reserveSelected() {
        String roomId = selectedRoomId();
        if (roomId != null) {
            reserve(roomId);
        }
    }

    private void reserve(String roomId) {
        LocalDate d = Ui.dateOf(date);
        LocalTime s = (LocalTime) start.getSelectedItem();
        LocalTime e = (LocalTime) end.getSelectedItem();
        String motif = purpose.getText().trim().isEmpty() ? "Reservation" : purpose.getText().trim();
        new SwingWorker<Reservation, Void>() {
            @Override
            protected Reservation doInBackground() throws Exception {
                return session.getService().reserve(session.getUser(), roomId, d, s, e, motif);
            }

            @Override
            protected void done() {
                try {
                    Reservation r = get();
                    info.setText("Reservation #" + r.getId() + " confirmee : " + r.getRoomName());
                    refresh();
                    onReservationChange.run();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    if (ex.getCause() instanceof ReservationConflictException) {
                        handleConflict(roomId, (ReservationConflictException) ex.getCause());
                    } else {
                        Ui.error(SearchPanel.this, ex.getCause());
                    }
                }
            }
        }.execute();
    }

    /** Propose les salles alternatives calculees par le serveur, ou la liste d'attente. */
    private void handleConflict(String roomId, ReservationConflictException ex) {
        List<Object> options = new ArrayList<>();
        for (Room r : ex.getSuggestions()) {
            options.add(r);
        }
        String waitOption = "Rejoindre la liste d'attente";
        options.add(waitOption);
        options.add("Annuler");
        Object choice = JOptionPane.showInputDialog(this,
                "<html><b>" + ex.getMessage() + "</b><br>Salles alternatives libres proposees par le serveur :</html>",
                "Creneau deja reserve", JOptionPane.WARNING_MESSAGE, null, options.toArray(), options.get(0));
        if (choice instanceof Room) {
            reserve(((Room) choice).getId());
        } else if (waitOption.equals(choice)) {
            joinWaitlist(roomId);
        }
    }

    private void waitlistSelected() {
        String roomId = selectedRoomId();
        if (roomId != null) {
            joinWaitlist(roomId);
        }
    }

    private void joinWaitlist(String roomId) {
        LocalDate d = Ui.dateOf(date);
        LocalTime s = (LocalTime) start.getSelectedItem();
        LocalTime e = (LocalTime) end.getSelectedItem();
        String motif = purpose.getText().trim().isEmpty() ? "Reservation" : purpose.getText().trim();
        Ui.async(this, () -> session.getService().joinWaitlist(session.getUser(), roomId, d, s, e, motif), r -> {
            info.setText("Demande #" + r.getId() + " : " + r.getStatus());
            refresh();
            onReservationChange.run();
        });
    }
}
