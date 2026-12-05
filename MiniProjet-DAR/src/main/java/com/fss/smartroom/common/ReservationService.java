package com.fss.smartroom.common;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

/**
 * Interface distante RMI du service de reservation.
 * Le stub est publie dans le registre RMI via JNDI (contexte rmi://).
 */
public interface ReservationService extends Remote {

    /** Test de connexion : renvoie un message de bienvenue. */
    String hello(String user) throws RemoteException;

    List<Room> listRooms() throws RemoteException;

    /** Recherche multicritere des salles libres sur un creneau. */
    List<Room> searchAvailable(LocalDate date, LocalTime start, LocalTime end,
                               int minCapacity, Set<String> equipments) throws RemoteException;

    /**
     * Reserve une salle. En cas de conflit, une exception contenant des salles
     * alternatives libres est renvoyee au client.
     */
    Reservation reserve(String user, String roomId, LocalDate date, LocalTime start, LocalTime end,
                        String purpose) throws RemoteException, ReservationConflictException;

    /** Inscription en liste d'attente sur un creneau occupe (promotion automatique a l'annulation). */
    Reservation joinWaitlist(String user, String roomId, LocalDate date, LocalTime start, LocalTime end,
                             String purpose) throws RemoteException;

    /** Annule une reservation appartenant a l'utilisateur. */
    boolean cancel(String user, long reservationId) throws RemoteException;

    List<Reservation> myReservations(String user) throws RemoteException;

    /** Planning d'une salle pour une journee (reservations confirmees). */
    List<Reservation> planning(String roomId, LocalDate date) throws RemoteException;

    Stats stats() throws RemoteException;
}
