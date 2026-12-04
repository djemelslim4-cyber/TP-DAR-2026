package com.fss.smartroom.client.net;

import com.fss.smartroom.common.Config;
import com.fss.smartroom.common.ReservationService;

import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import java.util.Hashtable;

/** Recupere le stub RMI du service de reservation par un lookup JNDI (contexte rmi://). */
public final class ServerGateway {

    private ServerGateway() { }

    public static ReservationService lookup(String host) throws NamingException {
        Hashtable<String, String> env = new Hashtable<>();
        env.put(Context.INITIAL_CONTEXT_FACTORY, "com.sun.jndi.rmi.registry.RegistryContextFactory");
        env.put(Context.PROVIDER_URL, Config.rmiUrl(host));
        Context ctx = new InitialContext(env);
        try {
            return (ReservationService) ctx.lookup(Config.RMI_SERVICE_NAME);
        } finally {
            ctx.close();
        }
    }
}
