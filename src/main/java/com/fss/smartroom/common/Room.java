package com.fss.smartroom.common;

import java.io.Serializable;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/** Ressource reservable : salle, amphi ou laboratoire. Transmise par valeur via RMI. */
public class Room implements Serializable {

    private static final long serialVersionUID = 1L;

    public enum Type { AMPHI, SALLE_TD, LABO, SALLE_REUNION }

    private final String id;
    private final String name;
    private final String building;
    private final Type type;
    private final int capacity;
    private final Set<String> equipments;

    public Room(String id, String name, String building, Type type, int capacity, Set<String> equipments) {
        this.id = id;
        this.name = name;
        this.building = building;
        this.type = type;
        this.capacity = capacity;
        this.equipments = Collections.unmodifiableSet(new LinkedHashSet<>(equipments));
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getBuilding() { return building; }
    public Type getType() { return type; }
    public int getCapacity() { return capacity; }
    public Set<String> getEquipments() { return equipments; }

    public boolean hasAll(Set<String> required) {
        return required == null || equipments.containsAll(required);
    }

    @Override
    public String toString() {
        return name + " (" + building + ", " + capacity + " places)";
    }
}
