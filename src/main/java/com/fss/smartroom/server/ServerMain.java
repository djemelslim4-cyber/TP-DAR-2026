package com.fss.smartroom.server;

import com.fss.smartroom.common.Config;
import org.apache.activemq.broker.BrokerService;

import javax.naming.Context;
import javax.naming.InitialContext;
import java.rmi.registry.LocateRegistry;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Hashtable;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Point d'entree du serveur SmartRoom. Il demarre :
 * 1. un broker JMS ActiveMQ embarque (Topic des evenements),
 * 2. le registre RMI et le service de reservation, publie via JNDI,
 * 3. le serveur de chat TCP multi-threads,
 * 4. la tache planifiee des rappels.
 *
 * Usage : java -cp smartroom.jar com.fss.smartroom.server.ServerMain [adresseIP]
 */
public final class ServerMain {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    private ServerMain() { }

    /** Journal du serveur : console + fichier smartroom-server.log (dossier courant). */
    public static synchronized void log(String message) {
        String line = "[" + LocalTime.now().format(TIME) + "] " + message;
        System.out.println(line);
        try (java.io.PrintWriter w = new java.io.PrintWriter(new java.io.OutputStreamWriter(
                new java.io.FileOutputStream("smartroom-server.log", true), java.nio.charset.StandardCharsets.UTF_8))) {
            w.println(line);
        } catch (java.io.IOException ignored) {
            // journal fichier facultatif
        }
    }

    public static void main(String[] args) throws Exception {
        String host = args.length > 0 ? args[0] : "localhost";
        // Adresse annoncee dans les stubs RMI : indispensable pour un client sur une autre machine.
        System.setProperty("java.rmi.server.hostname", host);

        new java.io.File("smartroom-server.log").delete();
        log("=== SmartRoom FSS - demarrage du serveur (" + host + ") ===");

        // 1. Broker JMS embarque
        BrokerService broker = new BrokerService();
        broker.setBrokerName("smartroom-broker");
        broker.setPersistent(false);
        broker.setUseJmx(false);
        broker.addConnector("tcp://0.0.0.0:" + Config.JMS_PORT);
        broker.start();
        broker.waitUntilStarted();
        log("JMS  Broker ActiveMQ demarre sur " + Config.jmsUrl(host));

        EventPublisher events = new EventPublisher(Config.jmsUrl("localhost"));

        // 3. Chat TCP
        ChatServer chat = new ChatServer(Config.CHAT_PORT);
        Thread chatThread = new Thread(chat, "chat-server");
        chatThread.setDaemon(true);
        chatThread.start();

        // 2. RMI : registre + publication du service via JNDI
        ReservationStore store = new ReservationStore();
        ReservationServiceImpl service = new ReservationServiceImpl(store, events, chat::connectedCount);
        LocateRegistry.createRegistry(Config.RMI_PORT);
        Hashtable<String, String> env = new Hashtable<>();
        env.put(Context.INITIAL_CONTEXT_FACTORY, "com.sun.jndi.rmi.registry.RegistryContextFactory");
        env.put(Context.PROVIDER_URL, Config.rmiUrl("localhost"));
        Context naming = new InitialContext(env);
        naming.rebind(Config.RMI_SERVICE_NAME, service);
        naming.close();
        log("RMI  Service publie via JNDI : " + Config.rmiUrl(host) + "/" + Config.RMI_SERVICE_NAME);

        // 4. Rappels automatiques
        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "reminders");
            t.setDaemon(true);
            return t;
        });
        scheduler.scheduleAtFixedRate(new ReminderTask(store, events), 10, 30, TimeUnit.SECONDS);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            log("Arret du serveur...");
            scheduler.shutdownNow();
            chat.stop();
            events.close();
            try {
                broker.stop();
            } catch (Exception ignored) {
                // arret
            }
        }));

        log("=== Serveur pret. Ctrl+C pour arreter. ===");
        Thread.currentThread().join();
    }
}
