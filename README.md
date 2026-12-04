# Aux Claviers Citoyens

Application de gestion et de suivi en temps réel des tournois e-sport, développée dans le cadre de l'atelier **BTS SIO – SLAM** pour le projet **Aux Claviers Citoyens** du **Commissariat au Numérique de Défense (CND)** (en collaboration avec les filières **BTS CIEL** pour les objets connectés et **BTS SIO – SISR** pour l'infrastructure réseau et serveurs).

---

## 📋 Sommaire

- [Contexte et objectifs](#-contexte-et-objectifs)
- [Stack technique](#-stack-technique)
- [Modèle métier](#-modèle-métier)
- [Authentification et sécurité](#-authentification-et-sécurité)
- [Contrat d'API (résumé fonctionnel)](#-contrat-dapi-résumé-fonctionnel)
- [Architecture et DevOps](#-architecture-et-devops)
- [Installation et déploiement](#-installation-et-déploiement)
- [Livrables attendus](#-livrables-attendus)
- [Mainteneurs](#-mainteneurs)

---

## 🎯 Contexte et objectifs

Le projet **Aux Claviers Citoyens** vise à mettre en œuvre les services numériques nécessaires à l'organisation de tournois e-sport en environnement militaire et pédagogique.

L'application doit permettre de :
- **Gérer l'authentification et les utilisateurs** (comptes administrateurs) ;
- **Gérer les jeux** pris en charge par les compétitions ;
- **Gérer les tournois** (création, modification, consultation, suppression, statut actif/inactif) ;
- **Gérer les équipes et les joueurs** (inscription aux tournois, persistance des joueurs en base pour réutilisation multi-tournois) ;
- **Gérer les rounds et les matchs** ainsi que l'enregistrement des scores et le calcul des points de classement selon les événements propres à chaque jeu ;
- *(Bonus)* Proposer une **interface front-end** (recherche, liste des tournois, visualisation des brackets, leaderboard des équipes) et une **application mobile**, ainsi qu'une intégration avec des objets connectés.

---

## 🛠️ Stack technique

| Couche | Technologie | Rôle |
| :--- | :--- | :--- |
| **Backend / API** | **Spring Boot** (Java) | API REST unique, logique métier, gestion de l'authentification/sessions et accès aux données |
| **Front-end Client (Public)** | **Next.js** + **Tailwind CSS** | Interface publique en lecture seule (utilise **uniquement les routes `GET`** : tournois, jeux, brackets, leaderboard) |
| **Front-end Admin (Protégé)** | **Next.js** + **Tailwind CSS** | Interface d'administration protégée par authentification (gestion des tournois, équipes, joueurs, matchs et scores) |
| **Mobile** | **React Native** | Application mobile dédiée à la consultation et au suivi des tournois |
| **Base de données** | **PostgreSQL 17** | Persistance des tournois, jeux, équipes, joueurs, rounds, matchs et utilisateurs |
| **Administration BDD** | **pgAdmin 4** | Interface web d'administration PostgreSQL (dev) |
| **Conteneurisation** | **Docker** & **Docker Compose** | Orchestration des services ([docker-compose.yml](./docker-compose.yml)) |

---

## 🧩 Modèle métier

D'après le cahier des charges développement (`v2.3`), les principales entités manipulées sont :

| Entité | Description | Attributs principaux |
| :--- | :--- | :--- |
| **Tournoi** | Compétition autour d'un jeu | `id` (UUID), `nom`, `statut` (booléen actif/inactif), `date_debut` (`DD/MM/YYYY`), `date_fin` (`DD/MM/YYYY`), `jeu` |
| **Jeu** | Jeu vidéo support du tournoi | `id` (UUID), `titre` (ex. *League of Legends*, *Rocket League*, *Fortnite*), `url_image` |
| **Équipe** | Équipe inscrite à un tournoi donné (n'existe pas hors tournoi) | `id` (UUID), `nom`, `url_image`, `points` (classement tournoi, distinct du score d'un match), `joueurs` |
| **Joueur** | Athlète conservé en base et rattachable à plusieurs équipes/tournois | `id`, `tagname`, `url_avatar`, `equipes` |
| **Round** | Tour de jeu rattaché à un tournoi | `id`, `numero_round` (int), `tournoi` |
| **Match** | Rencontre entre équipes au sein d'un round | `id`, `numero_match`, `round`, `equipes`, scores par équipe |
| **Évènement / Barème** | Règle d'attribution de points propre à un jeu (ex. victoire, nul, défaite, bonus) | `id`, `libelle`, `points` (association `Barème` / `VALOIR` selon le jeu) |
| **Participation** | Score d'une équipe dans un match donné | `score`, `equipe`, `match` |

### Diagrammes d'architecture des données (`docs/`)
- **MCD (Merise)** : [docs/mcd.png](./docs/mcd.png) ([source Mermaid](./docs/mcd.mmd))
- **Diagramme de classes** : [docs/classes.png](./docs/classes.png) ([source Mermaid](./docs/classes.mmd))

---

## 🔐 Authentification et sécurité

- **Lecture publique / écriture protégée** : l'API est accessible en consultation libre, mais toutes les opérations de création, modification et suppression sont réservées aux utilisateurs authentifiés (administrateurs).
- **Gestion de session** : la première requête à l'API initialise une session ; l'authentification est stockée dans le cookie/jeton de session.
- **Politique de sécurité** : consultez le fichier [SECURITY.md](./SECURITY.md) pour les bonnes pratiques et la procédure de signalement de vulnérabilité.

---

## 📡 Contrat d'API (résumé fonctionnel)

<details>
<summary>Voir la liste complète des opérations spécifiées dans le cahier des charges</summary>

### 1. Authentification
- `User login` : connexion par e-mail et mot de passe (`200 OK` / `401 Unauthorized`, authentification enregistrée dans le cookie de session).
- `Register a new user` : inscription d'un nouvel utilisateur (`201 Created` / `401 Unauthorized`, authentification enregistrée dans le cookie de session).
- `Get the current authenticated user` : récupération du profil public (`id`, `e-mail`, `nom`) via le cookie de session.

### 2. Utilisateurs
- `Get a user by id` : récupération des informations publiques d'un utilisateur par ID.
- `Update user details` : mise à jour de l'e-mail ou du nom d'affichage.
- `Update user password` : modification du mot de passe (entre 8 et 48 caractères).

### 3. Tournois
- `List tournaments` : liste de tous les tournois (`id`, `nom`, `jeu`, `statut`).
- `Create a tournament` : création d'un tournoi (nom, jeu, nombre d'équipes >= 2).
- `Get a tournament` : détails d'un tournoi par ID.
- `Update a tournament` : modification du nom, du jeu ou du statut.
- `Delete a tournament` : suppression d'un tournoi.

### 4. Équipes (dans un tournoi)
- `List teams for a tournament` : liste des équipes d'un tournoi.
- `Create a team in a tournament` : inscription d'une équipe (ID tournoi, nom, URL d'image).
- `Find a team` : détails d'une équipe dans un tournoi.
- `Update a team in a tournament` : modification du nom d'une équipe.
- `Remove a team from a tournament` : retrait d'une équipe d'un tournoi.
- `Add a player to a team` / `Remove a player from a team` : ajout et retrait d'un joueur dans une équipe.

### 5. Joueurs
- `List players` : liste de tous les joueurs enregistrés.
- `Create a player` : création d'un joueur (`tagname`, retour `201 Created`).
- `Get a player` : détails d'un joueur par ID.
- `Update a player` : mise à jour des données d'un joueur.
- `Delete a player` : suppression d'un joueur.

### 6. Jeux
- `List games` : liste des jeux disponibles.
- `Create a game` : ajout d'un jeu (`titre`, `url_image`, retour `201 Created`).
- `Get a game` : détails d'un jeu par ID.
- `Update a game` : mise à jour des informations d'un jeu.
- `Delete a game` : suppression d'un jeu.

### 7. Rounds et Matchs (sous-ensemble d'un tournoi)
- `List rounds for a tournament` / `Get a round in a tournament` : consultation des rounds d'un tournoi.
- `Create rounds in a tournament` / `Delete a round in a tournament` : création par lot (JSON) et suppression de rounds.
- `List matches for a tournament` / `Get a match in a tournament` : consultation des matchs et des scores respectifs des équipes.
- `Create a match in a round` / `Create matches in a round` / `Delete a match in a round` : gestion des matchs dans un round.
- `Update match points` : mise à jour du score d'une équipe dans un match en cours.

</details>

---

## ⚙️ Architecture et DevOps

Conformément aux directives du cahier des charges pour faciliter la collaboration avec l'équipe réseau/ops :
- **Conteneurisation obligatoire** : l'infrastructure est définie dans [docker-compose.yml](./docker-compose.yml) avec les services provisionnés :
  - `postgres` (`postgres:17`, port `5432`, volume persistant `postgres_data`, healthcheck `pg_isready`) ;
  - `pgadmin` (`dpage/pgadmin4:latest`, port `5050` -> `80`, volume persistant `pgadmin_data`, `PGADMIN_CONFIG_SERVER_MODE=False`, dépendant de `postgres` healthy) ;
  - `api` (**Spring Boot / Java 21**, dossier [`api/`](./api), port `8080`, migrations **Flyway** automatiques et documentation **Swagger / OpenAPI 3**, dépendant de `postgres` healthy) ;
  - `web-client` (**Next.js + Tailwind CSS**, dossier [`web-client/`](./web-client), port `3000`, interface publique en **lecture seule `GET`** avec vue classique et vue en arbre des tournois) ;
  - `web-admin` (**Next.js + Tailwind CSS**, dossier [`web-admin/`](./web-admin), port `3001`, interface d'administration protégée par session).
- **Architecture** : Backend ([`api/`](./api)) et Front-ends ([`web-client/`](./web-client), [`web-admin/`](./web-admin)) organisés par features métier (`auth`, `utilisateur`, `jeu`, `tournoi`, `equipe`, `joueur`, `round`, `match`).
- **Variables d'environnement** :
  - [.env.example](./.env.example) : fichier modèle committable listant les variables requises.
  - `.env` (et éventuels `.env.*.local`) : fichiers locaux spécifiques à chaque environnement, **non committables** (ignorés via [.gitignore](./.gitignore)).
- **Base de données** : migrations Flyway versionnées (`api/src/main/resources/db/migration/V1__init_schema.sql` et `V2__seed_data.sql` pour le jeu de données initiales).
- **Intégration continue (CI)** : recommandée et scriptée dans le dépôt (ex. GitHub Actions / GitLab CI).

---

## 🚀 Installation et déploiement

> **Note** : L'infrastructure (`postgres` + `pgadmin` + `api` Spring Boot) est prête dans [docker-compose.yml](./docker-compose.yml) ; les interfaces front-end Next.js et mobile sont à venir.

### Prérequis
- [Git](https://git-scm.com/)
- [Docker](https://www.docker.com/) et **Docker Compose** (v2+)
- *(Optionnel, pour exécution/tests hors Docker)* **Java 21** et **Maven 3.9+**

### Démarrage rapide

1. **Cloner le dépôt :**
   ```bash
   git clone https://github.com/jordantoulain/aux_claviers_citoyens.git
   cd aux_claviers_citoyens
   ```

2. **Configurer l'environnement :**
   Copier le fichier modèle [.env.example](./.env.example) vers `.env` et renseigner vos identifiants :
   ```bash
   cp .env.example .env
   ```
   Variables utilisées par [docker-compose.yml](./docker-compose.yml) :
   - `POSTGRES_USER`, `POSTGRES_PASSWORD`, `POSTGRES_DB`
   - `PGADMIN_EMAIL`, `PGADMIN_PASSWORD`
   - `API_PORT`, `CORS_ALLOWED_ORIGINS`, `SESSION_COOKIE_NAME`, `SESSION_COOKIE_SECURE`

3. **Démarrer les services Docker :**
   ```bash
   docker compose up -d --build
   ```

4. **Accéder aux services :**
   - **Front-end Client (public)** : [http://localhost:3000](http://localhost:3000)
   - **Front-end Admin (protégé)** : [http://localhost:3001](http://localhost:3001)
   - **API REST** : [http://localhost:8080](http://localhost:8080)
   - **Swagger UI** : [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)
   - **Spécification OpenAPI (JSON)** : [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs)
   - **PostgreSQL** : `localhost:5432` (base définie par `POSTGRES_DB`)
   - **pgAdmin 4** : [http://localhost:5050](http://localhost:5050)

5. **Tests & génération de la Javadoc :**
   ```bash
   cd api
   mvn test
   mvn javadoc:javadoc
   ```
   La documentation Javadoc générée est disponible dans `api/target/reports/apidocs/index.html`.

6. **Arrêter les services :**
   ```bash
   docker compose down
   ```

---

## 📦 Livrables attendus

- Code source complet de l'application (API **Spring Boot**, front-end **Next.js / Tailwind CSS** Client & Admin, mobile **React Native**)
- Infrastructure sous forme de code ([docker-compose.yml](./docker-compose.yml))
- Scripts d'import / fichiers de migration de la base de données
- Procédure d'initialisation et de remplissage de la base de données
- Fichier modèle d'environnement ([.env.example](./.env.example))
- Script d'intégration continue *(si mis en place)*
- Documentation de la procédure de déploiement au format Markdown

---

## 👥 Mainteneurs

- [@jordantoulain](https://github.com/jordantoulain)
- [@Nykolyro](https://github.com/Nykolyro)
