package com.fss.smartroom.common;

/**
 * Parametres reseau partages entre le serveur et les clients.
 * Chaque valeur peut etre surchargee par une propriete systeme (-Dsmartroom.xxx=...).
 */
public final class Config {

    private Config() { }

    /** Port du registre RMI. */
    public static final int RMI_PORT = Integer.getInteger("smartroom.rmi.port", 1099);
    /** Nom JNDI / RMI du service de reservation. */
    public static final String RMI_SERVICE_NAME = "ReservationService";
    /** Port du broker JMS (ActiveMQ embarque dans le serveur). */
    public static final int JMS_PORT = Integer.getInteger("smartroom.jms.port", 61616);
    /** Nom physique du Topic JMS des evenements. */
    public static final String EVENTS_TOPIC = "smartroom.events";
    /** Nom JNDI logique du Topic. */
    public static final String JNDI_TOPIC_NAME = "EventsTopic";
    /** Nom JNDI logique de la ConnectionFactory JMS. */
    public static final String JNDI_CF_NAME = "ConnectionFactory";
    /** Port du serveur de chat TCP. */
    public static final int CHAT_PORT = Integer.getInteger("smartroom.chat.port", 5050);

    /** Valeur de la propriete JMS "target" pour un message diffuse a tous. */
    public static final String TARGET_ALL = "*";

    public static String jmsUrl(String host) {
        return "tcp://" + host + ":" + JMS_PORT;
    }

    public static String rmiUrl(String host) {
        return "rmi://" + host + ":" + RMI_PORT;
    }
}
