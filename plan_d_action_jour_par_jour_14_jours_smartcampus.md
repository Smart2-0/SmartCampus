# Plan d'Action & Feuille de Route Exécutable (14 Jours) — Projet SmartCampus

**Contexte :** Application web de gestion universitaire (ENSAM Meknès — ILSI-4A).  
**Cadence :** 2 Sprints d'1 semaine (Jour 1 à Jour 14).  
**Stack imposée :**
- **Backend :** Spring Boot 3 (Java 17+, Spring Security + JWT, Spring Data JPA/Hibernate, Validation `@Valid`, OpenPDF/iText, JUnit 5 + Mockito + JaCoCo).
- **Frontend :** React.js (Vite, Redux Toolkit pour `authSlice` uniquement, Axios avec intercepteur JWT, Material-UI).
- **Base de données :** MySQL 8.
- **DevOps :** Docker + `docker-compose.yml` + GitHub Actions (`.github/workflows/ci.yml`).
- **Exigences critiques soutenance :** `docker-compose up` fonctionnel sans erreur, couverture de tests unitaires $\ge 60\%$, 3 rôles (`ADMIN`, `ENSEIGNANT`, `ETUDIANT`), génération d'emploi du temps sans conflits, relevé de notes PDF, Board Jira à jour.

---

## Règles techniques globales à respecter dès le Jour 1
1. **Architecture Backend en couches :** `controller` $\rightarrow$ `dto` $\rightarrow$ `service` $\rightarrow$ `repository` $\rightarrow$ `entity`.
2. **Héritage JPA :** Utiliser `@Inheritance(strategy = InheritanceType.JOINED)` pour `Utilisateur` $\leftarrow$ `Etudiant` / `Enseignant` (ou `@OneToOne` propre vers `Utilisateur`).
3. **Données de démo (Seed) :** Créer un `DataInitializer` (CommandLineRunner) qui insère au démarrage 1 `ADMIN`, 2 `ENSEIGNANT`, 3 `ETUDIANT`, 2 `Filiere`, 2 `Semestre` et quelques `Module` si la base est vide.
4. **Tests en continu :** Chaque service créé doit avoir sa classe de test unitaire associée le jour même pour atteindre $\ge 60\%$ naturellement.
5. **Jira quotidien :** Déplacer les sous-tâches en `Done` chaque soir pour maintenir un *Burndown Chart* réaliste.

---

# SPRINT 1 : Socle, Sécurité, Étudiants, Enseignants & Formations (Jours 1 à 7)
**Sprint Goal :** Livrer l'infrastructure Docker/CI, l'authentification JWT + 3 rôles, le CRUD Étudiants/Historique et la gestion Enseignants & Formations, le tout testé unitairement.

### Jour 1 — Initialisation Monorepo, Docker, CI & Jira (`US-01`)
* **DevOps & Repo :**
  - Créer l'arborescence monorepo : `backend/`, `frontend/`, `docs/`, `.github/workflows/`, `docker-compose.yml`, `.gitignore`, `README.md`.
  - Initialiser le projet Spring Boot (Maven, dépendances : Web, Data JPA, Security, MySQL Driver, Validation, JJWT, OpenPDF, JaCoCo).
  - Initialiser le projet React (Vite + MUI + Redux Toolkit + React Router + Axios).
  - Configurer `docker-compose.yml` (services `mysql`, `backend`, `frontend` + volume persistant MySQL).
  - Configurer `.github/workflows/ci.yml` (build Maven + tests backend + build React).
* **Backend :** Créer l'endpoint `GET /api/health` et vérifier la connexion à MySQL 8.
* **Jira / Scrum :** Créer le projet Scrum, les 5 Epics, les 15 User Stories et **démarrer le Sprint 1**.
* **Validation Jour 1 :** `docker-compose up` démarre les 3 conteneurs sans erreur et `/api/health` répond `200 OK`.

