package com.fss.smartroom.client;

import com.fss.smartroom.common.ReservationService;

/** Etat de la session cliente : utilisateur, serveur et stub RMI. */
public class Session {

    private final String user;
    private final String host;
    private final ReservationService service;

    public Session(String user, String host, ReservationService service) {
        this.user = user;
        this.host = host;
        this.service = service;
    }

    public String getUser() { return user; }
    public String getHost() { return host; }
    public ReservationService getService() { return service; }
}
