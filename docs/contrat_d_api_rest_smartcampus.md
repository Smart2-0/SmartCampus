# Contrat d'API REST — Projet SmartCampus

**Version :** 1.1 (clôture Sprint 1)  
**Base URL (Local / Docker) :** `http://localhost:8080/api`  
**Format des échanges :** `application/json` (sauf export PDF : `application/pdf`)  
**Authentification :** JWT Stateless via le header `Authorization: Bearer <token>`

---

## 1. Conventions Générales

### 1.1 Codes de statut HTTP
* `200 OK` : Requête réussie (GET, PUT, PATCH).
* `201 Created` : Ressource créée avec succès (POST).
* `204 No Content` : Suppression réussie (DELETE).
* `400 Bad Request` : Erreur de validation (`@Valid`) ou règle métier non respectée (ex. note hors `[0, 20]`).
* `401 Unauthorized` : Identifiants invalides, token manquant ou expiré.
* `403 Forbidden` : Utilisateur authentifié mais rôle insuffisant (`@PreAuthorize`) ou compte désactivé.
* `404 Not Found` : Ressource introuvable.
* `409 Conflict` : Conflit de données (email/CNE/matricule/code déjà existant, module déjà affecté à un autre enseignant, suppression bloquée par des données liées, conflit d'emploi du temps salle/enseignant/filière).

### 1.2 Format standard des erreurs (`GlobalExceptionHandler`)
```json
{
  "timestamp": "2026-12-07T19:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Description claire de l'erreur",
  "path": "/api/etudiants",
  "validationErrors": {
    "email": "L'adresse email est invalide"
  }
}
```

### 1.3 Format de pagination (Spring Data `Page`)
Paramètres de requête standard : `?page=0&size=10&sort=nom,asc`
```json
{
  "content": [ ... ],
  "totalElements": 42,
  "totalPages": 5,
  "size": 10,
  "number": 0
}
```

---

## 2. Santé & Authentification (`SMAR-6`, `SMAR-7`, `SMAR-8`)

### `GET /api/health` *(Public)*
Vérifie l'état du backend et de la base MySQL.
* **Réponse `200 OK` :**
```json
{
  "status": "UP",
  "service": "smartcampus-backend",
  "database": "UP",
  "timestamp": "2026-12-07T18:52:34Z"
}
```

### `POST /api/auth/login` *(Public)*
Authentifie un utilisateur et retourne un jeton JWT.
* **Requête :**
```json
{
  "email": "admin@smartcampus.ma",
  "motDePasse": "Admin@2026"
}
```
* **Réponse `200 OK` :**
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "type": "Bearer",
  "user": {
    "id": 1,
    "nom": "Admin",
    "prenom": "SmartCampus",
    "email": "admin@smartcampus.ma",
    "role": "ADMIN",
    "actif": true
  }
}
```

### `GET /api/auth/me` *(Authentifié : tous rôles)*
Retourne le profil de l'utilisateur actuellement connecté.
* **Réponse `200 OK` :** objet `user` (idem ci-dessus).

### `PUT /api/auth/password` *(Authentifié : tous rôles)*
Permet à l'utilisateur connecté de modifier son propre mot de passe.
* **Requête :**
```json
{
  "ancienMotDePasse": "Admin@2026",
  "nouveauMotDePasse": "NouveauPass@2026"
}
```
* **Réponse `200 OK` :** `{ "message": "Mot de passe modifié avec succès" }`

---

## 3. Gestion des Comptes & Rôles (`SMAR-8`) — Rôle `ADMIN` uniquement

| Méthode | Endpoint | Description | Requête / Paramètres | Réponse |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/users` | Lister les comptes | `?role=ETUDIANT` *(optionnel)* | `200 OK` : Liste `UserProfileResponse` |
| `POST` | `/api/users` | Créer un compte **administrateur** | `{ nom, prenom, email, motDePasse, role: "ADMIN" }` | `201 Created` : `UserProfileResponse` |
| `PUT` | `/api/users/{id}/role` | Promouvoir un compte sans profil en administrateur | `{ "role": "ADMIN" }` | `200 OK` : `UserProfileResponse` |
| `PATCH` | `/api/users/{id}/status` | Activer / Désactiver | `{ "actif": false }` | `200 OK` : `UserProfileResponse` |
| `PUT` | `/api/users/{id}/reset-password` | Réinitialiser le mot de passe | `{ "nouveauMotDePasse": "Temp@2026" }` | `200 OK` : `{ "message": "..." }` |