### Jour 2 — Authentification JWT & Gestion des Rôles (`US-02`, `US-03`)
* **Backend :**
  - Créer l'entité `Utilisateur` + enum `Role` (`ADMIN`, `ENSEIGNANT`, `ETUDIANT`) + `UtilisateurRepository`.
  - Implémenter `JwtService`, `JwtAuthenticationFilter` et `SecurityConfig` (stateless, BCrypt, CORS, `@EnableMethodSecurity`).
  - Créer `AuthController` (`POST /api/auth/login`, `PUT /api/auth/password`) et `UserController` (gestion comptes par `ADMIN`).
  - Implémenter `DataInitializer` pour créer les comptes de test au démarrage.
  - Écrire les tests unitaires `AuthServiceTest` et `JwtServiceTest`.
* **Frontend :**
  - Configurer Redux Toolkit (`authSlice` : token, user, role, logout) et l'instance Axios avec intercepteur `Authorization: Bearer <token>`.
  - Créer la page `Login` (MUI) et un composant `ProtectedRoute` filtrant par rôle.
  - Créer le `Layout` principal (Sidebar + AppBar adaptée au rôle connecté).
* **Validation Jour 2 :** Connexion réussie avec les 3 rôles, redirection vers le bon espace, `403 Forbidden` vérifié sur un endpoint protégé.

### Jour 3 — Module Étudiants : Backend CRUD & Historique (`US-04`, `US-05`)
* **Backend :**
  - Créer les entités `Filiere`, `Semestre`, `Etudiant` et leurs repositories.
  - Créer `EtudiantDTO` (avec annotations `@Valid`, `@NotBlank`, `@Email`) et `EtudiantService`.
  - Exposer `EtudiantController` (`/api/etudiants` : `GET` paginé + recherche par nom/CNE/filière, `GET /{id}`, `POST`, `PUT /{id}`, `DELETE /{id}`, `GET /{id}/historique`).
  - Écrire `EtudiantServiceTest` (couvrant création, mise à jour, suppression, erreur si CNE/email dupliqué).
* **Validation Jour 3 :** Tous les endpoints `/api/etudiants` validés (Swagger/Postman ou curl) et tests unitaires au vert.

### Jour 4 — Module Étudiants : Frontend React/MUI (`US-04`, `US-05`, `US-06`)
* **Frontend :**
  - Créer la page `EtudiantsList` : tableau MUI paginé, barre de recherche (CNE/nom), filtre par filière.
  - Créer les modales/formulaires `EtudiantForm` (ajout et modification) et confirmation de suppression.
  - Créer la page `EtudiantHistorique` (accessible à l'Admin et à l'Étudiant connecté pour son propre dossier).
* **Validation Jour 4 :** Scénario complet CRUD Étudiant fonctionnel depuis l'interface React avec persistance vérifiée en base MySQL.

