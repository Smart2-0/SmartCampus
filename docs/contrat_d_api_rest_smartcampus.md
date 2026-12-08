# Contrat d'API REST — Projet SmartCampus

**Version :** 1.0  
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
* `409 Conflict` : Conflit de données (email/CNE déjà existant, conflit d'emploi du temps salle/enseignant/filière).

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
| `POST` | `/api/users` | Créer un compte | `{ nom, prenom, email, motDePasse, role }` | `201 Created` : `UserProfileResponse` |
| `PUT` | `/api/users/{id}/role` | Modifier le rôle | `{ "role": "ENSEIGNANT" }` | `200 OK` : `UserProfileResponse` |
| `PATCH` | `/api/users/{id}/status` | Activer / Désactiver | `{ "actif": false }` | `200 OK` : `UserProfileResponse` |
| `PUT` | `/api/users/{id}/reset-password` | Réinitialiser le mot de passe | `{ "nouveauMotDePasse": "Temp@2026" }` | `200 OK` : `{ "message": "..." }` |

---

## 4. Gestion des Étudiants (`SMAR-9`, `SMAR-10`, `SMAR-11`)

| Méthode | Endpoint | Rôles autorisés | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/etudiants` | `ADMIN`, `ENSEIGNANT` | Liste paginée (`?page=0&size=10&search=&filiereId=`) |
| `GET` | `/api/etudiants/{id}` | `ADMIN`, `ENSEIGNANT`, `ETUDIANT` *(soi-même)* | Détail d'un étudiant |
| `POST` | `/api/etudiants` | `ADMIN` | Créer un étudiant (et son compte `Utilisateur`) |
| `PUT` | `/api/etudiants/{id}` | `ADMIN` | Modifier un étudiant |
| `DELETE` | `/api/etudiants/{id}` | `ADMIN` | Supprimer un étudiant (`204 No Content`) |
| `GET` | `/api/etudiants/{id}/historique` | `ADMIN`, `ETUDIANT` *(soi-même)* | Historique académique (filière, semestres, notes, statuts) |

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

* **Réponse `GET /api/etudiants/{id}/historique` (`200 OK`) :**
```json
{
  "etudiantId": 3,
  "nomComplet": "Youssef El Amrani",
  "cne": "M130012345",
  "filiere": "ILSI - Ingénierie Logicielle et Systèmes Intelligents",
  "semestres": [
    {
      "semestreCode": "S7",
      "anneeUniversitaire": "2026-2027",
      "moyenneSemestre": 14.25,
      "statutDeliberation": "ADMIS",
      "notes": [
        { "moduleIntitule": "Génie Logiciel", "moyenneModule": 15.0, "statut": "ADMIS" }
      ]
    }
  ]
}
```

---

## 5. Gestion des Enseignants (`SMAR-12`)

| Méthode | Endpoint | Rôles autorisés | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/enseignants` | `ADMIN` | Liste de tous les enseignants |
| `GET` | `/api/enseignants/{id}` | `ADMIN`, `ENSEIGNANT` *(soi-même)* | Détail d'un enseignant |
| `POST` | `/api/enseignants` | `ADMIN` | Créer un enseignant |
| `PUT` | `/api/enseignants/{id}` | `ADMIN` | Modifier un enseignant |
| `DELETE` | `/api/enseignants/{id}` | `ADMIN` | Supprimer un enseignant (`204 No Content`) |
| `GET` | `/api/enseignants/{id}/modules` | `ADMIN`, `ENSEIGNANT` | Liste des modules assignés à cet enseignant |

* **Payload `POST / PUT /api/enseignants` :**
```json
{
  "nom": "Bennani",
  "prenom": "Karim",
  "email": "k.bennani@smartcampus.ma",
  "motDePasse": "Enseignant@2026",
  "matricule": "ENS-2026-01",
  "specialite": "Génie Logiciel",
  "grade": "Professeur Habilité"
}
```

---

## 6. Gestion des Formations (`SMAR-13`)

### 6.1 Filières (`/api/filieres`)
* `GET /api/filieres` *(Authentifié)* — Lister les filières.
* `POST /api/filieres` *(`ADMIN`)* — Créer : `{ "code": "ILSI", "intitule": "Ingénierie Logicielle", "description": "..." }`.
* `PUT /api/filieres/{id}` *(`ADMIN`)* — Modifier.
* `DELETE /api/filieres/{id}` *(`ADMIN`)* — Supprimer (`204 No Content`).

### 6.2 Semestres (`/api/semestres`)
* `GET /api/semestres?filiereId=1` *(Authentifié)* — Lister les semestres (filtrable par filière).
* `POST /api/semestres` *(`ADMIN`)* — Créer : `{ "code": "S7", "anneeUniversitaire": "2026-2027", "filiereId": 1 }`.
* `PUT /api/semestres/{id}` *(`ADMIN`)* — Modifier.
* `DELETE /api/semestres/{id}` *(`ADMIN`)* — Supprimer (`204 No Content`).

### 6.3 Modules (`/api/modules`)
* `GET /api/modules?semestreId=1` *(Authentifié)* — Lister les modules (filtrable par semestre).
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
* `PUT /api/modules/{id}` *(`ADMIN`)* — Modifier (et/ou réaffecter `enseignantId`).
* `DELETE /api/modules/{id}` *(`ADMIN`)* — Supprimer (`204 No Content`).

---

## 7. Emplois du Temps & Conflits (`US-09`, `US-10`)

| Méthode | Endpoint | Rôles autorisés | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/emplois-du-temps/generer/{semestreId}` | `ADMIN` | Génère automatiquement l'emploi du temps du semestre (algorithme glouton sans conflits) |
| `GET` | `/api/emplois-du-temps/semestre/{semestreId}` | `ADMIN`, `ENSEIGNANT`, `ETUDIANT` | Consulte les séances d'un semestre |
| `GET` | `/api/emplois-du-temps/enseignant/{enseignantId}` | `ADMIN`, `ENSEIGNANT` | Consulte l'emploi du temps d'un enseignant |
| `POST` | `/api/seances` | `ADMIN` | Ajoute manuellement une séance (retourne `409 Conflict` si conflit salle/enseignant/semestre) |
| `DELETE` | `/api/seances/{id}` | `ADMIN` | Supprime une séance (`204 No Content`) |

* **Payload `POST /api/seances` :**
```json
{
  "jour": "LUNDI",
  "heureDebut": "08:30",
  "heureFin": "10:30",
  "salle": "S1",
  "typeSeance": "COURS",
  "moduleId": 1,
  "enseignantId": 2
}
```

---

## 8. Notes, Délibérations & Relevé PDF (`US-11`, `US-12`, `US-13`)

| Méthode | Endpoint | Rôles autorisés | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/notes` | `ADMIN`, `ENSEIGNANT` | Saisir ou mettre à jour une note (calcul auto de `moyenneModule` et `statutDeliberation`) |
| `GET` | `/api/notes/module/{moduleId}` | `ADMIN`, `ENSEIGNANT` | Liste des notes des étudiants d'un module |
| `GET` | `/api/notes/etudiant/{etudiantId}` | `ADMIN`, `ETUDIANT` *(soi-même)* | Liste des notes et moyennes d'un étudiant |
| `GET` | `/api/notes/releve/{etudiantId}/pdf` | `ADMIN`, `ETUDIANT` *(soi-même)* | Télécharge le relevé de notes PDF (`Content-Type: application/pdf`) |

* **Payload `POST /api/notes` :**
```json
{
  "etudiantId": 3,
  "moduleId": 1,
  "noteCC": 14.5,
  "noteExamen": 16.0
}
```
* **Réponse `201 Created` / `200 OK` :**
```json
{
  "id": 10,
  "etudiantId": 3,
  "etudiantNom": "Youssef El Amrani",
  "moduleId": 1,
  "moduleIntitule": "Architecture Microservices",
  "noteCC": 14.5,
  "noteExamen": 16.0,
  "moyenneModule": 15.4,
  "statutDeliberation": "ADMIS"
}
```

---

## 9. Tableaux de Bord Analytiques (`US-14`)

### `GET /api/dashboard/stats` *(Authentifié : adapté au rôle connecté)*
Retourne les KPIs simples calculés en SQL/JPA.
* **Exemple de réponse `200 OK` (profil `ADMIN`) :**
```json
{
  "totalEtudiants": 120,
  "totalEnseignants": 18,
  "totalFilieres": 4,
  "totalModules": 32,
  "tauxReussite": 84.5,
  "moyenneGenerale": 13.4,
  "etudiantsParFiliere": [
    { "filiere": "ILSI", "effectif": 45 },
    { "filiere": "GIIA", "effectif": 38 }
  ]
}
```