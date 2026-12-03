# Projet SmartCampus : Analyse des Besoins et Conception

**Établissement :** ENSAM Meknès — Filière ILSI-4A

**Projet :** SmartCampus — Application Web de Gestion Universitaire

**Méthodologie :** Agile SCRUM (Jira — Cycle intensif de 2 semaines)

**Stack Technique :** React.js, Spring Boot, MySQL 8, Docker

## 1. Analyse des Besoins

### 1.1 Identification des Acteurs

Le système **SmartCampus** s'articule autour de trois profils d'utilisateurs principaux, gérés via un contrôle d'accès basé sur les rôles (RBAC) et sécurisés par **JWT + Spring Security** :

* **Administrateur (`ADMIN`)** : Supervise l'ensemble de la plateforme. Il gère les comptes utilisateurs, les filières, les modules, les semestres, les dossiers étudiants, les profils enseignants, la génération des emplois du temps et les délibérations.

* **Enseignant (`ENSEIGNANT`)** : Consulte son emploi du temps et ses matières assignées, saisit les notes des étudiants pour ses modules et accède à son tableau de bord pédagogique.

* **Étudiant (`ETUDIANT`)** : Consulte son profil et son historique académique, visualise son emploi du temps, suit ses notes/moyennes et télécharge ses relevés de notes au format PDF.

### 1.2 Besoins Fonctionnels (BF)

| Module | Code | Description de l'exigence fonctionnelle | 
| ----- | ----- | ----- | 
| **Authentification & Sécurité** | BF-01 | Connexion sécurisée par email/mot de passe avec génération d'un jeton **JWT**. | 
|  | BF-02 | Gestion des rôles (`ADMIN`, `ENSEIGNANT`, `ETUDIANT`) et restriction d'accès aux endpoints API. | 
|  | BF-03 | Gestion du profil et **modification du mot de passe par l'utilisateur connecté** (ou réinitialisation par l'Admin). | 
| **Gestion des Étudiants** | BF-04 | CRUD complet des étudiants (inscription, consultation, modification, suppression). | 
|  | BF-05 | Consultation de l'historique académique (filières, semestres validés, notes et statuts). | 
|  | BF-06 | Recherche et filtrage des étudiants par filière, niveau ou CNE/Apogée. | 
| **Gestion des Enseignants** | BF-07 | CRUD complet des profils enseignants (spécialité, grade, coordonnées). | 
|  | BF-08 | Affectation des modules/matières aux enseignants. | 
|  | BF-09 | Consultation de la charge horaire et de l'emploi du temps personnel. | 
| **Gestion des Formations** | BF-10 | Création et gestion des filières, semestres, modules et crédits/coefficients. | 
|  | BF-11 | Association des étudiants aux filières et aux semestres en cours. | 
| **Planification (Emplois du temps)** | BF-12 | Création manuelle et **génération automatique** (algorithme glouton sur créneaux et salles prédéfinis) des emplois du temps par filière/semestre. | 
|  | BF-13 | **Détection et prévention des conflits** (un enseignant, une salle ou un groupe ne peut avoir deux séances sur le même créneau). | 
| **Notes & Résultats** | BF-14 | Saisie et modification des notes par les enseignants (contrôle continu, examen final). | 
|  | BF-15 | Calcul automatique des moyennes par module et par semestre (pondérées par coefficients). | 
|  | BF-16 | Calcul des statuts de délibération (Admis, Rattrapage, Ajourné) et **génération des relevés de notes en PDF**. | 
| **Tableaux de Bord** | BF-17 | Affichage de KPI analytiques simples calculés en SQL/JPA (effectifs par filière, taux de réussite, moyenne générale) via 3–4 cartes Material-UI et un graphique. | 

### 1.3 Besoins Non-Fonctionnels (BNF)

* **Sécurité** : Authentification stateless via JWT, hachage des mots de passe (BCrypt), protection CORS et validation stricte des entrées (DTOs avec `@Valid`).

* **Performance** : Temps de réponse moyen des requêtes API REST inférieur à $500\text{ ms}$ et pagination sur les listes volumineuses (étudiants, notes).

