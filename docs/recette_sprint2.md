# Cahier de recette — Sprint 2 (SMAR-14 à SMAR-20)

Ce document liste les scénarios qui valident les US du Sprint 2 avant de les passer en « Terminé » dans Jira. Coche la case **OK / KO** pendant la recette et note l'écart en cas de KO.

Les scénarios **s'enchaînent** : les valeurs attendues de SMAR-17 et SMAR-19 tiennent compte des notes saisies en SMAR-16. Suis-les dans l'ordre 14 → 15 → 16 → 17 → 18 → 19 → 20.

## 0. Préparation

1. Se placer sur la dernière branche de la chaîne (`feature/SMAR-20-qualite-demo`), puis sur `develop` après les fusions.
2. Démarrer la stack :
   - **Valeurs exactes de ce cahier** : partir d'une base neuve. **Attention : cela efface la base locale.**
     ```bash
     docker compose down -v
     docker compose up --build -d
     ```
   - **Sans effacer ta base** : `docker compose up --build -d` suffit (la table `seances` est créée automatiquement). Les chiffres des tableaux de bord et des délibérations différeront alors de ceux indiqués ici.
3. Attendre que `docker compose ps` affiche `mysql` et `backend` en `healthy`, puis ouvrir http://localhost:3000.

### Comptes et identifiants (base neuve)

| Rôle | Email | Id | Profil |
| :--- | :--- | :--- | :--- |
| Admin | `admin@smartcampus.ma` | 1 | — |
| Enseignant | `enseignant@smartcampus.ma` | 2 | Salma Bennani, affectée à INF-401 et INF-402 |
| Étudiant | `etudiant@smartcampus.ma` | 3 | Youssef El Idrissi, ILSI, DEMO-ETU-001 |
| Étudiant | `etudiant2@smartcampus.ma` | 4 | Salma Amrani, ILSI, DEMO-ETU-002 |
| Étudiant | `etudiant3@smartcampus.ma` | 5 | Omar Tazi, GIND, DEMO-ETU-003 |

Les mots de passe sont dans `backend/src/main/java/com/smartcampus/config/DataSeeder.java`.

**Formations :** ILSI S7 (id 1 : INF-401 id 1 et INF-402 id 2, coefficient 2) et S8 (id 2 : INF-403 id 3 et INF-404 id 4, coefficient 1,5), année 2026-2027. INF-403 et INF-404 n'ont pas d'enseignant.
**Notes de départ (Youssef) :** INF-401 14 / 15,5 → 14,90 ; INF-402 11 / 13 → 12,20 ; INF-403 9,5 / 10 → 9,80.

**Appels API :** avec Postman ou curl, en ajoutant `Authorization: Bearer <jeton>`. Le jeton est dans la réponse de `POST /api/auth/login`.

---

## SMAR-14 — Génération de l'emploi du temps sans conflit (US-09)

Écran **Emploi du temps** (Admin).

| # | Scénario | Résultat attendu | OK / KO |
| :--- | :--- | :--- | :--- |
| 14.1 | Choisir **S7 · 2026-2027 · ILSI**, cliquer « Générer automatiquement » | Bilan : 2 séances créées. **INF-401 le lundi 08:30–10:30** et **INF-402 le mardi 08:30–10:30**, salle A101, enseignante Salma Bennani. Les modules sont répartis sur des jours différents. | |
| 14.2 | Cliquer à nouveau « Générer automatiquement » | 0 séance créée : les modules déjà planifiés ne sont pas dupliqués. | |
| 14.3 | Choisir **S8**, cliquer « Générer automatiquement » | 0 séance créée. INF-403 et INF-404 sont listés comme non planifiés : « Aucun enseignant actif n'est affecté à ce module ». Un message signale les modules sans enseignant. | |
| 14.4 | Revenir sur S7, « Ajouter une séance » : INF-402, lundi, 08:30–10:30, salle **A101** | Refus **409** : « Conflit de salle : A101 est déjà occupée le LUNDI 08:30–10:30 (INF-401) ». | |
| 14.5 | Même séance dans la salle **A102** | Refus **409** : « Conflit d'enseignant : Salma Bennani a déjà cours le LUNDI 08:30–10:30 (INF-401) ». | |
| 14.6 | Ajouter INF-402, **TD**, jeudi, 10:45–12:45, salle B201 | Séance créée et affichée le jeudi. | |
| 14.7 | Modifier cette séance : vendredi au lieu de jeudi | La séance passe au vendredi. | |
| 14.8 | Ajouter une séance avec des horaires personnalisés : début 12:00, fin 10:00 | Refus **400** : « L'heure de début doit précéder l'heure de fin ». | |
| 14.9 | Supprimer la séance de TD du vendredi et confirmer | Une confirmation est demandée, puis la séance disparaît. Il reste 2 séances en S7. | |
| 14.10 | « Tout replanifier » et confirmer | Bilan : 2 séances supprimées, 2 créées, aux mêmes créneaux qu'en 14.1. | |
| 14.11 | **Formations** : créer le module TST-701 (S7, coefficient 1, 2 crédits, enseignante Salma Bennani). Revenir sur S7 et « Générer automatiquement » | 1 séance créée pour TST-701, le **mercredi** 08:30–10:30 : c'est le jour le moins chargé. | |
| 14.12 | **Formations** : supprimer TST-701 | Refus **409** : « il est planifie dans l'emploi du temps (supprimez d'abord ses seances) ». | |
| 14.13 | Supprimer la séance de TST-701 dans l'emploi du temps, puis le module dans Formations | Les deux suppressions réussissent. Il reste INF-401 et INF-402 en S7. | |
| 14.14 | En enseignant : ouvrir l'URL `/admin/emploi-du-temps`. Par API : `POST /api/emplois-du-temps/generer/1` | Redirection : la page n'est pas accessible. L'API renvoie **403**. | |