> **Règle de cohérence (v1.1).** Un compte `ETUDIANT` ou `ENSEIGNANT` doit toujours avoir son profil métier (CNE, filière, matricule...). Ces comptes se créent donc uniquement via `POST /api/etudiants` et `POST /api/enseignants`. `POST /api/users` et `PUT /api/users/{id}/role` refusent tout autre rôle que `ADMIN` (`400 Bad Request`), et le rôle d'un compte qui a déjà un profil métier n'est pas modifiable (`roleModifiable: false`). Désactiver un compte enseignant via `PATCH /status` libère aussi ses modules.

---

## 4. Gestion des Étudiants (`SMAR-9`, `SMAR-10`, `SMAR-11`)

| Méthode | Endpoint | Rôles autorisés | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/etudiants` | `ADMIN`, `ENSEIGNANT` | Liste paginée, triée par nom (`?page=0&size=10&search=&filiereId=&inclureInactifs=false`) |
| `GET` | `/api/etudiants/{id}` | `ADMIN`, `ENSEIGNANT`, `ETUDIANT` *(soi-même)* | Détail d'un étudiant |
| `POST` | `/api/etudiants` | `ADMIN` | Créer un étudiant (et son compte `Utilisateur`) |
| `PUT` | `/api/etudiants/{id}` | `ADMIN` | Modifier un étudiant |
| `DELETE` | `/api/etudiants/{id}` | `ADMIN` | Désactiver un étudiant (suppression logique, `204 No Content`) |
| `GET` | `/api/etudiants/{id}/historique` | `ADMIN`, `ETUDIANT` *(soi-même)* | Historique académique (filière, semestres, notes, statuts) |

* **Paramètres de recherche (`SMAR-11`) :**
  * `search` : recherche partielle, insensible à la casse, sur le nom, le prénom, le CNE et l'email ;
  * `filiereId` : restreint aux étudiants de la filière ;
  * `inclureInactifs` : `true` affiche aussi les comptes désactivés. Ce paramètre n'est pris en compte que pour un `ADMIN`. Pour un `ENSEIGNANT`, la liste ne contient que les étudiants actifs.

* **Payload `POST / PUT /api/etudiants` :**
```json
{
  "nom": "El Amrani",
  "prenom": "Youssef",
  "email": "youssef.elamrani@smartcampus.ma",
  "motDePasse": "Etudiant@2026",
  "cne": "M130012345",
  "dateNaissance": "2003-05-14",
  "statutAcademique": "INSCRIT",
  "filiereId": 1
}
```

* **Réponse `GET /api/etudiants/{id}/historique` (`200 OK`, `SMAR-10`) :**
```json
{
  "etudiantId": 3,
  "nomComplet": "Youssef El Idrissi",
  "cne": "DEMO-ETU-001",
  "filiere": "ILSI - Ingénierie Logicielle et Systèmes Intelligents",
  "actif": true,
  "semestres": [
    {
      "semestreId": 1,
      "semestreCode": "S7",
      "anneeUniversitaire": "2026-2027",
      "filiere": "ILSI - Ingénierie Logicielle et Systèmes Intelligents",
      "complet": true,
      "moyenneSemestre": 13.55,
      "statutDeliberation": "ADMIS",
      "notes": [
        {
          "moduleId": 1,
          "moduleCode": "INF-401",
          "moduleIntitule": "Architecture Microservices",
          "coefficient": 2.0,
          "credits": 4,
          "noteCC": 14.0,
          "noteExamen": 15.5,
          "moyenneModule": 14.9,
          "statut": "ADMIS"
        }
      ]
    }
  ]
}
```
* **Règles de calcul** (`RegleDeliberation`, réutilisées par le calcul des notes du Sprint 2) :
  * moyenne du module = CC × 0,40 + Examen × 0,60, arrondie à 2 décimales. Les poids se règlent avec `GRADE_CC_WEIGHT` et `GRADE_EXAM_WEIGHT` ;
  * moyenne du semestre = moyenne des modules pondérée par les coefficients. Elle n'est calculée que si tous les modules du semestre ont une moyenne. Sinon `complet: false`, et `moyenneSemestre` et `statutDeliberation` valent `null` ;
  * statut : `ADMIS` si la moyenne est ≥ 12, `RATTRAPAGE` si elle est ≥ 8, sinon `AJOURNE`.
* L'historique liste les semestres de la filière actuelle et ceux où l'étudiant a des notes (ancienne filière comprise), du plus ancien au plus récent. Il reste consultable par l'`ADMIN` pour un étudiant désactivé.

---

## 5. Gestion des Enseignants (`SMAR-12`)

| Méthode | Endpoint | Rôles autorisés | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/enseignants` | `ADMIN` | Liste de tous les enseignants (actifs et désactivés), triée par nom |
| `GET` | `/api/enseignants/{id}` | `ADMIN`, `ENSEIGNANT` *(soi-même)* | Détail d'un enseignant |
| `POST` | `/api/enseignants` | `ADMIN` | Créer un enseignant et son compte (`201 Created` + `Location`) |
| `PUT` | `/api/enseignants/{id}` | `ADMIN` | Modifier un enseignant |
| `PUT` | `/api/enseignants/{id}/modules` | `ADMIN` | Remplacer la liste des modules affectés : `{ "moduleIds": [1, 2] }` |
| `DELETE` | `/api/enseignants/{id}` | `ADMIN` | Désactiver un enseignant et libérer ses modules (`204 No Content`) |
| `GET` | `/api/enseignants/{id}/modules` | `ADMIN`, `ENSEIGNANT` *(soi-même)* | Modules affectés à cet enseignant |

