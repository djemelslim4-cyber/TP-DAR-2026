package com.fss.smartroom.server;

import com.fss.smartroom.common.Config;
import com.fss.smartroom.common.Reservation;

import javax.jms.Connection;
import javax.jms.ConnectionFactory;
import javax.jms.DeliveryMode;
import javax.jms.JMSException;
import javax.jms.MessageProducer;
import javax.jms.Session;
import javax.jms.TextMessage;
import javax.jms.Topic;
import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import java.util.Hashtable;

/**
 * Publisher JMS : publie les evenements de reservation sur un Topic.
 * La ConnectionFactory et le Topic sont obtenus par lookup JNDI.
 * Chaque message porte des proprietes (type, target, roomId) que les
 * abonnes utilisent dans un selecteur JMS pour filtrer ce qui les concerne.
 */
public class EventPublisher implements AutoCloseable {

    private final Connection connection;
    private final Session session;
    private final MessageProducer producer;

    public EventPublisher(String brokerUrl) throws NamingException, JMSException {
        Hashtable<String, String> env = new Hashtable<>();
        env.put(Context.INITIAL_CONTEXT_FACTORY, "org.apache.activemq.jndi.ActiveMQInitialContextFactory");
        env.put(Context.PROVIDER_URL, brokerUrl);
        env.put("connectionFactoryNames", Config.JNDI_CF_NAME);
        env.put("topic." + Config.JNDI_TOPIC_NAME, Config.EVENTS_TOPIC);
        Context ctx = new InitialContext(env);
        ConnectionFactory cf = (ConnectionFactory) ctx.lookup(Config.JNDI_CF_NAME);
        Topic topic = (Topic) ctx.lookup(Config.JNDI_TOPIC_NAME);
        ctx.close();

        connection = cf.createConnection();
        connection.start();
        // Une session n'est pas thread-safe : les publications sont synchronisees.
        session = connection.createSession(false, Session.AUTO_ACKNOWLEDGE);
        producer = session.createProducer(topic);
        producer.setDeliveryMode(DeliveryMode.NON_PERSISTENT);
    }

    /**
     * @param type   NEW, CANCEL, PROMOTED, WAITING, REMINDER, ALERT
     * @param target nom d'utilisateur destinataire ou "*" pour tout le monde
     */
    public synchronized void publish(String type, String target, Reservation r, String text) {
        try {
            TextMessage msg = session.createTextMessage(text);
            msg.setStringProperty("type", type);
            msg.setStringProperty("target", target);
            if (r != null) {
                msg.setStringProperty("roomId", r.getRoomId());
                msg.setLongProperty("reservationId", r.getId());
            }
            producer.send(msg);
            ServerMain.log("JMS  -> [" + type + "] target=" + target + " : " + text);
        } catch (JMSException e) {
            ServerMain.log("JMS  ! echec de publication : " + e.getMessage());
        }
    }

    @Override
    public synchronized void close() {
        try {
            connection.close();
        } catch (JMSException ignored) {
            // fermeture silencieuse
        }
    }
}
