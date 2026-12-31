# Scénario de démonstration — SmartCampus

Démo de soutenance d'environ 10 à 12 minutes. Elle montre le parcours complet sur des données de démonstration : formations, emploi du temps, saisie des notes, délibération, relevé PDF et tableaux de bord.

## Avant la démo (5 minutes)

1. Repartir d'une base neuve. **Attention : cela efface la base locale.**
   ```bash
   docker compose down -v
   docker compose up --build -d
   docker compose ps          # mysql et backend « healthy »
   ```
2. Vérifier `http://localhost:8080/api/health` : `status` et `database` à `UP`.
3. Ouvrir http://localhost:3000 dans deux fenêtres : une normale pour l'Admin, une privée pour l'enseignant ou l'étudiant.
4. Garder sous la main les mots de passe de démonstration (`backend/src/main/java/com/smartcampus/config/DataSeeder.java`).

## Déroulé

| Temps | Profil | Action | Ce qu'on montre |
| :--- | :--- | :--- | :--- |
| 0:00 | — | Présenter l'architecture : React + MUI, API Spring Boot + JWT, MySQL, Docker Compose, CI GitHub Actions | Stack et pipeline |
| 1:00 | Admin | Se connecter, puis montrer le **tableau de bord** : 3 étudiants, 1 enseignant, taux de réussite et effectifs par filière | US-14, et le RBAC qui affiche les menus Admin |
| 2:00 | Admin | **Formations** : filière ILSI, semestres S7 et S8, modules avec coefficients et enseignant affecté | US-08 |
| 3:00 | Admin | **Emploi du temps**, S7 : « Générer automatiquement ». Puis tenter d'ajouter INF-402 le lundi 08:30 en A102 | US-09 : planification gloutonne et refus « Conflit d'enseignant » |
| 4:00 | Admin | Générer S8 | Les modules sans enseignant sont signalés sans bloquer la génération |
| 4:30 | Enseignant | Se connecter, puis **Mon emploi du temps** | US-10 : grille hebdomadaire |
| 5:00 | Enseignant | **Saisie des notes**, INF-401 : saisir Salma Amrani CC 12, enregistrer (statut « Incomplet »), puis examen 14 → 13,20 Admis. Montrer l'erreur sur `21` | US-11 : saisie en deux temps, bornes 0–20, restriction à ses modules |
| 6:30 | Enseignant | INF-402 : Salma Amrani 6 / 8 → 7,20 Ajourné. Revenir au **tableau de bord** : saisie à 100 % | US-14 côté enseignant |
| 7:30 | Admin | **Délibérations**, S7 : tuiles, barre des décisions, procès-verbal. Salma est en **Rattrapage** grâce à la compensation par les coefficients | US-12 : moyennes pondérées, statuts, rang |
| 9:00 | Étudiant | Se connecter en Youssef : tableau de bord (13,55, Admis, graphique avec le seuil 12), puis **Mon historique** | US-05 et US-14 côté étudiant |
| 10:00 | Étudiant | « Relevé de notes (PDF) » : ouvrir le fichier | US-13 : en-tête ENSAM, tableaux par semestre, décision |
| 10:45 | Étudiant | Tenter l'URL `/admin/formations` | Sécurité : redirection, et 403 côté API |
| 11:00 | — | Montrer la CI verte et le rapport JaCoCo (`backend/target/site/jacoco/index.html`) | US-15 : couverture ≥ 60 % |

## Plan B

- **Le build Docker est lent ou échoue :** lancer `docker compose up -d` sur des images déjà construites la veille.
- **Erreur 401 ou 403 inattendue après un redémarrage :** la session a expiré. Se reconnecter.
- **Données modifiées pendant une répétition :** `docker compose down -v`, puis `up -d`, pour retrouver l'état de départ.
