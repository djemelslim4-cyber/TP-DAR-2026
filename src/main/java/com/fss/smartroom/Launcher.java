package com.fss.smartroom;

import com.fss.smartroom.client.ClientMain;
import com.fss.smartroom.server.ServerMain;

/**
 * Point d'entree du jar : java -jar smartroom.jar server [ip]
 *                       ou java -jar smartroom.jar client [ipServeur]
 */
public final class Launcher {

    private Launcher() { }

    public static void main(String[] args) throws Exception {
        String mode = args.length > 0 ? args[0].toLowerCase() : "client";
        String[] rest = args.length > 1 ? java.util.Arrays.copyOfRange(args, 1, args.length) : new String[0];
        if ("server".equals(mode) || "serveur".equals(mode)) {
            ServerMain.main(rest);
        } else {
            ClientMain.main(rest);
        }
    }
}
