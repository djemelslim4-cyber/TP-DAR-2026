package com.fss.smartroom.server;

import com.fss.smartroom.common.Reservation;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tache periodique : envoie un rappel JMS personnel 15 minutes avant
 * le debut de chaque reservation confirmee.
 */
class ReminderTask implements Runnable {

    private static final long LEAD_MINUTES = 15;

    private final ReservationStore store;
    private final EventPublisher events;
    private final Set<Long> alreadyReminded = ConcurrentHashMap.newKeySet();

    ReminderTask(ReservationStore store, EventPublisher events) {
        this.store = store;
        this.events = events;
    }

    @Override
    public void run() {
        LocalDate today = LocalDate.now();
        LocalTime now = LocalTime.now();
        for (Reservation r : store.all()) {
            if (r.getStatus() != Reservation.Status.CONFIRMED || !r.getDate().equals(today)) {
                continue;
            }
            long minutes = Duration.between(now, r.getStart()).toMinutes();
            if (minutes >= 0 && minutes <= LEAD_MINUTES && alreadyReminded.add(r.getId())) {
                events.publish("REMINDER", r.getUser(), r,
                        "Rappel : " + r.getRoomName() + " vous attend a " + r.getStart()
                                + " (dans " + minutes + " min) - " + r.getPurpose());
            }
        }
    }
}
