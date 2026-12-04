# Script de la capsule vidéo (2 min 30 environ)

> Enregistrement conseillé : OBS Studio ou la Xbox Game Bar (Win + Alt + R), écran 1280x720,
> serveur à gauche, deux clients (`slim`, `amine`) à droite. Parler lentement, le binôme se partage les parties.

| Temps | Écran | Texte à dire |
|---|---|---|
| 0:00 – 0:15 | Titre / README | « Bonjour, nous sommes Slim Djemel et *(binôme)*, LSI 3. Nous présentons **SmartRoom**, une application Java répartie de réservation des salles de la FSS. » |
| 0:15 – 0:50 | Schéma d'architecture du README | « L'application combine quatre technologies. **RMI** porte la logique métier : rechercher, réserver, annuler. Le service est publié et retrouvé par **JNDI**. Les événements sont diffusés par **JMS** sur un Topic : le serveur publie sans attendre les clients, et chaque client filtre avec un sélecteur JMS les messages qui le concernent. Enfin un chat en **sockets TCP**, avec un serveur multi-threads qui échange des objets sérialisés. Le broker ActiveMQ est embarqué dans le serveur. » |
| 0:50 – 1:05 | Console serveur | « On lance le serveur : broker JMS, registre RMI publié via JNDI, chat sur le port 5050. Puis deux clients. » |
| 1:05 – 1:30 | Client slim : recherche + réservation | « slim cherche une salle avec projecteur pour 30 personnes et réserve le Labo Info 1 de 10h à 12h. Il reçoit une confirmation personnelle, et amine voit la nouvelle réservation en temps réel. » |
| 1:30 – 1:55 | Client amine : conflit | « amine demande le même labo : le serveur détecte le conflit et lui **propose des salles équivalentes libres**. Il choisit la **liste d'attente**. » |
| 1:55 – 2:10 | Client slim annule | « slim annule : le créneau libéré est diffusé à tous, et amine est **promu automatiquement**, il reçoit une notification JMS privée. » |
| 2:10 – 2:20 | Planning + Tableau de bord | « Le planning visuel et le tableau de bord sont mis à jour en direct. » |
| 2:20 – 2:30 | Chat | « Le chat permet des messages publics et privés. Côté code : sections critiques synchronisées, appels distants hors du thread graphique, GitHub avec historique de commits. Merci ! » |
