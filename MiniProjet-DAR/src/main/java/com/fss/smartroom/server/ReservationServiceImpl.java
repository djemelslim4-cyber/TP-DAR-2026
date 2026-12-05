package com.fss.smartroom.server;

import com.fss.smartroom.common.Config;
import com.fss.smartroom.common.Reservation;
import com.fss.smartroom.common.ReservationConflictException;
import com.fss.smartroom.common.ReservationService;
import com.fss.smartroom.common.Room;
import com.fss.smartroom.common.Stats;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.IntSupplier;
import java.util.stream.Collectors;

/**
 * Implementation RMI du service de reservation.
 * Chaque appel distant s'execute dans un thread du runtime RMI : la coherence est
 * assuree par la synchronisation sur le store (section critique "verifier puis reserver").
 */
public class ReservationServiceImpl extends UnicastRemoteObject implements ReservationService {

    private static final long serialVersionUID = 1L;
    private static final LocalTime OPENING = LocalTime.of(8, 0);
    private static final LocalTime CLOSING = LocalTime.of(20, 0);

    private final transient ReservationStore store;
    private final transient EventPublisher events;
    private final transient IntSupplier chatUsers;

    public ReservationServiceImpl(ReservationStore store, EventPublisher events, IntSupplier chatUsers)
            throws RemoteException {
        super();
        this.store = store;
        this.events = events;
        this.chatUsers = chatUsers;
    }

    @Override
    public String hello(String user) {
        ServerMain.log("RMI  <- hello(" + user + ")");
        return "Bienvenue " + user + " sur SmartRoom FSS !";
    }

    @Override
    public List<Room> listRooms() {
        return store.rooms();
    }

    @Override
    public List<Room> searchAvailable(LocalDate date, LocalTime start, LocalTime end, int minCapacity,
                                      Set<String> equipments) {
        validateSlot(date, start, end);
        ServerMain.log("RMI  <- searchAvailable(" + date + " " + start + "-" + end + ", cap>=" + minCapacity
                + ", " + equipments + ")");
        return findFree(date, start, end, minCapacity, equipments);
    }

    /** Salles libres et compatibles, triees par capacite croissante (la plus adaptee d'abord). */
    private List<Room> findFree(LocalDate date, LocalTime start, LocalTime end, int minCapacity,
                                Set<String> equipments) {
        return store.rooms().stream()
                .filter(r -> r.getCapacity() >= minCapacity)
                .filter(r -> r.hasAll(equipments))
                .filter(r -> store.isFree(r.getId(), date, start, end))
                .sorted(Comparator.comparingInt(Room::getCapacity))
                .collect(Collectors.toList());
    }

    @Override
    public Reservation reserve(String user, String roomId, LocalDate date, LocalTime start, LocalTime end,
                               String purpose) throws ReservationConflictException {
        validateSlot(date, start, end);
        Room room = requireRoom(roomId);
        ServerMain.log("RMI  <- reserve(" + user + ", " + roomId + ", " + date + " " + start + "-" + end + ")");
        Reservation created;
        synchronized (store) {
            Optional<Reservation> conflict = store.findConflict(roomId, date, start, end);
            if (conflict.isPresent()) {
                // Suggestion intelligente : salles libres, au moins aussi grandes et avec les memes equipements.
                List<Room> alternatives = findFree(date, start, end, room.getCapacity(), room.getEquipments());
                if (alternatives.isEmpty()) {
                    alternatives = findFree(date, start, end, 0, null).stream()
                            .limit(3).collect(Collectors.toList());
                }
                throw new ReservationConflictException(room.getName() + " est deja reservee de "
                        + conflict.get().getStart() + " a " + conflict.get().getEnd()
                        + " (" + conflict.get().getUser() + ")", conflict.get(), alternatives);
            }
            created = new Reservation(store.nextId(), room, user, date, start, end, purpose,
                    Reservation.Status.CONFIRMED);
            store.save(created);
        }
        events.publish("NEW", Config.TARGET_ALL, created,
                user + " a reserve " + room.getName() + " le " + created.slot() + " (" + purpose + ")");
        events.publish("CONFIRMED", user, created,
                "Confirmation : votre reservation #" + created.getId() + " de " + room.getName()
                        + " le " + created.slot() + " est enregistree.");
        return created;
    }

