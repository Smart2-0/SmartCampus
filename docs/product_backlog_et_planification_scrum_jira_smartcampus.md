# Projet SmartCampus : Product Backlog & Planification SCRUM (Jira)

**Établissement :** ENSAM Meknès — Filière ILSI-4A

**Projet :** SmartCampus — Gestion Universitaire

**Outil de suivi :** Jira Software (Board Scrum)

**Cadence :** 2 Sprints d'1 semaine (14 jours au total — cycle intensif)

## 1. Organisation SCRUM & Paramètres Jira

* **Rôles de l'équipe** :

  * **Product Owner (PO)** : Définit la vision produit, priorise strictement le *Product Backlog* autour du scénario de démonstration et valide les incréments lors des *Sprint Reviews*.

  * **Scrum Master (SM)** : Anime les cérémonies, veille à la mise à jour quotidienne du tableau Jira (essentiel pour le *Burndown Chart*) et lève les blocages techniques ou organisationnels.

  * **Équipe de développement** : Estime les *User Stories* (Planning Poker / suite de Fibonacci), développe en parallèle (pôle Backend Spring Boot / pôle Frontend React), écrit les tests unitaires en continu et déploie les incréments.

* **Configuration du Board Jira** :

  * Colonnes du workflow : `To Do` $\rightarrow$ `In Progress` $\rightarrow$ `In Review / Testing` $\rightarrow$ `Done`.

  * Hiérarchie : **Epics** $\rightarrow$ **User Stories (US)** $\rightarrow$ **Sub-tasks (Tâches techniques courtes de 0,5 à 1 jour)**.

  * Indicateurs suivis : **Vélocité** comparée entre le Sprint 1 et le Sprint 2, et **2 Burndown Charts** (un par sprint) à capturer pour le rapport.

## 2. Découpage en Epics

| ID Epic | Nom de l'Epic | Objectif principal | 
| ----- | ----- | ----- | 
| **EP-01** | Socle, DevOps & Sécurité (JWT) | Initialiser l'architecture React/Spring/MySQL, Docker Compose, GitHub Actions et sécuriser les accès par rôles. | 
| **EP-02** | Gestion des Étudiants | Gérer le cycle de vie complet des étudiants et leur historique académique. | 
| **EP-03** | Enseignants, Formations & Planning | Gérer les enseignants, les filières/modules et générer des emplois du temps sans conflits (algorithme glouton). | 
| **EP-04** | Notes, Délibérations & PDF | Saisir les notes, calculer les moyennes/statuts et éditer les relevés PDF. | 
| **EP-05** | Analytics, Qualité & Finalisation | Afficher les KPIs simples par profil, valider la couverture de tests ($\ge 60\%$) et finaliser la documentation/démo. | 

## 3. Product Backlog Priorisé

| ID | Epic | User Story | Priorité (MoSCoW) | Story Points | Critères d'acceptation principaux | 
| ----- | ----- | ----- | ----- | ----- | ----- | 
| **US-01** | EP-01 | En tant qu'équipe technique, nous initialisons le monorepo (Spring Boot, React.js, MySQL 8), le squelette `docker-compose.yml` et le workflow CI GitHub Actions. | Must Have | 5 | `docker-compose up` démarre les 3 services, endpoint `/api/health` OK, pipeline CI vert. | 
| **US-02** | EP-01 | En tant qu'utilisateur, je veux m'authentifier par email/mot de passe afin d'accéder à mon espace sécurisé via JWT. | Must Have | 5 | Hachage BCrypt, token JWT valide, Redux `authSlice` + intercepteur Axios côté React. | 
| **US-03** | EP-01 | En tant qu'Admin, je veux gérer les comptes utilisateurs, leurs rôles (`ADMIN`, `ENSEIGNANT`, `ETUDIANT`) et la modification de mot de passe. | Must Have | 5 | Annotations `@PreAuthorize` actives, accès refusé (`403 Forbidden`) si non autorisé, tests unitaires Auth OK. | 
| **US-04** | EP-02 | En tant qu'Admin, je veux créer, consulter, modifier et supprimer un étudiant (CRUD) afin de maintenir le registre à jour. | Must Have | 5 | Endpoints `/api/etudiants` complets avec DTOs validés (`@Valid`), écran React/MUI opérationnel, persistance MySQL vérifiée. | 
| **US-05** | EP-02 | En tant qu'Admin ou Étudiant, je veux consulter l'historique académique d'un étudiant (filières, semestres, notes et statuts). | Must Have | 3 | Vue consolidée basée sur les notes et semestres existants, sans entité supplémentaire. | 
| **US-06** | EP-02 | En tant qu'Admin, je veux rechercher et filtrer les étudiants par filière ou CNE via l'interface React. | Should Have | 3 | Tableau Material-UI avec barre de recherche et filtre par filière. | 
| **US-07** | EP-03 | En tant qu'Admin, je veux gérer les profils enseignants (CRUD) et leur assigner des modules. | Must Have | 5 | CRUD Enseignants + association Enseignant $\leftrightarrow$ Modules fonctionnelle. | 
| **US-08** | EP-03 | En tant qu'Admin, je veux créer et gérer les filières, semestres, modules et crédits/coefficients. | Must Have | 5 | Arborescence complète Filière $\rightarrow$ Semestre $\rightarrow$ Module avec coefficients. | 
| **US-09** | EP-03 | En tant qu'Admin, je veux gérer les séances et générer automatiquement l'emploi du temps d'un semestre sans conflits. | Must Have | 8 | Algorithme glouton sur créneaux/salles prédéfinis vérifiant l'absence de conflit (salle, enseignant, filière). | 
| **US-10** | EP-03 | En tant qu'Enseignant ou Étudiant, je veux consulter mon emploi du temps hebdomadaire. | Should Have | 3 | Vue grille/calendrier hebdomadaire filtrée selon le profil connecté. | 
| **US-11** | EP-04 | En tant qu'Enseignant, je veux saisir et modifier les notes (CC et Examen) des étudiants de mes modules. | Must Have | 5 | Validation des bornes ($0 \le \text{note} \le 20$), accès restreint aux modules assignés à l'enseignant. | 
| **US-12** | EP-04 | En tant que Système/Admin, je veux calculer automatiquement les moyennes et statuts de délibération (Admis, Rattrapage, Ajourné). | Must Have | 5 | Calcul pondéré par coefficients exact, statuts calculés et affichés proprement. | 
| **US-13** | EP-04 | En tant qu'Étudiant, je veux télécharger mon relevé de notes officiel au format PDF. | Must Have | 5 | Génération d'un PDF structuré (en-tête ENSAM, notes, moyennes, décision) téléchargeable depuis React. | 
| **US-14** | EP-05 | En tant qu'utilisateur, je veux visualiser un tableau de bord analytique simple adapté à mon profil. | Should Have | 5 | KPIs calculés en SQL/JPA (effectifs, taux de réussite, moyenne générale) affichés dans 3–4 cartes MUI + 1 graphique. | 
| **US-15** | EP-05 | En tant qu'équipe, nous finalisons la suite de tests unitaires backend ($\ge 60\%$), le `README.md` et le scénario de démo Docker. | Must Have | 5 | Rapport de couverture $\ge 60\%$ généré, `docker-compose up` validé sur machine propre, démo répétée. | 

