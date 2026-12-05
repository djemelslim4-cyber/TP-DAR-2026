package com.fss.smartroom.client.gui;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JOptionPane;
import javax.swing.JSpinner;
import javax.swing.SpinnerDateModel;
import javax.swing.SwingWorker;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.rmi.RemoteException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Calendar;
import java.util.Date;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/** Utilitaires graphiques communs (couleurs, champs date/heure, appels distants asynchrones). */
public final class Ui {

    public static final Color PRIMARY = new Color(0, 51, 102);
    public static final Color ACCENT = new Color(230, 160, 0);
    public static final Color OK = new Color(46, 139, 87);
    public static final Color KO = new Color(200, 60, 60);
    public static final Color WAIT = new Color(210, 140, 30);
    public static final Font TITLE = new Font("SansSerif", Font.BOLD, 16);

    private Ui() { }

    public static JSpinner dateSpinner() {
        Calendar today = Calendar.getInstance();
        today.set(Calendar.HOUR_OF_DAY, 0);
        today.set(Calendar.MINUTE, 0);
        today.set(Calendar.SECOND, 0);
        today.set(Calendar.MILLISECOND, 0);
        JSpinner s = new JSpinner(new SpinnerDateModel(new Date(), today.getTime(), null, Calendar.DAY_OF_MONTH));
        s.setEditor(new JSpinner.DateEditor(s, "dd/MM/yyyy"));
        return s;
    }

    public static LocalDate dateOf(JSpinner spinner) {
        return ((Date) spinner.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    /** Liste deroulante des heures de 08:00 a 20:00 par pas de 30 minutes. */
    public static JComboBox<LocalTime> timeCombo(LocalTime selected) {
        JComboBox<LocalTime> box = new JComboBox<>();
        for (int minutes = 8 * 60; minutes <= 20 * 60; minutes += 30) {
            box.addItem(LocalTime.of(minutes / 60, minutes % 60));
        }
        box.setSelectedItem(selected);
        return box;
    }

    public static void titled(JComponent c, String title) {
        c.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder(BorderFactory.createLineBorder(PRIMARY), title),
                BorderFactory.createEmptyBorder(4, 6, 4, 6)));
    }

    /**
     * Execute un appel distant (RMI) hors de l'EDT pour ne pas figer l'interface,
     * puis transmet le resultat dans l'EDT.
     */
    public static <T> void async(Component parent, Callable<T> call, Consumer<T> onSuccess) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return call.call();
            }

            @Override
            protected void done() {
                try {
                    onSuccess.accept(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    error(parent, e.getCause());
                }
            }
        }.execute();
    }

    public static void error(Component parent, Throwable t) {
        String msg = t.getMessage();
        if (t instanceof RemoteException) {
            Throwable cause = t.getCause();
            msg = cause != null && cause.getMessage() != null ? cause.getMessage() : "Serveur injoignable";
        }
        JOptionPane.showMessageDialog(parent, msg, "Erreur", JOptionPane.ERROR_MESSAGE);
    }
}