* **Payload `POST /api/enseignants` :**
```json
{
  "nom": "Bennani",
  "prenom": "Karim",
  "email": "k.bennani@smartcampus.ma",
  "motDePasse": "Enseignant@2026",
  "matricule": "ENS-2026-01",
  "specialite": "Génie Logiciel",
  "grade": "Professeur Habilité",
  "moduleIds": [4]
}
```
* **Payload `PUT /api/enseignants/{id}` :** idem, sans `motDePasse`. Si `moduleIds` est absent ou `null`, les affectations restent inchangées. Une liste vide retire tous les modules.
* **Réponse `EnseignantResponse` :**
```json
{
  "id": 2,
  "nom": "Bennani",
  "prenom": "Karim",
  "email": "k.bennani@smartcampus.ma",
  "matricule": "ENS-2026-01",
  "specialite": "Génie Logiciel",
  "grade": "Professeur Habilité",
  "actif": true,
  "modules": [
    { "id": 4, "code": "INF-404", "intitule": "...", "semestreId": 2, "semestreCode": "S8", "filiereId": 1, "filiereCode": "ILSI" }
  ]
}
```
* **Règles d'affectation :**
  * un module a au plus un enseignant ;
  * affecter un module déjà tenu par un autre enseignant renvoie `409`, avec le code du module et le nom de son titulaire actuel ;
  * un module inconnu renvoie `404`, un identifiant en double dans la liste renvoie `400` ;
  * un enseignant désactivé ne peut pas recevoir de module (`409`) ;
  * un matricule ou un email déjà utilisé renvoie `409`.

---

## 6. Gestion des Formations (`SMAR-13`)

### 6.1 Filières (`/api/filieres`)
* `GET /api/filieres` *(Authentifié)* — Lister les filières.
* `POST /api/filieres` *(`ADMIN`)* — Créer : `{ "code": "ILSI", "intitule": "Ingénierie Logicielle", "description": "..." }`.
* `PUT /api/filieres/{id}` *(`ADMIN`)* — Modifier.
* `DELETE /api/filieres/{id}` *(`ADMIN`)* — Supprimer (`204 No Content`). Renvoie `409` tant que la filière a des semestres ou des étudiants inscrits.

### 6.2 Semestres (`/api/semestres`)
* `GET /api/semestres?filiereId=1` *(Authentifié)* — Lister les semestres (filtrable par filière).
* `POST /api/semestres` *(`ADMIN`)* — Créer : `{ "code": "S7", "anneeUniversitaire": "2026-2027", "filiereId": 1 }`.
  * le `code` suit le format `S1` à `S10` et est normalisé en majuscules ;
  * l'`anneeUniversitaire` suit le format `AAAA-AAAA` et couvre deux années consécutives. Sinon : `400` ;
  * le triplet code, année et filière est unique (`409`).
* `PUT /api/semestres/{id}` *(`ADMIN`)* — Modifier (mêmes règles).
* `DELETE /api/semestres/{id}` *(`ADMIN`)* — Supprimer (`204 No Content`). Renvoie `409` tant que le semestre contient des modules.

