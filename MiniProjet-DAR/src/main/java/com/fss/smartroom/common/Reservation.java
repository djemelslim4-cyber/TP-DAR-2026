package com.fss.smartroom.common;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/** Une reservation (confirmee, en liste d'attente ou annulee). */
public class Reservation implements Serializable {

    private static final long serialVersionUID = 1L;

    public enum Status { CONFIRMED, WAITING, CANCELLED }

    private final long id;
    private final String roomId;
    private final String roomName;
    private final String user;
    private final LocalDate date;
    private final LocalTime start;
    private final LocalTime end;
    private final String purpose;
    private final LocalDateTime createdAt;
    private volatile Status status;

    public Reservation(long id, Room room, String user, LocalDate date, LocalTime start, LocalTime end,
                       String purpose, Status status) {
        this.id = id;
        this.roomId = room.getId();
        this.roomName = room.getName();
        this.user = user;
        this.date = date;
        this.start = start;
        this.end = end;
        this.purpose = purpose;
        this.status = status;
        this.createdAt = LocalDateTime.now();
    }

    /** Deux creneaux se chevauchent s'ils sont le meme jour, dans la meme salle et s'intersectent. */
    public boolean overlaps(String otherRoomId, LocalDate otherDate, LocalTime otherStart, LocalTime otherEnd) {
        return roomId.equals(otherRoomId) && date.equals(otherDate)
                && start.isBefore(otherEnd) && otherStart.isBefore(end);
    }

    public long getId() { return id; }
    public String getRoomId() { return roomId; }
    public String getRoomName() { return roomName; }
    public String getUser() { return user; }
    public LocalDate getDate() { return date; }
    public LocalTime getStart() { return start; }
    public LocalTime getEnd() { return end; }
    public String getPurpose() { return purpose; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }

    public String slot() {
        return date + " " + start + "-" + end;
    }

    @Override
    public String toString() {
        return "#" + id + " " + roomName + " " + slot() + " [" + status + "] par " + user;
    }
}
