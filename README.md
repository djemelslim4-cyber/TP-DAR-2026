# TP-DAR-2026 — Développement d'Applications Réparties

**Slim Djemel** · LSI 3 · Faculté des Sciences de Sfax · 2026-2027

Travaux pratiques et mini-projet du module **Développement d'Applications Réparties (DAR)**.

| Dossier | Sujet | Technologie |
|---|---|---|
| [TP1-DAR](TP1-DAR) | Sockets en mode connecté | TCP |
| [TP2-DAR](TP2-DAR) | Échange de chaînes et d'objets sur sockets TCP | TCP, sérialisation |
| [TP3-DAR](TP3-DAR) | Serveur multi-threads | TCP, threads |
| [TP4-DAR](TP4-DAR) | Sockets en mode non connecté | UDP |
| [TP5-DAR](TP5-DAR) | Invocation de méthodes distantes (conversion, banque) | Java RMI |
| [TP6-DAR](TP6-DAR) | Communication client-serveur (banque) | CORBA |
| [TP7-DAR](TP7-DAR) | Système distribué asynchrone | JMS |
| **[MiniProjet-DAR](MiniProjet-DAR)** | **SmartRoom FSS : réservation répartie de salles** | **RMI + JNDI + JMS + Sockets TCP** |

## Mini-projet : SmartRoom FSS

Application Java répartie (client Swing / serveur) qui combine **4 technologies** :
RMI pour la logique métier, JNDI pour l'annuaire, JMS (Topic + sélecteurs) pour les notifications
en temps réel et Sockets TCP pour le chat multi-clients.

- Code, architecture et instructions : [MiniProjet-DAR/README.md](MiniProjet-DAR/README.md)
- Capsule vidéo : [MiniProjet-DAR/video/SmartRoom_Slim_Djemel_DAR.mp4](MiniProjet-DAR/video/SmartRoom_Slim_Djemel_DAR.mp4)

Lancement rapide (Windows) : `MiniProjet-DAR\scripts\build.bat`, puis `run-server.bat` et `run-client.bat`.
