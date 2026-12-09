# Cahier de recette — Sprint 1 (SMAR-10 à SMAR-13)

Ce document liste les scénarios qui valident les US du Sprint 1 avant de les passer en « Terminé » dans Jira. Chaque scénario donne les étapes et le résultat attendu. Coche la case **OK / KO** pendant la recette et note l'écart en cas de KO.

## 0. Préparation

1. Se placer sur la branche à recetter (après fusion : `develop`).
2. Repartir d'une base vide : le schéma a changé (tables `notes` et `enseignants`) et les données de démonstration ne sont insérées que dans une base neuve.
   ```bash
   docker compose down -v
   docker compose up --build -d
   docker compose ps        # attendre que mysql et backend soient "healthy"
   ```
3. Ouvrir http://localhost:3000.

### Comptes de démonstration (créés par `DataSeeder`)

| Rôle | Email | Profil |
| :--- | :--- | :--- |
| Admin | `admin@smartcampus.ma` | — |
| Enseignant | `enseignant@smartcampus.ma` | ENS-DEMO-001, affecté à INF-401 et INF-402 |
| Étudiant | `etudiant@smartcampus.ma` | Youssef El Idrissi, ILSI, CNE DEMO-ETU-001, 3 notes |
| Étudiant | `etudiant2@smartcampus.ma` | Salma Amrani, ILSI, sans note |
| Étudiant | `etudiant3@smartcampus.ma` | Omar Tazi, GIND, sans note |

Les mots de passe de démonstration sont définis dans `backend/src/main/java/com/smartcampus/config/DataSeeder.java`. Ils ne doivent servir qu'en local.

### Données de formation initiales

- **ILSI** : S7 (INF-401, INF-402, coefficient 2) et S8 (INF-403, INF-404, coefficient 1,5), année 2026-2027.
- **GIND** : aucun semestre.

---

## SMAR-10 — Historique académique (US-05)

| # | Scénario | Résultat attendu | OK / KO |
| :--- | :--- | :--- | :--- |
| 10.1 | En **Admin**, menu « Historique académique », rechercher « Youssef » | La recherche propose Youssef El Idrissi. Son historique s'affiche. | |
| 10.2 | Lire le semestre **S7** | INF-401 : CC 14, Examen 15,5, moyenne **14,9**, Admis. INF-402 : 11 / 13, moyenne **12,2**, Admis. Moyenne du semestre **13,55**, statut **Admis**. | |
| 10.3 | Lire le semestre **S8** | INF-403 : 9,5 / 10, moyenne **9,8**, Rattrapage. INF-404 sans note. Le semestre est marqué **« Semestre incomplet »**, sans moyenne ni statut. | |
| 10.4 | Ordre des semestres | S7 apparaît avant S8. | |
| 10.5 | Écran Étudiants, icône « Historique » sur la ligne de Salma Amrani | Les semestres S7 et S8 s'affichent. Tous les modules sont « En attente » et les deux semestres sont incomplets. | |
| 10.6 | Historique d'Omar Tazi (GIND) | Message « Aucun semestre ni aucune note ne sont encore enregistrés pour cet étudiant. » Aucune erreur. | |
| 10.7 | Désactiver Salma (écran Étudiants), puis la rechercher dans l'historique | Elle est toujours trouvée, avec un chip « Compte désactivé ». | |
| 10.8 | Se connecter avec `etudiant@smartcampus.ma`, menu « Mon historique » | Le même historique qu'au scénario 10.2 s'affiche, sans champ de recherche. | |
| 10.9 | En étudiant, ouvrir directement `/etudiants/<id d'un autre étudiant>/historique` | Accès refusé (redirection vers la page « non autorisé »). L'API répond 403. | |
| 10.10 | En **enseignant**, essayer d'ouvrir l'historique | Le menu n'apparaît pas. L'API répond 403. | |
| 10.11 | En Admin, écran Formations, supprimer le module INF-401 | Refus 409 : « Impossible de supprimer le module : des notes y sont enregistrees ». | |

## SMAR-11 — Recherche et filtrage des étudiants (US-06)

| # | Scénario | Résultat attendu | OK / KO |
| :--- | :--- | :--- | :--- |
| 11.1 | En Admin, écran Étudiants, taper « AMR » | Après environ 0,4 s, sans cliquer, Salma Amrani apparaît : la recherche est partielle et ignore la casse. | |
| 11.2 | Rechercher par CNE `DEMO-ETU-003`, puis par email `etudiant2@` | Seul Omar, puis seule Salma s'affichent. | |
| 11.3 | Filtre « Filière » = GIND | Seul Omar Tazi s'affiche. Le compteur de résultats vaut 1. | |
| 11.4 | Combiner la recherche « a » et la filière ILSI | Seuls les étudiants ILSI qui correspondent à la recherche s'affichent. | |
| 11.5 | Recherche sans résultat (« zzz ») | Message « Aucun étudiant trouvé. » | |
| 11.6 | Bouton « Réinitialiser » | La recherche et le filtre sont vidés et la liste complète revient. | |
| 11.7 | Désactiver un étudiant | Il disparaît de la liste. Il réapparaît avec un chip « Désactivé » si on coche « Inclure les comptes désactivés ». | |
| 11.8 | Formulaire « Ajouter un étudiant » | La filière se choisit dans une liste déroulante, avec l'option « Non affecté ». Aucun identifiant n'est à saisir. | |
| 11.9 | En **enseignant**, écran Étudiants | La recherche et le filtre fonctionnent. La case « Inclure les comptes désactivés » n'apparaît pas. | |
| 11.10 | Pagination : créer plus de 10 étudiants, ou passer à 5 lignes par page | La navigation entre les pages conserve la recherche et le filtre. | |

