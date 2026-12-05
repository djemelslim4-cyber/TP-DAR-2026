# SmartRoom FSS — Réservation répartie de salles et d'équipements

Mini-projet **Développement d'Applications Réparties (DAR)** — LSI 3, Faculté des Sciences de Sfax, 2026-2027.

SmartRoom est une application Java répartie qui permet aux étudiants et enseignants de la FSS de
**rechercher, réserver et suivre en temps réel** l'occupation des amphis, salles de TD, labos et
salles de réunion, et de **discuter instantanément** entre utilisateurs connectés.

| Réalisé par | Niveau |
|---|---|
| Slim Djemel (monôme) | LSI 3 |

---

## Technologies réparties utilisées (4)

| Technologie | Rôle dans l'application | Classes principales |
|---|---|---|
| **RMI** | Appels distants de la logique métier : rechercher, réserver, annuler, liste d'attente, planning, statistiques | `ReservationService`, `ReservationServiceImpl` |
| **JNDI** | Annuaire : le service RMI est publié et retrouvé via un contexte JNDI `rmi://` ; la `ConnectionFactory` et le `Topic` JMS sont obtenus par *lookup* JNDI (fabrique ActiveMQ) | `ServerMain`, `ServerGateway`, `EventPublisher`, `NotificationSubscriber` |
| **JMS** (Publish/Subscribe) | Notifications asynchrones en temps réel sur un **Topic** : nouvelles réservations, créneaux libérés, confirmations, promotions depuis la liste d'attente, rappels. **Sélecteurs JMS** (`target = '*' OR target = 'slim'`) pour filtrer les messages personnels | `EventPublisher`, `NotificationSubscriber` |
| **Sockets TCP** (mode connecté) | Chat instantané multi-clients : serveur multi-threads (pool), échange d'**objets** `ChatMessage` sérialisés, messages publics et privés, liste des connectés | `ChatServer`, `ClientHandler`, `ChatClient` |

## Fonctionnalités

- **Recherche multicritère** (date, créneau, capacité minimale, équipements) avec disponibilité en temps réel.
- **Réservation** avec détection de conflit côté serveur (section critique synchronisée : 20 demandes
  simultanées sur le même créneau ⇒ une seule acceptée).
- **Suggestion intelligente** : en cas de conflit, le serveur renvoie (dans l'exception RMI
  `ReservationConflictException`) les salles libres de capacité et d'équipements équivalents.
- **Liste d'attente** avec **promotion automatique** (FIFO) quand une réservation est annulée,
  et notification JMS personnelle de l'utilisateur promu.
- **Rappels automatiques** JMS 15 minutes avant chaque réservation (tâche planifiée).
- **Planning visuel** d'une salle sur une journée (frise 8h–20h dessinée en Java2D).
- **Tableau de bord** : réservations confirmées / en attente / annulées, utilisateurs en ligne,
  heures réservées par salle et taux d'occupation du jour.
- **Chat** public et privé (double-clic sur un utilisateur).
- **Fil de notifications** + pop-up (toast) pour les messages personnels.

## Architecture

```mermaid
flowchart LR
    subgraph Client["Client Swing (x N)"]
        GUI[MainFrame + onglets]
        GW[ServerGateway]
        SUB[NotificationSubscriber]
        CC[ChatClient]
    end
    subgraph Serveur["ServerMain"]
        REG[(Registre RMI :1099)]
        SVC[ReservationServiceImpl]
        STORE[(ReservationStore)]
        PUB[EventPublisher]
        BROKER[[Broker ActiveMQ :61616<br/>Topic smartroom.events]]
        CHAT[ChatServer :5050<br/>pool de threads]
        REM[ReminderTask]
    end
    GW -- "JNDI lookup rmi://" --> REG
    GUI -- "appels RMI" --> SVC
    SVC --> STORE
    SVC -- publie --> PUB
    REM -- publie --> PUB
    PUB -- "JMS (JNDI)" --> BROKER
    BROKER -- "JMS + sélecteur" --> SUB
    CC <-- "TCP / ChatMessage" --> CHAT
```

Organisation des packages :

```
com.fss.smartroom
├── Launcher                 point d'entrée du jar (server | client)
├── common                   partagé client/serveur : modèle, interface RMI, Config
├── server                   ServerMain, service RMI, store, publisher JMS, chat TCP, rappels
└── client
    ├── net                  accès réseau : JNDI/RMI, subscriber JMS, client TCP
    └── gui                  interface Swing (un panneau par fonctionnalité)
```