> Le conflit de semestre (deux modules du même semestre au même moment, avec deux enseignants et deux salles différents) et l'indépendance des périodes (S7 et S8 ne se gênent pas) sont couverts par les tests automatiques (`PlanificationServiceTest`).

---

## SMAR-15 — Consultation de l'emploi du temps (US-10)

| # | Scénario | Résultat attendu | OK / KO |
| :--- | :--- | :--- | :--- |
| 15.1 | En **enseignant**, menu « Mon emploi du temps » | Le choix affiche « Tous mes semestres ». La grille du lundi au vendredi montre INF-401 le lundi 08:30–10:30 et INF-402 le mardi 08:30–10:30. Chaque séance indique son semestre (S7). | |
| 15.2 | En **Youssef** (`etudiant@`), menu « Mon emploi du temps » | Le semestre affiché par défaut est **S7 · 2026-2027 · ILSI**. On voit les mêmes 2 séances, avec le nom de l'enseignante. | |
| 15.3 | En **Omar** (`etudiant3@`, GIND) | « Aucune séance planifiée ». | |
| 15.4 | En Youssef, par API : `GET /api/emplois-du-temps/etudiant/4` (Salma Amrani) | **403**. Son propre emploi du temps (`/etudiant/3`) renvoie 200. | |
| 15.5 | En enseignant, par API : `GET /api/emplois-du-temps/enseignant/1` | **403**. Le sien (`/enseignant/2`) renvoie 200. | |
| 15.6 | En Admin : `GET /api/emplois-du-temps/enseignant/2`, puis `/etudiant/99999` | 200, puis **404**. Le menu « Mon emploi du temps » n'apparaît pas pour l'Admin. | |

---

## SMAR-16 — Saisie des notes (US-11)