    @Override
    public Reservation joinWaitlist(String user, String roomId, LocalDate date, LocalTime start, LocalTime end,
                                    String purpose) {
        validateSlot(date, start, end);
        Room room = requireRoom(roomId);
        Reservation r;
        synchronized (store) {
            Reservation.Status status = store.isFree(roomId, date, start, end)
                    ? Reservation.Status.CONFIRMED : Reservation.Status.WAITING;
            r = new Reservation(store.nextId(), room, user, date, start, end, purpose, status);
            store.save(r);
        }
        ServerMain.log("RMI  <- joinWaitlist(" + user + ", " + roomId + ") -> " + r.getStatus());
        events.publish(r.getStatus() == Reservation.Status.WAITING ? "WAITING" : "CONFIRMED", user, r,
                r.getStatus() == Reservation.Status.WAITING
                        ? "Vous etes en liste d'attente pour " + room.getName() + " le " + r.slot()
                          + ". Vous serez notifie si le creneau se libere."
                        : "Le creneau etait libre : reservation #" + r.getId() + " confirmee.");
        return r;
    }

    @Override
    public boolean cancel(String user, long reservationId) {
        ServerMain.log("RMI  <- cancel(" + user + ", #" + reservationId + ")");
        Reservation cancelled;
        Reservation promoted = null;
        synchronized (store) {
            Optional<Reservation> opt = store.byId(reservationId);
            if (!opt.isPresent() || !opt.get().getUser().equalsIgnoreCase(user)
                    || opt.get().getStatus() == Reservation.Status.CANCELLED) {
                return false;
            }
            cancelled = opt.get();
            boolean wasConfirmed = cancelled.getStatus() == Reservation.Status.CONFIRMED;
            cancelled.setStatus(Reservation.Status.CANCELLED);
            if (wasConfirmed) {
                // Promotion automatique du premier en liste d'attente dont le creneau est maintenant libre.
                for (Reservation w : store.waiting(cancelled.getRoomId(), cancelled.getDate())) {
                    if (store.isFree(w.getRoomId(), w.getDate(), w.getStart(), w.getEnd())) {
                        w.setStatus(Reservation.Status.CONFIRMED);
                        promoted = w;
                        break;
                    }
                }
            }
        }
        events.publish("CANCEL", Config.TARGET_ALL, cancelled,
                "Creneau libere : " + cancelled.getRoomName() + " le " + cancelled.slot());
        if (promoted != null) {
            events.publish("PROMOTED", promoted.getUser(), promoted,
                    "Bonne nouvelle ! Votre demande en attente #" + promoted.getId() + " pour "
                            + promoted.getRoomName() + " le " + promoted.slot() + " est maintenant CONFIRMEE.");
        }
        return true;
    }

    @Override
    public List<Reservation> myReservations(String user) {
        return store.byUser(user).stream()
                .sorted(Comparator.comparing(Reservation::getDate).thenComparing(Reservation::getStart))
                .collect(Collectors.toList());
    }

    @Override
    public List<Reservation> planning(String roomId, LocalDate date) {
        requireRoom(roomId);
        return store.confirmed(roomId, date);
    }

    @Override
    public Stats stats() {
        Stats s = new Stats();
        LocalDate today = LocalDate.now();
        double dayMinutes = Duration.between(OPENING, CLOSING).toMinutes();
        for (Room room : store.rooms()) {
            s.hoursPerRoom.put(room.getName(), 0.0);
            s.todayOccupancy.put(room.getName(), 0.0);
        }
        for (Reservation r : store.all()) {
            switch (r.getStatus()) {
                case CONFIRMED: s.confirmed++; break;
                case WAITING: s.waiting++; break;
                default: s.cancelled++; break;
            }
            if (r.getStatus() == Reservation.Status.CONFIRMED) {
                double minutes = Duration.between(r.getStart(), r.getEnd()).toMinutes();
                s.hoursPerRoom.merge(r.getRoomName(), minutes / 60.0, Double::sum);
                if (r.getDate().equals(today)) {
                    s.todayOccupancy.merge(r.getRoomName(), minutes / dayMinutes, Double::sum);
                }
            }
        }
        s.connectedChatUsers = chatUsers.getAsInt();
        return s;
    }

    private Room requireRoom(String roomId) {
        Room room = store.room(roomId);
        if (room == null) {
            throw new IllegalArgumentException("Salle inconnue : " + roomId);
        }
        return room;
    }

    private static void validateSlot(LocalDate date, LocalTime start, LocalTime end) {
        if (date == null || start == null || end == null) {
            throw new IllegalArgumentException("Date et heures obligatoires");
        }
        if (!start.isBefore(end)) {
            throw new IllegalArgumentException("L'heure de debut doit preceder l'heure de fin");
        }
        if (start.isBefore(OPENING) || end.isAfter(CLOSING)) {
            throw new IllegalArgumentException("Les salles sont ouvertes de " + OPENING + " a " + CLOSING);
        }
        if (date.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Impossible de reserver dans le passe");
        }
    }
}