**Choix techniques :**
- *RMI* pour la logique métier synchrone : le client a besoin d'une réponse immédiate (réservation acceptée ou refusée) et manipule des objets Java typés (`Room`, `Reservation`, exceptions métier).
- *JMS Topic* pour les événements : un événement intéresse un nombre inconnu de clients, l'émetteur ne doit pas attendre les récepteurs (découplage, asynchrone).
- *JNDI* pour ne pas coder en dur les ressources : le client ne connaît que des noms logiques (`ReservationService`, `ConnectionFactory`, `EventsTopic`).
- *Sockets TCP* pour le chat : communication bidirectionnelle persistante, faible latence, sans passer par le serveur métier.
- Le broker ActiveMQ est **embarqué** dans le serveur : un seul programme à lancer.

## Prérequis

- JDK 8 ou plus récent (testé en compilation Java 8)
- Maven 3.6+ (ou celui intégré à IntelliJ IDEA)

## Compilation

```bash
mvn clean package
```

Produit `target/smartroom.jar` (jar exécutable contenant ActiveMQ).

## Lancement

0. **Compilation sous Windows sans IntelliJ** : double-cliquer sur `scripts\build.bat`
   (utilise le Maven integre a IntelliJ et le JDK du dossier `.jdks`).

1. **Serveur** (une seule fois) :
   ```bash
   java -jar target/smartroom.jar server
   ```
   Sous Windows : double-cliquer sur `scripts\run-server.bat` (journal aussi dans `smartroom-server.log`).

2. **Clients** (autant que voulu, sur la même machine ou d'autres) :
   ```bash
   java -jar target/smartroom.jar client            # serveur local
   java -jar target/smartroom.jar client 192.168.1.10   # serveur distant
   ```
   Sous Windows : `scripts\run-client.bat` (ou `scripts\run-client.bat 192.168.1.10`).

3. Dans la fenêtre de connexion, saisir un pseudo et l'adresse IP du serveur.

**Sous IntelliJ IDEA** : ouvrir le dossier (le `pom.xml` est détecté), puis utiliser les configurations
fournies `1 - Serveur SmartRoom` et `2 - Client SmartRoom` (le client peut être lancé plusieurs fois).

### Sur deux machines

Lancer le serveur avec l'IP de la machine serveur pour que les stubs RMI l'annoncent :

```bash
java -jar target/smartroom.jar server 192.168.1.10
```

Ports à ouvrir dans le pare-feu : **1099** (RMI), **61616** (JMS), **5050** (chat TCP).
Ils sont modifiables : `-Dsmartroom.rmi.port=...`, `-Dsmartroom.jms.port=...`, `-Dsmartroom.chat.port=...`.

## Scénario de démonstration

1. Lancer le serveur, puis deux clients `slim` et `amine`.
2. `slim` réserve *Labo Info 1* de 10h à 12h → toast **CONFIRMED** chez slim, **NEW** chez amine.
3. `amine` tente le même labo de 11h à 13h → conflit : le serveur propose *Labo Info 2*, *Labo Réseaux*…
   amine choisit **Rejoindre la liste d'attente** → statut **WAITING**.
4. `slim` annule sa réservation → **CANCEL** diffusé à tous, et amine reçoit **PROMOTED** : sa demande est confirmée automatiquement.
5. Onglet *Planning* et *Tableau de bord* mis à jour en temps réel.
6. Onglet *Chat* : message public, puis message privé par double-clic.

## Bonnes pratiques mises en œuvre

- Section critique `synchronized` « vérifier puis réserver » (pas de double réservation).
- Collections concurrentes (`ConcurrentHashMap`) et écritures socket synchronisées (plusieurs threads écrivent vers un même client).
- Appels RMI hors de l'EDT (`SwingWorker`) : l'interface ne se fige jamais ; mises à jour Swing via `SwingUtilities.invokeLater`.
- Validation des entrées côté serveur (créneau 8h–20h, début < fin, pas de date passée, propriétaire pour l'annulation).
- Gestion des déconnexions (chat, JMS `ExceptionListener`) et arrêt propre (`shutdown hook`).