## 4. Planification des 2 Sprints (1 Sprint / Semaine)

| Sprint | Période | Priorité | User Stories incluses | Charge (Points) | Objectif du Sprint (Sprint Goal) | 
| ----- | ----- | ----- | ----- | ----- | ----- | 
| **Sprint 1** | **Semaine 1** *(Jours 1 à 7)* | Haute | US-01, US-02, US-03, US-04, US-05, US-07, US-08 *(+ US-06 si avance)* | **33 pts** *(36 pts avec US-06)* | Livrer le socle Docker/CI, l'authentification JWT avec les 3 rôles, le CRUD Étudiants/Historique et la gestion Enseignants & Formations, testés unitairement. | 
| **Sprint 2** | **Semaine 2** *(Jours 8 à 14)* | Haute / Moyenne | US-09, US-11, US-12, US-13, US-15 *(+ US-10, US-14 en Should Have)* | **28 pts** *(36 pts avec Should Have)* | Livrer la génération d'emplois du temps sans conflits, la saisie des notes avec relevé PDF, les dashboards, la couverture de tests $\ge 60\%$ et le package final prêt pour la soutenance. | 

> **Conseil de suivi Jira :** Dès le Jour 1, découpez chaque User Story en sous-tâches courtes (Backend / Frontend / Tests) afin de passer des tickets en `Done` dès le Jour 2 et d'obtenir deux courbes *Burndown* réalistes et régulières.

## 5. Definition of Ready (DoR) & Definition of Done (DoD)

### Definition of Ready (DoR) — Avant d'entrer dans un Sprint

* La User Story suit le format *« En tant que... je veux... afin de... »* et respecte les critères **INVEST**.

* Les critères d'acceptation sont clairement rédigés et testables.

* La story est estimée en Story Points par les développeurs et découpée en sous-tâches courtes.

* Le contrat d'API (endpoints et DTOs) est aligné entre le pôle Backend et le pôle Frontend.

### Definition of Done (DoD) — Pour passer en colonne `Done`

* Le code backend et frontend est implémenté, commenté et respecte les conventions de l'équipe.

* La Pull Request (PR) est relue et fusionnée sur `develop` (pipeline GitHub Actions au vert).

* Les tests unitaires associés passent avec succès (contribution continue à l'objectif global $\ge 60\%$).

* La fonctionnalité est vérifiée de bout en bout via `docker-compose up` (persistance MySQL confirmée) et validée par le Product Owner.

## 6. Cérémonies SCRUM à documenter dans le rapport

Pour chaque semaine, l'équipe archive dans `docs/scrum/` (et synthétise dans le rapport) les 4 cérémonies :

1. **Sprint Planning** (Jour 1 et Jour 8 — 1h max) : Sélection des US, définition du *Sprint Goal* et répartition des sous-tâches.

2. **Daily Scrum** (Jours 2 à 6 et Jours 9 à 12 — 10 min/jour) : Point rapide sur les 3 questions (*Fait hier / Prévu aujourd'hui / Blocages*) et mise à jour immédiate du Board Jira.

3. **Sprint Review** (Jour 7 et Jour 13 — 30 min) : Démonstration de l'incrément fonctionnel sous Docker au PO et capture du **Burndown Chart**.

4. **Sprint Retrospective** (Jour 7 et Jour 13 — 30 min) : Bilan interne (*Ce qui a bien marché / Ce qui peut être amélioré / Actions concrètes appliquées dès le Sprint 2*).