### Jour 5 — Module Enseignants & Formations : Backend (`US-07`, `US-08`)
* **Backend :**
  - Créer les entités `Enseignant` et `Module` (avec `coefficient`, `credits`, lien vers `Semestre` et `Enseignant`).
  - Créer les DTOs, Services et Contrôleurs pour :
    - `/api/filieres` (CRUD Filières)
    - `/api/semestres` (CRUD Semestres liés à une Filière)
    - `/api/modules` (CRUD Modules + affectation d'un `Enseignant`)
    - `/api/enseignants` (CRUD Enseignants + liste de ses modules assignés)
  - Écrire les tests unitaires `FormationServiceTest` et `EnseignantServiceTest`.
* **Validation Jour 5 :** Arborescence complète `Filiere -> Semestre -> Module <-> Enseignant` opérationnelle côté API et testée.

### Jour 6 — Module Enseignants & Formations : Frontend (`US-07`, `US-08`)
* **Frontend :**
  - Créer la page `EnseignantsPage` (CRUD Enseignants + affichage des modules assignés).
  - Créer la page `FormationsPage` (gestion par onglets ou accordéons : Filières, Semestres, Modules avec sélecteur d'enseignant).
* **Intégration :** Vérifier l'ensemble du flux via `docker-compose up --build`.
* **Validation Jour 6 :** L'Admin peut créer une filière, un semestre, des modules et y affecter des enseignants depuis l'UI.

### Jour 7 — Clôture Sprint 1 (Stabilisation, Review & Rétrospective)
* **Technique :** Corriger les bugs d'intégration du Sprint 1, merger `develop` dans `main` (Jalon 1 stable), vérifier que le pipeline GitHub Actions est vert.
* **Jira / Scrum :**
  - **Sprint Review 1 (30 min) :** Démo interne du socle (Auth + Étudiants + Enseignants + Formations).
  - **Sprint Retrospective 1 (30 min) :** Rédiger le CR dans `docs/scrum/sprint1_retro.md`.
  - Capturer le **Burndown Chart du Sprint 1** (`docs/scrum/burndown_s1.png`) et **clôturer le Sprint 1**.

---

# SPRINT 2 : Emploi du Temps, Notes/PDF, Dashboards, Tests & Livraison (Jours 8 à 14)
**Sprint Goal :** Livrer la génération d'emplois du temps sans conflits, la saisie des notes avec relevé PDF, les dashboards, atteindre $\ge 60\%$ de tests unitaires et finaliser le rapport/démo.

### Jour 8 — Emploi du Temps & Détection de Conflits : Backend (`US-09`)
* **Jira / Scrum :** **Démarrer le Sprint 2** dans Jira (Sprint Planning rapide : 30 min).
* **Backend :**
  - Créer l'entité `Seance` (`jour`, `heureDebut`, `heureFin`, `salle`, `typeSeance`, `module`, `enseignant`) et `SeanceRepository`.
  - Implémenter `EmploiDuTempsService` avec :
    - Vérification stricte des 3 conflits sur un créneau : même salle occupée, même enseignant occupé, ou même filière/semestre occupé.
    - **Algorithme glouton** `genererEmploiDuTemps(Long semestreId)` : parcourt les modules du semestre et affecte le premier créneau libre (`Lundi–Vendredi`, créneaux de 2h, salles `S1–S10`).
  - Exposer `EmploiDuTempsController` (`POST /api/emplois-du-temps/generer/{semestreId}`, `GET /api/emplois-du-temps/semestre/{id}`, `GET /api/emplois-du-temps/enseignant/{id}`, `POST /api/seances`).
  - Écrire `EmploiDuTempsServiceTest` (tester obligatoirement les cas de conflit salle/enseignant/groupe et la génération auto).
* **Validation Jour 8 :** Génération automatique fonctionnelle sans aucun conflit et prouvée par tests unitaires.

### Jour 9 — Emploi du Temps : Frontend (`US-09`, `US-10`)
* **Frontend :**
  - Créer la page `EmploiDuTempsPage` :
    - Vue Admin : sélection Filière/Semestre + bouton « Générer automatiquement » + possibilité d'ajouter/supprimer une séance avec affichage clair des messages de conflit.
    - Vue Grille hebdomadaire (Lundi à Vendredi) filtrée automatiquement pour l'`ENSEIGNANT` et l'`ETUDIANT`.
* **Validation Jour 9 :** L'Admin génère un emploi du temps en un clic et l'Enseignant/Étudiant le visualise immédiatement.

### Jour 10 — Module Notes, Délibérations & Génération PDF : Backend (`US-11`, `US-12`, `US-13`)
* **Backend :**
  - Créer l'entité `Note` (`noteCC`, `noteExamen`, `moyenneModule`, `statutDeliberation`, `etudiant`, `module`) et `NoteRepository`.
  - Implémenter `NoteService` :
    - Validation des notes ($0 \le \text{note} \le 20$) et vérification que l'enseignant est bien affecté au module.
    - Calcul automatique de `moyenneModule` (ex. $0.4 \times \text{CC} + 0.6 \times \text{Examen}$) et de la moyenne pondérée du semestre.
    - Calcul du statut de délibération (`Admis` $\ge 12$, `Rattrapage` entre $8$ et $12$, `Ajourné` $< 8$, ou selon barème ENSAM).
  - Implémenter `PdfGeneratorService` (OpenPDF/iText) générant un relevé propre (en-tête ENSAM Meknès, infos étudiant, tableau des modules/notes/coefficients, moyenne générale, décision).
  - Exposer `NoteController` (`POST /api/notes`, `GET /api/notes/module/{id}`, `GET /api/notes/etudiant/{id}`, `GET /api/notes/releve/{etudiantId}/pdf`).
  - Écrire `NoteServiceTest` et `PdfGeneratorServiceTest`.
* **Validation Jour 10 :** Saisie de note, calcul automatique des moyennes/statuts et téléchargement d'un fichier `.pdf` valide.

### Jour 11 — Module Notes & PDF : Frontend (`US-11`, `US-12`, `US-13`)
* **Frontend :**
  - Créer la page `SaisieNotesPage` (pour `ENSEIGNANT` / `ADMIN`) : sélection du module, tableau des étudiants inscrits avec saisie rapide `noteCC` / `noteExamen` et affichage instantané de la moyenne calculée.
  - Créer la page `MesNotesPage` (pour `ETUDIANT`) : affichage des notes par semestre, statut de délibération et bouton **« Télécharger Relevé PDF »** (récupération `responseType: 'blob'`).
* **Validation Jour 11 :** Un enseignant saisit une note, puis l'étudiant se connecte et télécharge son relevé PDF à jour.

### Jour 12 — Tableaux de Bord & Couverture de Tests $\ge 60\%$ (`US-14`, `US-15`)
* **Backend :**
  - Créer `DashboardController` (`GET /api/dashboard/stats`) retournant des KPIs simples calculés en SQL/JPA (nombre d'étudiants, d'enseignants, de filières, taux de réussite, moyenne par filière).
  - Exécuter `mvn test jacoco:report`, vérifier le pourcentage de couverture dans `target/site/jacoco/index.html` et compléter les tests unitaires pour dépasser confortablement **60 %** (viser 65–70 %).
* **Frontend :**
  - Créer la page `DashboardPage` adaptée à chaque rôle : 3–4 cartes KPI (MUI) + 1 graphique simple (Recharts ou Chart.js).
* **Validation Jour 12 :** Rapport JaCoCo $\ge 60\%$ vérifié et dashboards fonctionnels pour les 3 profils.

### Jour 13 — Gel du Code, Docker Final, Jira & Rapport (`US-15`)
* **Technique (Gel du code) :**
  - Faire un test complet sur une base vierge : `docker-compose down -v && docker-compose up --build`.
  - Vérifier tous les points de la checklist soutenance (accès `localhost`, 3 rôles, CRUD Étudiant, Emploi du temps, Notes + PDF, persistance après redémarrage).
  - Finaliser `README.md` et merger `develop` dans `main`.
* **Jira / Scrum :**
  - **Sprint Review 2** + **Sprint Retrospective 2** (`docs/scrum/sprint2_retro.md`).
  - Capturer le Board Jira final, le **Burndown Chart du Sprint 2** et le graphique de **Vélocité**. Clôturer le Sprint 2.
* **Rapport (15–20 pages) :** Assembler les sections (Analyse/Conception UML-BPMN, Architecture, Gestion SCRUM/Jira avec captures, extraits de code commentés, guide Docker + `docker-compose.yml` en annexe).

### Jour 14 — Répétition de la Démo Machine & Soutenance
* **Répétition chronométrée du scénario de démo (10 min + 5 min Q&R) :**
  1. Lancer `docker-compose up` (sans erreur).
  2. Se connecter en `ADMIN` $\rightarrow$ montrer Dashboard, CRUD Étudiant, génération d'emploi du temps.
  3. Se connecter en `ENSEIGNANT` $\rightarrow$ consulter emploi du temps, saisir une note.
  4. Se connecter en `ETUDIANT` $\rightarrow$ consulter notes et télécharger le relevé PDF.
  5. Ouvrir **Jira** $\rightarrow$ montrer les 2 Sprints clôturés, les User Stories et les **Burndown Charts**.
  6. Ouvrir le rapport **JaCoCo** / terminal Maven $\rightarrow$ prouver la couverture de tests unitaires **$\ge 60\%$**.
* **Vérification finale :** Dépôt GitHub public ou partagé avec Pr. S. Amri, rapport PDF relu et prêt à être remis.