| # | Scénario | Résultat attendu | OK / KO |
| :--- | :--- | :--- | :--- |
| 16.1 | En **enseignant**, menu « Saisie des notes » | La liste des modules ne contient que **INF-401** et **INF-402**, chacun avec « (1/2) ». | |
| 16.2 | Choisir INF-401 | Notes complètes : 1 / 2 étudiants inscrits. Deux lignes : Salma Amrani (« Non saisi ») et Youssef El Idrissi (14, 15,5, moyenne **14,90**, Admis). Omar (GIND) n'apparaît pas. | |
| 16.3 | Pour Salma Amrani, saisir seulement **CC = 12** et enregistrer | « Enregistrer (1) » est actif, puis le message « 1 modification(s) enregistrée(s) » s'affiche. Statut : **Incomplet**, sans moyenne. La colonne « Dernière saisie » affiche la date et « Salma Bennani ». | |
| 16.4 | Compléter **Examen = 14** et enregistrer | Moyenne **13,20**, Admis. Notes complètes : 2 / 2. | |
| 16.5 | Taper `21` dans un champ, puis `12,345` | Erreurs « Entre 0 et 20 », puis « Nombre, 2 décimales max. ». Le bouton Enregistrer est désactivé et la liste des modules est verrouillée. « Annuler les modifications » rétablit les valeurs. | |
| 16.6 | Menu « Mes modules » → « Saisir les notes » sur INF-402 | La feuille d'INF-402 s'ouvre directement. | |
| 16.7 | INF-402 : Salma Amrani, CC `6`, examen `8,0` (avec une virgule), enregistrer | Moyenne **7,20**, **Ajourné**. | |
| 16.8 | Par API, en enseignant : `GET /api/notes/module/3` (INF-403, qui n'est pas son module) | **403**. | |
| 16.9 | Par API, en enseignant : `POST /api/notes` avec `{"etudiantId":4,"moduleId":1,"noteCC":21,"noteExamen":10}`, puis avec les deux notes à `null` | **400**, avec `validationErrors.noteCC`, puis `validationErrors.auMoinsUneNote`. | |
| 16.10 | Par API, en enseignant : `POST /api/notes` avec `{"etudiantId":5,"moduleId":1,"noteCC":12,"noteExamen":12}` | **400** : « Omar Tazi n'est pas inscrit dans la filière ILSI du module INF-401 ». | |
| 16.11 | En **Admin**, « Saisie des notes » | Les 4 modules sont proposés. Sur INF-403, la ligne de Youssef affiche 9,5, 10, moyenne **9,80** et Rattrapage. | |
| 16.12 | INF-403 : Salma Amrani 10 / 10, enregistrer. Puis vider les deux champs et enregistrer | 10,00 Rattrapage, puis la note est effacée et la ligne revient à « Non saisi ». | |
| 16.13 | En étudiant : ouvrir l'URL `/notes`. Par API : `POST /api/notes` | Redirection. L'API renvoie **403**. | |

**État après SMAR-16 :** Salma Amrani a INF-401 = 13,20 (Admis) et INF-402 = 7,20 (Ajourné).

---

## SMAR-17 — Moyennes et délibération (US-12)

En **Admin**, menu « Délibérations ».

| # | Scénario | Résultat attendu | OK / KO |
| :--- | :--- | :--- | :--- |
| 17.1 | Ouvrir l'écran | Le semestre le plus récent est proposé par défaut : **S8**. Choisir **S7 · 2026-2027 · ILSI**. | |
| 17.2 | Lire les 4 tuiles | Étudiants délibérés **2** (2 complets, 0 incomplet). Taux de réussite **50 %**. Moyenne générale **11,88**. Écart des moyennes **10,20 – 13,55**. | |
| 17.3 | Lire la barre « Répartition des décisions », puis la survoler ou la parcourir au clavier | Deux blocs de 50 % : Admis (vert) et Rattrapage (orange). La légende indique Admis 1, Rattrapage 1, Ajournés 0, Incomplets 0. L'infobulle donne le nom, l'effectif et la part. | |
| 17.4 | Lire le procès-verbal | Youssef : rang 1, INF-401 14,90 Admis, INF-402 12,20 Admis, moyenne **13,55**, Admis. Salma Amrani : rang 2, INF-401 13,20 Admis, INF-402 7,20 Ajourné, moyenne **10,20**, **Rattrapage**. Cette décision vient de la compensation par les coefficients : (13,20 × 2 + 7,20 × 2) / 4. | |
| 17.5 | Lire le pied du tableau | INF-401 : 14,05, 2/2 admis. INF-402 : 9,70, 1/2 admis. Moyenne générale : 11,88. | |
| 17.6 | Filtre « Rattrapage », puis « Incomplets », puis « Tous » ; tri « par rang » | Seule Salma s'affiche, puis « Aucun étudiant ne correspond à ce filtre. », puis la liste complète. Le tri par rang place Youssef en premier. | |
| 17.7 | Choisir **S8** | 2 étudiants, 0 complet, 2 incomplets, taux de réussite « — ». Youssef : « Incomplet (1/2) », INF-403 9,80 Rattrapage, INF-404 Non noté. Salma : « Incomplet (0/2) ». | |
| 17.8 | Cohérence : **Historique académique** de Salma Amrani | S7 : moyenne 10,20, Rattrapage, comme dans la délibération. | |
| 17.9 | En enseignant : `GET /api/deliberations/semestre/1` | **403**. Le menu « Délibérations » est absent. | |

---

## SMAR-18 — Relevé de notes PDF (US-13)

| # | Scénario | Résultat attendu | OK / KO |
| :--- | :--- | :--- | :--- |
| 18.1 | En **Youssef**, menu « Mon historique », cliquer « Relevé de notes (PDF) » | Le fichier `releve-notes-DEMO-ETU-001.pdf` est téléchargé. | |
| 18.2 | Ouvrir le PDF : en-tête et identité | « Royaume du Maroc — Université Moulay Ismaïl », « École Nationale Supérieure d'Arts et Métiers — Meknès », « RELEVÉ DE NOTES ». Identité : Youssef El Idrissi, DEMO-ETU-001, né le 14/05/2003, filière ILSI. | |
| 18.3 | Tableau S7 | INF-401 : coefficient 2,0, 4 crédits, 14,00, 15,50, **14,90**, Admis. INF-402 : 12,20, Admis. Sous le tableau : « Moyenne du semestre : 13,55 / 20 », « Décision du jury : Admis ». | |
| 18.4 | Tableau S8 | INF-403 : 9,80, Rattrapage. INF-404 : « — », En attente. « Semestre incomplet : la moyenne et la décision seront établies quand tous les modules seront notés. » | |
| 18.5 | Bas du document | Rappel de la règle de calcul. Pied de page : « SmartCampus — Relevé de notes de Youssef El Idrissi — édité le … — page 1 ». | |
| 18.6 | En **Salma Amrani**, télécharger son relevé | S7 : moyenne 10,20, Rattrapage (INF-402 Ajourné). Pas de S8, car elle n'y a aucune note. | |
| 18.7 | En **Admin** : Historique académique → Omar Tazi → « Relevé de notes (PDF) » | Le PDF contient la filière GIND et « Aucune note n'est encore enregistrée pour cet étudiant. ». | |
| 18.8 | Par API, en Youssef : `GET /api/notes/releve/4/pdf`. En enseignant : `/releve/3/pdf`. En Admin : `/releve/99999/pdf` | **403**, **403**, puis **404**. | |

---

## SMAR-19 — Tableau de bord analytique (US-14)

Page d'accueil de chaque profil, avec 4 tuiles et 1 graphique. Chaque graphique a une vue tableau (icône en haut à droite) et une infobulle au survol et au focus clavier (Tab).

| # | Scénario | Résultat attendu | OK / KO |
| :--- | :--- | :--- | :--- |
| 19.1 | **Admin** : lire les tuiles | Étudiants actifs **3** (2 filière(s) · 4 module(s)). Enseignants actifs **1**. Taux de réussite **60 %** (3 notes de module sur 5 à 12 ou plus). Moyenne générale **11,46 / 20** (sur 5 notes). | |
| 19.2 | **Admin** : graphique « Étudiants actifs par filière » | Barres ILSI **2**, puis GIND **1**, du plus grand au plus petit. La vue tableau donne les mêmes chiffres. La ligne « État du système » affiche API et MySQL à UP. | |
| 19.3 | **Enseignant** : tuiles et graphique | Mes modules **2**. Étudiants concernés **2**. Saisie des notes **100 %** (4 / 4). Moyenne de mes modules **11,88 / 20**. Les jauges INF-401 et INF-402 sont à 2 / 2. Le bouton « Saisir les notes » ouvre la saisie. | |
| 19.4 | **Youssef** | Moyenne du dernier semestre **13,55 / 20**, « S7 2026-2027 » avec Admis. Modules validés **2 / 3**. Modules en attente **1**. Séances par semaine **2**. Graphique : INF-401 14,90, INF-402 12,20 et INF-403 9,80, avec un trait « Admis (12) » ; seule la barre d'INF-403 s'arrête avant le trait. | |
| 19.5 | **Salma Amrani** | **10,20 / 20**, S7, Rattrapage. Modules validés **1 / 2**. En attente **2**. Séances **2**. | |
| 19.6 | **Omar** | « — » et « Aucun semestre complet pour l'instant ». 0 / 0 module validé. 0 séance. Message « Aucune moyenne de module n'est encore calculée. ». | |
| 19.7 | Par API, sans jeton : `GET /api/dashboard/stats` | **401**. Avec un jeton, le champ `profil` vaut `ADMIN`, `ENSEIGNANT` ou `ETUDIANT`. | |

---

## SMAR-20 — Tests, README et démo (US-15)

| # | Scénario | Résultat attendu | OK / KO |
| :--- | :--- | :--- | :--- |
| 20.1 | `cd backend && mvn -B clean verify` (JDK 17) | BUILD SUCCESS. Tous les tests passent, et la règle JaCoCo (couverture ≥ 60 %) est respectée. Le rapport est dans `backend/target/site/jacoco/index.html`. | |
| 20.2 | `cd frontend && npm ci && npm run lint && npm run build` | Aucune erreur de lint, build réussi. | |
| 20.3 | Machine propre : `docker compose down -v` puis `docker compose up --build -d` | Les 3 services démarrent, `mysql` et `backend` sont `healthy`, et les comptes de démonstration fonctionnent. | |
| 20.4 | Dérouler `docs/demo.md` | Le scénario de démo se déroule sans erreur en 10 à 12 minutes environ. | |
| 20.5 | CI GitHub sur chaque PR | Les jobs backend, frontend et docker sont verts. | |