### 6.3 Modules (`/api/modules`)
* `GET /api/modules?semestreId=1&filiereId=1` *(Authentifié)* — Lister les modules (filtrable par semestre et/ou filière).
* `POST /api/modules` *(`ADMIN`)* — Créer :
```json
{
  "code": "INF-401",
  "intitule": "Architecture Microservices",
  "coefficient": 2.0,
  "credits": 4,
  "semestreId": 1,
  "enseignantId": 2
}
```
* `enseignantId` est **facultatif**. Il désigne un enseignant **actif** (`404` s'il est inconnu, `409` s'il est désactivé). C'est le deuxième moyen d'affecter un module, en plus de `PUT /api/enseignants/{id}/modules`.
* **Réponse `ModuleResponse` :**
```json
{
  "id": 1,
  "code": "INF-401",
  "intitule": "Architecture Microservices",
  "coefficient": 2.0,
  "credits": 4,
  "semestreId": 1,
  "semestreCode": "S7",
  "filiereId": 1,
  "filiereCode": "ILSI",
  "enseignantId": 2,
  "enseignantNomComplet": "Karim Bennani"
}
```
* `PUT /api/modules/{id}` *(`ADMIN`)* — Modifier (remplacement complet : `enseignantId` absent ou `null` retire l'enseignant).
* `DELETE /api/modules/{id}` *(`ADMIN`)* — Supprimer (`204 No Content`). Renvoie `409` si des notes y sont enregistrées.

---

## 7. Emplois du Temps & Conflits (`SMAR-14` / US-09, `SMAR-15` / US-10)

### 7.1 Planification (`SMAR-14`) — Rôle `ADMIN`

| Méthode | Endpoint | Rôles autorisés | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/emplois-du-temps/configuration` | `ADMIN` | Jours, créneaux, salles et types de séance prédéfinis |
| `POST` | `/api/emplois-du-temps/generer/{semestreId}?remplacer=false` | `ADMIN` | Génère l'emploi du temps du semestre (algorithme glouton sans conflit). `remplacer=true` supprime d'abord les séances du semestre. |
| `GET` | `/api/emplois-du-temps/semestre/{semestreId}` | `ADMIN`, `ENSEIGNANT`, `ETUDIANT` | Séances d'un semestre, triées par jour puis par heure |
| `POST` | `/api/seances` | `ADMIN` | Ajoute une séance (`201 Created` + `Location`). Renvoie `409` en cas de conflit. |
| `PUT` | `/api/seances/{id}` | `ADMIN` | Modifie une séance (mêmes contrôles) |
| `DELETE` | `/api/seances/{id}` | `ADMIN` | Supprime une séance (`204 No Content`) |

* **Payload `POST / PUT /api/seances` :**
```json
{
  "jour": "LUNDI",
  "heureDebut": "08:30",
  "heureFin": "10:30",
  "salle": "A101",
  "typeSeance": "COURS",
  "moduleId": 1,
  "enseignantId": 2
}
```
  * `jour` : `LUNDI` à `VENDREDI` ; `typeSeance` : `COURS`, `TD` ou `TP` ;
  * `enseignantId` est **facultatif**. L'enseignant d'une séance est toujours celui du module. S'il est fourni, il doit lui correspondre (`409` sinon) ;
  * le module doit avoir un enseignant actif (`409`), et `heureDebut` doit précéder `heureFin` (`400`).
* **Réponse `SeanceResponse` :**
```json
{
  "id": 7, "jour": "LUNDI", "heureDebut": "08:30:00", "heureFin": "10:30:00",
  "salle": "A101", "typeSeance": "COURS",
  "moduleId": 1, "moduleCode": "INF-401", "moduleIntitule": "Architecture Microservices",
  "semestreId": 1, "semestreCode": "S7", "anneeUniversitaire": "2026-2027", "filiereCode": "ILSI",
  "enseignantId": 2, "enseignantNomComplet": "Salma Bennani"
}
```
* **Réponse de la génération :**
```json
{
  "semestreId": 1, "semestreCode": "S7",
  "seancesCreees": 2, "seancesSupprimees": 0,
  "modulesNonPlanifies": [ { "moduleId": 3, "moduleCode": "INF-403", "raison": "Aucun enseignant actif n'est affecté à ce module" } ],
  "seances": [ "... emploi du temps complet du semestre ..." ]
}
```
* **Règle de conflit :** deux séances sont en conflit si elles se chevauchent le même jour, pendant la **même période**, et qu'elles partagent **la salle, l'enseignant ou le semestre** (même groupe d'étudiants). La même période signifie la même année universitaire et la même parité de semestre : S1, S3, S5… au premier semestre de l'année, S2, S4, S6… au second. Le message `409` précise le conflit, par exemple « Conflit de salle : A101 est déjà occupée le LUNDI 08:30–10:30 (INF-402) ».
* **Algorithme glouton :**
  * les modules du semestre sont traités par code ;
  * pour chaque module, une séance `COURS` est placée dans le premier créneau et la première salle libres, en commençant par les jours les moins chargés pour ce semestre ;
  * un module sans enseignant actif, ou sans créneau libre, n'est pas placé : il est listé dans `modulesNonPlanifies` sans bloquer les autres ;
  * une seconde génération sans `remplacer` ne duplique pas les modules déjà planifiés.
* **Configuration :** salles et créneaux via `PLANNING_SALLES` (défaut `A101,A102,B201,Amphi 1`) et `PLANNING_CRENEAUX` (défaut `08:30-10:30,10:45-12:45,14:00-16:00,16:15-18:15`).
* Un module planifié ne peut pas être supprimé (`409`) tant que ses séances existent.

### 7.2 Consultation (`SMAR-15`) — Enseignant et étudiant

| Méthode | Endpoint | Rôles autorisés | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/emplois-du-temps/enseignant/{enseignantId}?semestreId=` | `ADMIN`, `ENSEIGNANT` *(soi-même)* | Séances des modules de l'enseignant. Sans `semestreId` : tous ses semestres planifiés. |
| `GET` | `/api/emplois-du-temps/etudiant/{etudiantId}?semestreId=` | `ADMIN`, `ETUDIANT` *(soi-même)* | Séances de la filière de l'étudiant. Sans `semestreId` : le semestre planifié le plus récent. |

* **Réponse `EmploiDuTempsResponse` :**
```json
{
  "semestres": [ { "id": 1, "code": "S7", "anneeUniversitaire": "2026-2027", "filiereCode": "ILSI" } ],
  "semestreId": 1,
  "seances": [ "... SeanceResponse triées par jour puis par heure ..." ]
}
```
  * `semestres` : les semestres qui ont au moins une séance pour cet utilisateur, du plus récent au plus ancien ; ils alimentent la liste de choix de l'écran ;
  * `semestreId` : le semestre affiché (`null` pour un enseignant qui consulte tous ses semestres) ;
  * un étudiant sans filière, ou dont la filière n'est pas encore planifiée, reçoit des listes vides (`200`) ;
  * un `semestreId` absent de `semestres` renvoie `404`, un identifiant inconnu aussi ; un autre enseignant ou un autre étudiant reçoit `403`.

---

## 8. Notes, Délibérations & Relevé PDF (`SMAR-16` / US-11, `SMAR-17` / US-12, `SMAR-18` / US-13)

### 8.1 Saisie des notes (`SMAR-16`)

| Méthode | Endpoint | Rôles autorisés | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/notes/modules` | `ADMIN`, `ENSEIGNANT` | Modules dont l'utilisateur peut saisir les notes (les siens pour un enseignant, tous pour l'Admin), avec l'avancement de la saisie |
| `GET` | `/api/notes/module/{moduleId}` | `ADMIN`, `ENSEIGNANT` *(titulaire du module)* | Feuille de notes : étudiants actifs de la filière du module, plus ceux qui y ont déjà une note |
| `POST` | `/api/notes` | `ADMIN`, `ENSEIGNANT` *(titulaire du module)* | Saisit la note (`201 Created` + `Location`) ou la met à jour si elle existe (`200 OK`) |
| `DELETE` | `/api/notes/{id}` | `ADMIN`, `ENSEIGNANT` *(titulaire du module)* | Efface une note saisie par erreur (`204 No Content`) |
| `GET` | `/api/notes/etudiant/{etudiantId}` | `ADMIN`, `ETUDIANT` *(soi-même)* | Notes et moyennes de l'étudiant |

* **Payload `POST /api/notes` :**
```json
{
  "etudiantId": 3,
  "moduleId": 1,
  "noteCC": 14.5,
  "noteExamen": 16.0
}
```
* **Règles :**
  * chaque note est comprise entre 0 et 20, avec au plus 2 décimales ; au moins une des deux notes est fournie (`400` avec `validationErrors` sinon) ;
  * la saisie peut se faire en deux temps (CC puis examen) : `moyenneModule` et `statutDeliberation` restent `null` tant qu'une note manque ;
  * `moyenneModule` = CC × 40 % + examen × 60 %, arrondie à 2 décimales ; `ADMIS` ≥ 12, `RATTRAPAGE` ≥ 8, `AJOURNE` en dessous ;
  * un enseignant qui n'est pas titulaire du module reçoit `403` ; un module ou un étudiant inconnu donne `404` ;
  * l'étudiant doit être inscrit dans la filière du module (`400`) et son compte doit être actif (`409`).
* **Réponse `201 Created` / `200 OK` :**
```json
{
  "id": 10,
  "etudiantId": 3,
  "etudiantNom": "Youssef El Idrissi",
  "etudiantCne": "DEMO-ETU-001",
  "moduleId": 1,
  "moduleCode": "INF-401",
  "moduleIntitule": "Architecture Microservices",
  "noteCC": 14.5,
  "noteExamen": 16.0,
  "moyenneModule": 15.4,
  "statutDeliberation": "ADMIS",
  "dateSaisie": "2026-12-11T10:15:00",
  "saisiePar": "Salma Bennani"
}
```
* **Feuille de notes `GET /api/notes/module/{moduleId}` :**
```json
{
  "module": {
    "id": 1, "code": "INF-401", "intitule": "Architecture Microservices", "coefficient": 2.0,
    "semestreId": 1, "semestreCode": "S7", "anneeUniversitaire": "2026-2027", "filiereCode": "ILSI",
    "enseignantNomComplet": "Salma Bennani", "etudiantsInscrits": 2, "notesCompletes": 1
  },
  "lignes": [
    {
      "etudiantId": 3, "cne": "DEMO-ETU-001", "nomComplet": "Youssef El Idrissi",
      "modifiable": true, "motifLectureSeule": null,
      "noteId": 10, "noteCC": 14.0, "noteExamen": 15.5, "moyenneModule": 14.9, "statutDeliberation": "ADMIS",
      "dateSaisie": "2026-12-11T10:15:00", "saisiePar": "Salma Bennani"
    }
  ]
}
```
  * les lignes sont triées par nom ; un étudiant désactivé ou qui a changé de filière reste affiché avec sa note, en lecture seule (`modifiable: false`, `motifLectureSeule`).

### 8.2 Moyennes et délibération (`SMAR-17`) — Rôle `ADMIN`

| Méthode | Endpoint | Rôles autorisés | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/deliberations/semestre/{semestreId}` | `ADMIN` | Procès-verbal de délibération du semestre : synthèse, statistiques par module, résultats par étudiant |

* **Règle de calcul** (la même que l'historique académique et le relevé PDF) :
  * moyenne de module = CC × 40 % + examen × 60 % ;
  * moyenne de semestre = Σ (moyenne de module × coefficient) / Σ coefficients, arrondie à 2 décimales ;
  * la moyenne et la décision du semestre ne sont calculées que si **tous** les modules du semestre ont une moyenne ;
  * décision : `ADMIS` ≥ 12, `RATTRAPAGE` ≥ 8, `AJOURNE` en dessous.
* **Étudiants délibérés :** les étudiants actifs de la filière du semestre, plus ceux qui y ont des notes (désactivés ou changés de filière), triés par nom.
* **Réponse `200 OK` :**
```json
{
  "semestreId": 1, "semestreCode": "S7", "anneeUniversitaire": "2026-2027", "filiere": "ILSI - Ingénierie Logicielle",
  "totalCoefficients": 4.0,
  "synthese": {
    "effectif": 2, "complets": 1, "incomplets": 1, "admis": 1, "rattrapage": 0, "ajournes": 0,
    "tauxReussite": 100.0, "moyenneGenerale": 13.55, "meilleureMoyenne": 13.55, "plusBasseMoyenne": 13.55
  },
  "modules": [
    { "moduleId": 1, "code": "INF-401", "intitule": "Architecture Microservices", "coefficient": 2.0, "credits": 4,
      "notesCompletes": 1, "moyenneClasse": 14.9, "admis": 1 }
  ],
  "resultats": [
    { "etudiantId": 3, "cne": "DEMO-ETU-001", "nomComplet": "Youssef El Idrissi", "actif": true,
      "complet": true, "modulesNotes": 2, "moyenneSemestre": 13.55, "statutDeliberation": "ADMIS", "rang": 1,
      "notes": [ "... une ligne par module (format de l'historique académique) ..." ] }
  ]
}
```
  * `tauxReussite` : admis / semestres complets × 100, à 1 décimale (`null` si aucun semestre complet) ;
  * `rang` : rang par moyenne décroissante parmi les semestres complets, les ex aequo partagent le même rang (`null` si incomplet) ;
  * un semestre inconnu renvoie `404`.

### 8.3 Relevé de notes PDF (`SMAR-18`)

| Méthode | Endpoint | Rôles autorisés | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/notes/releve/{etudiantId}/pdf` | `ADMIN`, `ETUDIANT` *(soi-même)* | Télécharge le relevé de notes (`Content-Type: application/pdf`) |

* **En-tête de réponse :** `Content-Disposition: attachment; filename="releve-notes-<CNE>.pdf"`.
* **Contenu du PDF (A4) :**
  * en-tête ENSAM Meknès (Université Moulay Ismaïl), titre « RELEVÉ DE NOTES » ;
  * identité : nom et prénom, CNE, date de naissance si connue, filière, mention « Compte désactivé » le cas échéant ;
  * un tableau par semestre où l'étudiant a au moins une note : code, module, coefficient, crédits, CC, examen, moyenne, résultat ;
  * sous chaque tableau, la moyenne du semestre et la décision du jury, ou la mention « Semestre incomplet » ;
  * rappel de la règle de calcul, et pied de page avec la date d'édition et le numéro de page.
* Les moyennes et décisions sont celles de l'historique académique (§4) et de la délibération (§8.2).
* Un autre étudiant ou un enseignant reçoit `403`, un étudiant inconnu `404`.

---

## 9. Tableaux de Bord Analytiques (`SMAR-19` / US-14)

### `GET /api/dashboard/stats` *(Authentifié : adapté au rôle connecté)*
Retourne 4 indicateurs et les données d'un graphique selon le profil ; le champ `profil` indique la forme de la réponse. Les effectifs, le taux de réussite et les moyennes sont calculés en base (`count` / `avg` en JPQL).

* **Profil `ADMIN` :**
```json
{
  "profil": "ADMIN",
  "totalEtudiants": 120,
  "totalEnseignants": 18,
  "totalFilieres": 4,
  "totalModules": 32,
  "notesCompletes": 410,
  "tauxReussite": 84.5,
  "moyenneGenerale": 13.4,
  "etudiantsParFiliere": [
    { "filiere": "ILSI", "effectif": 45 },
    { "filiere": "GIIA", "effectif": 38 }
  ]
}
```
  * `totalEtudiants` / `totalEnseignants` : comptes actifs ;
  * `tauxReussite` : part des notes de module complètes avec une moyenne d'au moins 12, en % à 1 décimale (`null` sans note) ;
  * `moyenneGenerale` : moyenne des notes de module complètes, à 2 décimales ;
  * `etudiantsParFiliere` : étudiants actifs par filière, du plus grand effectif au plus petit, plus `Non affecté` s'il y en a.
* **Profil `ENSEIGNANT` :**
```json
{
  "profil": "ENSEIGNANT",
  "totalModules": 2, "etudiantsConcernes": 2, "notesCompletes": 3, "notesAttendues": 4,
  "avancementSaisie": 75.0, "moyenneModules": 13.0,
  "modules": [
    { "moduleId": 1, "code": "INF-401", "intitule": "Architecture Microservices", "semestreCode": "S7",
      "filiereCode": "ILSI", "etudiantsInscrits": 2, "notesCompletes": 2, "moyenne": 13.45 }
  ]
}
```
* **Profil `ETUDIANT` :**
```json
{
  "profil": "ETUDIANT",
  "filiere": "ILSI - Ingénierie Logicielle",
  "dernierSemestre": "S7 2026-2027", "derniereMoyenne": 13.55, "derniereDecision": "ADMIS",
  "modulesNotes": 3, "modulesValides": 2, "modulesEnAttente": 1, "seancesParSemaine": 2,
  "moyennesModules": [
    { "code": "INF-401", "intitule": "Architecture Microservices", "semestreCode": "S7", "moyenne": 14.9, "statut": "ADMIS" }
  ]
}
```
  * le dernier semestre est le dernier semestre **complet** de l'historique ; les valeurs viennent du même calcul que l'historique et la délibération.
