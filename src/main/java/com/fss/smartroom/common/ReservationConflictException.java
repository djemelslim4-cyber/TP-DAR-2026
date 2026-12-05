package com.fss.smartroom.common;

import java.util.ArrayList;
import java.util.List;

/**
 * Levee quand le creneau demande est deja pris. Elle transporte jusqu'au client
 * (serialisation RMI) une liste de salles alternatives libres et compatibles.
 */
public class ReservationConflictException extends Exception {

    private static final long serialVersionUID = 1L;

    private final Reservation blocking;
    private final ArrayList<Room> suggestions;

    public ReservationConflictException(String message, Reservation blocking, List<Room> suggestions) {
        super(message);
        this.blocking = blocking;
        this.suggestions = new ArrayList<>(suggestions);
    }

    public Reservation getBlocking() { return blocking; }
    public List<Room> getSuggestions() { return suggestions; }
}