## SMAR-12 — Enseignants et affectations (US-07)

| # | Scénario | Résultat attendu | OK / KO |
| :--- | :--- | :--- | :--- |
| 12.1 | En Admin, menu « Enseignants » | Le tableau affiche matricule, nom et email, spécialité, grade, modules (INF-401 et INF-402 pour ENS-DEMO-001) et statut. | |
| 12.2 | « Créer un enseignant » : remplir tous les champs et choisir **INF-404** | Création confirmée. La ligne montre le module INF-404. | |
| 12.3 | La liste des modules du formulaire | Les modules sont groupés par « FILIÈRE · SEMESTRE ». INF-401 et INF-402 sont grisés et indiquent leur enseignant actuel. | |
| 12.4 | Créer un enseignant avec un **matricule** ou un **email** déjà utilisé | Erreur 409 affichée dans la fenêtre. Rien n'est créé. | |
| 12.5 | Modifier le nouvel enseignant : retirer INF-404, ajouter INF-403 | Les affectations sont mises à jour. INF-404 redevient libre. | |
| 12.6 | Se connecter avec le compte du nouvel enseignant, menu « Mes modules » | Seuls ses modules (INF-403) s'affichent. | |
| 12.7 | En Admin, désactiver ce nouvel enseignant (avec confirmation) | Statut « Désactivé ». Ses modules sont libérés. Il ne peut plus se connecter. | |
| 12.8 | « Gestion des comptes » : créer un compte | Seul le rôle **Administrateur** est proposé. Les enseignants et les étudiants se créent depuis leurs écrans dédiés. | |
| 12.9 | « Gestion des comptes » : modifier le rôle du compte enseignant de démonstration | Impossible : le rôle n'est pas modifiable, car le compte a un profil enseignant. | |
| 12.10 | En **enseignant**, ouvrir `/admin/enseignants` | Accès refusé. | |

## SMAR-13 — Filières, semestres et modules (US-08)

| # | Scénario | Résultat attendu | OK / KO |
| :--- | :--- | :--- | :--- |
| 13.1 | En Admin, écran Formations : créer une filière « TEST », puis modifier son intitulé | Les deux opérations réussissent, avec un message de confirmation à chaque fois. | |
| 13.2 | Créer une filière avec le code `ilsi` | Refus 409 : le code existe déjà. | |
| 13.3 | Créer un semestre « Semestre 1 », ou avec l'année « 2026-2028 » | Refus 400 avec un message clair. Les champs indiquent le format attendu : S1 à S10, AAAA-AAAA avec deux années consécutives. | |
| 13.4 | Créer le semestre « s1 », 2026-2027, dans la filière TEST | Création OK. Le code est enregistré en majuscules (S1). | |
| 13.5 | Créer un module dans ce semestre et choisir l'enseignant de démonstration | La colonne « Enseignant » affiche son nom. Le module apparaît dans « Mes modules » de cet enseignant. | |
| 13.6 | Modifier le module et choisir « Aucun enseignant » | La colonne affiche « Non affecté ». | |
| 13.7 | La liste des enseignants du formulaire module | Seuls les enseignants **actifs** sont proposés. | |
| 13.8 | Supprimer le semestre ou la filière alors qu'ils contiennent encore des éléments | Refus 409 : le semestre a des modules, la filière a des semestres. | |
| 13.9 | Supprimer la filière **GIND**, où Omar est inscrit | Refus 409 : « des étudiants y sont inscrits ». | |
| 13.10 | Filtres de l'onglet Modules : filière ILSI, puis semestre S8 | Seuls INF-403 et INF-404 restent. | |
| 13.11 | Formulaire module avec un coefficient négatif | Refus 400, avec le détail par champ dans le message. | |
| 13.12 | En enseignant ou en étudiant, ouvrir `/admin/formations` | Accès refusé. | |
| 13.13 | Nettoyage : supprimer le module, puis le semestre S1, puis la filière TEST | Les trois suppressions réussissent dans cet ordre. | |

---

## Vérifications automatiques (à joindre à la revue de sprint)

- Backend : `mvn clean verify` dans `backend/`, avec un **JDK 17**. 118 tests, couverture JaCoCo ≥ 60 %.
- Frontend : `npm run lint` et `npm run build` dans `frontend/`.