* **Maintenabilité & Qualité** : Architecture en couches côté Backend (`Controller` $\rightarrow$ `Service` $\rightarrow$ `Repository`), séparation Frontend/Backend, couverture de tests unitaires $\ge 60\%$.

* **Portabilité & Déploiement** : Conteneurisation complète via **Docker** et **Docker Compose** (démarrage en une commande) et intégration continue via **GitHub Actions**.

* **Ergonomie** : Interface web responsive et intuitive conçue avec **React.js** et **Material-UI**.

## 2. Conception UML et BPMN

### 2.1 Diagramme de Cas d'Utilisation (Use Case)

```
flowchart LR
    Admin([Administrateur])
    Ens([Enseignant])
    Etu([Étudiant])

    subgraph SmartCampus [Système SmartCampus]
        UC1(S'authentifier / JWT)
        UC2(Gérer les Étudiants CRUD)
        UC3(Gérer les Enseignants & Affectations)
        UC4(Gérer les Filières, Modules & Semestres)
        UC5(Générer Emploi du temps sans conflits)
        UC6(Valider Délibérations)
        UC7(Saisir les Notes)
        UC8(Consulter Emploi du temps)
        UC9(Consulter Notes & Historique)
        UC10(Télécharger Relevé PDF)
        UC11(Consulter Tableau de Bord)
    end

    Admin --> UC1
    Admin --> UC2
    Admin --> UC3
    Admin --> UC4
    Admin --> UC5
    Admin --> UC6
    Admin --> UC11

    Ens --> UC1
    Ens --> UC7
    Ens --> UC8
    Ens --> UC11

    Etu --> UC1
    Etu --> UC8
    Etu --> UC9
    Etu --> UC10
    Etu --> UC11

```

### 2.2 Diagramme de Classes (Modèle de Données)

Ce diagramme définit les entités JPA/Hibernate qui seront mappées vers la base de données relationnelle **MySQL 8**.

> **Note d'implémentation JPA :** Pour l'héritage `Utilisateur` $\leftarrow$ `Etudiant` / `Enseignant`, la stratégie retenue est **`@Inheritance(strategy = InheritanceType.JOINED)`** (une table mère `utilisateurs` et des tables filles normalisées), ou une association `@OneToOne` vers `Utilisateur` si l'équipe privilégie la simplicité des DTOs CRUD.

```
classDiagram
    class Utilisateur {
        +Long id
        +String nom
        +String prenom
        +String email
        +String motDePasse
        +Role role
        +Boolean actif
    }

    class Etudiant {
        +String cne
        +Date dateNaissance
        +String statutAcademique
    }

    class Enseignant {
        +String matricule
        +String specialite
        +String grade
    }

    class Filiere {
        +Long id
        +String code
        +String intitule
        +String description
    }

    class Semestre {
        +Long id
        +String code
        +String anneeUniversitaire
    }

    class Module {
        +Long id
        +String code
        +String intitule
        +Double coefficient
        +Integer credits
    }

    class Seance {
        +Long id
        +String jour
        +Time heureDebut
        +Time heureFin
        +String salle
        +String typeSeance
    }

    class Note {
        +Long id
        +Double noteCC
        +Double noteExamen
        +Double moyenneModule
        +String statutDeliberation
    }

    Utilisateur <|-- Etudiant
    Utilisateur <|-- Enseignant

    Filiere "1" --> "*" Etudiant : inscrit
    Filiere "1" --> "*" Semestre : contient
    Semestre "1" --> "*" Module : regroupe
    Enseignant "1" --> "*" Module : enseigne

    Module "1" --> "*" Seance : planifie
    Enseignant "1" --> "*" Seance : anime

    Etudiant "1" --> "*" Note : obtient
    Module "1" --> "*" Note : evalue

```

### 2.3 Diagrammes de Séquence (Flux Critiques)

#### A. Authentification JWT

