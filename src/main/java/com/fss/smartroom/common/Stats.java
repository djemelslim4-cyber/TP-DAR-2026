package com.fss.smartroom.common;

import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;

/** Indicateurs du tableau de bord (taux d'occupation, salles les plus demandees). */
public class Stats implements Serializable {

    private static final long serialVersionUID = 1L;

    public int confirmed;
    public int waiting;
    public int cancelled;
    public int connectedChatUsers;
    /** Nombre d'heures reservees par salle (nom de la salle -> heures). */
    public final Map<String, Double> hoursPerRoom = new LinkedHashMap<>();
    /** Taux d'occupation du jour par salle sur une plage 8h-18h (0..1). */
    public final Map<String, Double> todayOccupancy = new LinkedHashMap<>();
}
