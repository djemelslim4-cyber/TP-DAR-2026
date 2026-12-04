package com.fss.smartroom.client.net;

import com.fss.smartroom.common.Config;

import javax.jms.Connection;
import javax.jms.ConnectionFactory;
import javax.jms.JMSException;
import javax.jms.Message;
import javax.jms.MessageConsumer;
import javax.jms.Session;
import javax.jms.TextMessage;
import javax.jms.Topic;
import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import java.util.Hashtable;

/**
 * Subscriber JMS (mode asynchrone, MessageListener).
 * Les ressources JMS sont obtenues par lookup JNDI et un selecteur JMS
 * ne laisse passer que les messages publics ou adresses a l'utilisateur.
 */
public class NotificationSubscriber implements AutoCloseable {

    /** Callback appele a chaque notification recue. */
    public interface Listener {
        void onNotification(String type, String text, String roomId);
    }

    private final Connection connection;

    public NotificationSubscriber(String host, String user, Listener listener) throws NamingException, JMSException {
        Hashtable<String, String> env = new Hashtable<>();
        env.put(Context.INITIAL_CONTEXT_FACTORY, "org.apache.activemq.jndi.ActiveMQInitialContextFactory");
        env.put(Context.PROVIDER_URL, Config.jmsUrl(host));
        env.put("connectionFactoryNames", Config.JNDI_CF_NAME);
        env.put("topic." + Config.JNDI_TOPIC_NAME, Config.EVENTS_TOPIC);
        Context ctx = new InitialContext(env);
        ConnectionFactory cf = (ConnectionFactory) ctx.lookup(Config.JNDI_CF_NAME);
        Topic topic = (Topic) ctx.lookup(Config.JNDI_TOPIC_NAME);
        ctx.close();

        connection = cf.createConnection();
        Session session = connection.createSession(false, Session.AUTO_ACKNOWLEDGE);
        String selector = "target = '" + Config.TARGET_ALL + "' OR target = '" + user.replace("'", "''") + "'";
        MessageConsumer consumer = session.createConsumer(topic, selector);
        consumer.setMessageListener((Message m) -> {
            try {
                String text = m instanceof TextMessage ? ((TextMessage) m).getText() : m.toString();
                listener.onNotification(m.getStringProperty("type"), text, m.getStringProperty("roomId"));
            } catch (JMSException e) {
                listener.onNotification("ALERT", "Message JMS illisible : " + e.getMessage(), null);
            }
        });
        connection.setExceptionListener(e ->
                listener.onNotification("ALERT", "Connexion JMS perdue : " + e.getMessage(), null));
        connection.start();
    }

    @Override
    public void close() {
        try {
            connection.close();
        } catch (JMSException ignored) {
            // fermeture
        }
    }
}