```
sequenceDiagram
    actor User as Utilisateur
    participant Front as React.js (Axios)
    participant AuthCtrl as AuthController (Spring)
    participant Security as Spring Security / JWT
    participant DB as MySQL 8

    User->>Front: Saisit email & mot de passe
    Front->>AuthCtrl: POST /api/auth/login
    AuthCtrl->>Security: Authentifier credentials
    Security->>DB: Vérifier utilisateur & hash BCrypt
    DB-->>Security: Utilisateur valide + Rôle
    Security-->>AuthCtrl: Génère Token JWT signé
    AuthCtrl-->>Front: 200 OK (JWT + infos profil)
    Front->>Front: Stocke JWT (Redux / LocalStorage)
    Front-->>User: Redirige vers le Dashboard du rôle

```

#### B. Saisie des Notes et Génération du Relevé PDF

```
sequenceDiagram
    actor Ens as Enseignant
    actor Etu as Étudiant
    participant Front as React.js
    participant NoteCtrl as NoteController
    participant NoteSvc as NoteService
    participant PDFSvc as PdfGeneratorService
    participant DB as MySQL 8

    Ens->>Front: Saisit noteCC & noteExamen
    Front->>NoteCtrl: POST /api/notes (Header: Bearer JWT)
    NoteCtrl->>NoteSvc: Calculer moyenneModule & statut
    NoteSvc->>DB: Sauvegarder Note
    DB-->>NoteCtrl: 201 Created
    NoteCtrl-->>Front: Confirmation saisie

    Etu->>Front: Clique sur "Télécharger Relevé PDF"
    Front->>NoteCtrl: GET /api/notes/releve/{etudiantId}/pdf
    NoteCtrl->>DB: Récupérer notes & moyennes du semestre
    NoteCtrl->>PDFSvc: Générer flux binaire PDF
    PDFSvc-->>Front: Fichier application/pdf
    Front-->>Etu: Téléchargement du relevé

```

### 2.4 Modélisation Métier (BPMN) — Processus de Planification d'Emploi du Temps

Le processus métier de génération automatique d'emploi du temps repose sur un **algorithme glouton** parcourant les modules du semestre :

1. **Début (Admin)** : Sélection de la filière et du semestre à planifier.

2. **Collecte des données (Système)** : Récupération des modules, enseignants assignés et de la liste prédéfinie des créneaux (Lundi–Vendredi, tranches de 2h) et salles (`S1` à `S10`).

3. **Attribution d'un créneau (Système)** : Sélection du premier créneau candidat `(Jour, Heure, Salle, Enseignant)`.

4. **Passerelle de décision (Conflit détecté ?)** :

   * *Si Oui* (salle occupée, enseignant déjà pris ou filière occupée sur ce créneau) $\rightarrow$ Rejet du créneau et passage automatique au créneau libre suivant.

   * *Si Non* $\rightarrow$ Validation et enregistrement de la séance en base de données.

5. **Fin** : Publication de l'emploi du temps visible immédiatement par les enseignants et les étudiants.

## 3. Architecture Technique

L'application repose sur une **architecture 3-tiers découplée** (Frontend SPA + Backend API REST + Base de données relationnelle), entièrement conteneurisée :

* **Couche Présentation (Frontend)** :

  * **React.js** avec **Material-UI (MUI)** pour les composants d'interface.

  * **Redux** dédié à l'état global (`authSlice` : utilisateur connecté, token JWT, notifications), tandis que les écrans CRUD utilisent l'état local React (`useState`/`useEffect`) pour rester légers.

  * **Axios** (avec intercepteurs) pour attacher automatiquement le token JWT à chaque appel REST.

* **Couche Métier (Backend)** :

  * **Spring Boot** exposant une **API REST** sécurisée par **Spring Security + JWT**.

  * Architecture en couches : `Controller` (exposition REST) $\rightarrow$ `DTO / Mapper` (validation et sécurité des données) $\rightarrow$ `Service` (logique métier : détection de conflits, calcul des moyennes, génération PDF) $\rightarrow$ `Repository` (**Spring Data JPA / Hibernate**).

* **Couche Données** :

  * **MySQL 8** avec persistance des données via un volume Docker dédié.

* **DevOps & Industrialisation** :

  * **Docker & Docker Compose** : 3 services orchestrés (`frontend`, `backend`, `mysql`).

  * **GitHub Actions** : Pipeline CI/CD exécutant automatiquement les tests unitaires et la vérification du build à chaque `push`.