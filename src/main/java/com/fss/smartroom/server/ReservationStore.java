package com.fss.smartroom.server;

import com.fss.smartroom.common.Reservation;
import com.fss.smartroom.common.Room;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

/**
 * Stockage en memoire des salles et des reservations.
 * Toutes les operations qui lisent puis modifient l'etat sont synchronisees
 * sur l'instance : deux clients ne peuvent pas reserver le meme creneau.
 */
public class ReservationStore {

    private final Map<String, Room> rooms = new LinkedHashMap<>();
    private final List<Reservation> reservations = new ArrayList<>();
    private final AtomicLong ids = new AtomicLong(1);

    public ReservationStore() {
        seedRooms();
    }

    private void seedRooms() {
        add(new Room("A1", "Amphi A1", "Bloc A", Room.Type.AMPHI, 200, set("Projecteur", "Micro", "Visio")));
        add(new Room("A2", "Amphi A2", "Bloc A", Room.Type.AMPHI, 150, set("Projecteur", "Micro")));
        add(new Room("S12", "Salle S12", "Bloc B", Room.Type.SALLE_TD, 40, set("Projecteur", "Tableau interactif")));
        add(new Room("S14", "Salle S14", "Bloc B", Room.Type.SALLE_TD, 35, set("Projecteur")));
        add(new Room("S21", "Salle S21", "Bloc C", Room.Type.SALLE_TD, 30, set("Tableau interactif")));
        add(new Room("L1", "Labo Info 1", "Bloc I", Room.Type.LABO, 25, set("PC", "Projecteur", "Reseau")));
        add(new Room("L2", "Labo Info 2", "Bloc I", Room.Type.LABO, 25, set("PC", "Reseau")));
        add(new Room("L3", "Labo Reseaux", "Bloc I", Room.Type.LABO, 20, set("PC", "Reseau", "Routeurs Cisco")));
        add(new Room("R1", "Salle de reunion", "Administration", Room.Type.SALLE_REUNION, 12, set("Visio", "Projecteur")));
    }

    private static HashSet<String> set(String... s) {
        return new HashSet<>(Arrays.asList(s));
    }

    private void add(Room r) {
        rooms.put(r.getId(), r);
    }

    public synchronized List<Room> rooms() {
        return new ArrayList<>(rooms.values());
    }

    public synchronized Room room(String id) {
        return rooms.get(id);
    }

    public long nextId() {
        return ids.getAndIncrement();
    }

    /** Premiere reservation confirmee qui bloque le creneau, s'il y en a une. */
    public synchronized Optional<Reservation> findConflict(String roomId, LocalDate date, LocalTime start, LocalTime end) {
        return reservations.stream()
                .filter(r -> r.getStatus() == Reservation.Status.CONFIRMED)
                .filter(r -> r.overlaps(roomId, date, start, end))
                .findFirst();
    }

    public synchronized boolean isFree(String roomId, LocalDate date, LocalTime start, LocalTime end) {
        return !findConflict(roomId, date, start, end).isPresent();
    }

    public synchronized void save(Reservation r) {
        reservations.add(r);
    }

    public synchronized Optional<Reservation> byId(long id) {
        return reservations.stream().filter(r -> r.getId() == id).findFirst();
    }

    public synchronized List<Reservation> byUser(String user) {
        return reservations.stream().filter(r -> r.getUser().equalsIgnoreCase(user)).collect(Collectors.toList());
    }

    public synchronized List<Reservation> confirmed(String roomId, LocalDate date) {
        return reservations.stream()
                .filter(r -> r.getStatus() == Reservation.Status.CONFIRMED)
                .filter(r -> r.getRoomId().equals(roomId) && r.getDate().equals(date))
                .sorted((a, b) -> a.getStart().compareTo(b.getStart()))
                .collect(Collectors.toList());
    }

    /** Reservations en attente sur la salle/le jour, par ordre d'arrivee (FIFO). */
    public synchronized List<Reservation> waiting(String roomId, LocalDate date) {
        return reservations.stream()
                .filter(r -> r.getStatus() == Reservation.Status.WAITING)
                .filter(r -> r.getRoomId().equals(roomId) && r.getDate().equals(date))
                .sorted((a, b) -> Long.compare(a.getId(), b.getId()))
                .collect(Collectors.toList());
    }

    public synchronized Collection<Reservation> all() {
        return new ArrayList<>(reservations);
    }
}
