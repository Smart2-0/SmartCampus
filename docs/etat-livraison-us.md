# État de livraison et limites connues

## Stories : périmètre exact

| Story | État du code de cette branche |
|---|---|
| US-09 — génération et gestion des séances sans conflit | **Non implémentée ici.** Aucun endpoint POST de génération ou de création de séance n'est exposé. Les vues existantes lisent des séances déjà présentes en base. |
| SMAR-10 / US-10 — consultation | Consultation hebdomadaire par rôle, sous réserve de séances enregistrées. Elle ne signifie pas que la génération US-09 est livrée. |
| US-11/12 — notes et délibérations | Saisie et calcul des notes présents. Le barème CC 40 % / examen 60 % a été confirmé par le PO dans la conversation de projet; les seuils 12/8 ont également été confirmés. |
| US-13 — relevé PDF | **En cours par le binôme**, selon le dernier état communiqué; hors de cette livraison. Mettre à jour ce statut après intégration de sa PR. |
| US-14 — tableau de bord | Endpoint authentifié et indicateurs distincts Admin/Enseignant/Étudiant, avec graphiques et actualisation côté client. |
| US-15 — qualité et préparation démo | CI élargie aux PR, seuil JaCoCo global et seuils par classe ciblés, healthchecks Compose et script smoke test. La validation sur machine propre et la répétition de la démo restent à faire par l'équipe. |

## Limites fonctionnelles identifiées

### Affectation Enseignant ↔ Module

La relation explicite prévue par US-07 n'est pas modélisée à ce stade. Les modules visibles par un enseignant pour l'emploi du temps et la saisie des notes sont déduits de ses séances enregistrées. Un enseignant sans séance ne voit donc pas de module et ne peut pas saisir de note pour celui-ci; supprimer sa dernière séance peut également lui retirer cet accès. C'est une dette technique, pas une affectation métier complète. **Action avant soutenance :** matérialiser l'affectation Enseignant ↔ Module et remplacer les contrôles basés sur les séances.

### Génération d'emploi du temps

La branche de consultation ne crée pas de séances. Il faut charger des séances de démonstration depuis une source persistante avant de présenter les vues. Le scénario de soutenance doit annoncer séparément la génération US-09 comme non livrée tant que son endpoint d'algorithme glouton et ses vérifications de conflits n'ont pas été intégrés.

### Tests et couverture

Ne pas annoncer un nombre de tests sans préciser leur pertinence et le commit mesuré. Les rapports JaCoCo présents dans backend/target sont des artefacts locaux et ne sont pas une preuve pour le code modifié tant que mvnw clean verify n'a pas été relancé sur cette branche. Le rapport est généré en CI comme artefact téléchargeable. Les règles de calcul, bornes et seuils doivent rester couvertes par des tests de service; la couverture ciblée existante d'EmploiDuTempsService était sous 75 %, donc aucun seuil de 75 % n'y est imposé avant d'avoir enrichi sa suite de tests.

### Bundle frontend

Le dernier build rapporté signalait un bundle principal d'environ 651,96 kB, au-dessus du seuil d'avertissement Vite de 500 kB. L'application fonctionne; le découpage par import dynamique / chunks est une optimisation identifiée pour après la soutenance.

## Barème configurable

Le PO a confirmé le ratio CC 40 % / examen 60 %. Les valeurs restent ajustables sans recompilation via les variables GRADE_CC_WEIGHT et GRADE_EXAM_WEIGHT (par défaut 0.40 et 0.60); leur somme doit rester égale à 1. Les seuils de délibération sont 12 pour l'admission et 8 pour le rattrapage.

## Contrôle avant démo

1. docker compose down -v (supprime la base locale de démonstration), puis docker compose up --build -d.
2. docker compose ps : attendre les statuts healthy.
3. sh scripts/smoke-test.sh (nécessite curl; URLs réglables par BACKEND_URL et FRONTEND_URL).
4. Relancer backend/mvnw clean verify depuis backend/, puis npm ci, npm run lint et npm run build depuis frontend/.
5. Répéter le parcours de démonstration avec des données non sensibles; le script smoke confirme seulement l'API et la page frontend, pas les parcours métier.
