# ColisFlow — Agence de Livraison

Application complète de gestion d'agence de livraison (portail expéditeur, application terrain livreur, back-office administration/dispatch, suivi public des colis), conformément au *Cahier des charges – Agence de Livraison*.

| Couche | Technologie | Port |
| --- | --- | --- |
| Frontend web + mobile/PWA | Angular 21 (standalone, TypeScript strict, SCSS) | `http://localhost:4200` |
| API REST | Spring Boot 3.5 / Java 21 / JWT / Spring Security | `http://localhost:8080` |
| Base de données | PostgreSQL 18 + Flyway (`V1__init_schema.sql`, `V2__seed_data.sql`) | `localhost:5432` |

## Ouvrir le projet dans Visual Studio Code

1. Ouvrir le dossier `C:\Users\abcde\Documents\Default Project\agence-livraison` dans VS Code.
2. Ouvrir le workspace `.vscode\agence-livraison.code-workspace` (vue multi-dossiers racine / backend / frontend).
3. Utiliser les tâches (**Ctrl+Shift+P → Tasks: Run Task**) :
   - `DB : créer colisflow_db`
   - `Backend : démarrer Spring Boot` ou `F5 → ColisFlow Backend`
   - `Frontend : démarrer Angular (ng serve)`
   - `Tout démarrer (Backend + Frontend)`

## Prérequis

- Java 21 ( JDK installé et `JAVA_HOME` configuré ), Maven Wrapper inclus (`backend\mvnw.cmd`)
- Node.js ≥ 20.19 / 22 / 24 et npm (`frontend\node_modules` déjà installé)
- PostgreSQL 18 en cours d'exécution sur le port `5432`

## 1. Configuration PostgreSQL

Le service PostgreSQL 18 est installé mais le mot de passe du rôle `postgres` n'est pas la valeur par défaut `postgres`. Deux options :

**Option A — script assistant (recommandé)**

```powershell
cd "C:\Users\abcde\Documents\Default Project\agence-livraison"
.\setup-database.ps1
```

Le script demande le mot de passe `postgres`, crée la base `colisflow_db` si nécessaire et affiche la commande de lancement du backend avec la bonne variable d'environnement.

**Option B — manuel (pgAdmin ou psql)**

```sql
CREATE DATABASE colisflow_db;
```

Puis définir les variables d'environnement avant de lancer le backend :

```powershell
$env:DB_URL      = 'jdbc:postgresql://localhost:5432/colisflow_db'
$env:DB_USERNAME = 'postgres'
$env:DB_PASSWORD = '<votre-mot-de-passe>'
```

> Si le mot de passe `postgres` a été oublié : modifier `C:\Program Files\PostgreSQL\18\data\pg_hba.conf` (`scram-sha-256` → `trust` pour `127.0.0.1/32`), redémarrer `postgresql-x64-18`, exécuter `ALTER USER postgres PASSWORD 'postgres';`, puis remettre `scram-sha-256` et redémarrer le service.

Au premier démarrage, **Flyway** crée les 10 tables (`V1__init_schema.sql`) puis insère les données de démonstration (`V2__seed_data.sql` : zones tarifaires, livreurs, clients, colis dans tous les statuts, historique et journal d'audit). Aucune insertion manuelle n'est nécessaire.

## 2. Démarrer l'application

Terminal 1 — API :

```powershell
cd "C:\Users\abcde\Documents\Default Project\agence-livraison\backend"
$env:DB_PASSWORD = '<votre-mot-de-passe>'
.\mvnw.cmd spring-boot:run
```

Terminal 2 — Frontend :

```powershell
cd "C:\Users\abcde\Documents\Default Project\agence-livraison\frontend"
npm start
```

Ouvrir ensuite **http://localhost:4200**.
Documentation interactive de l'API (Swagger) : **http://localhost:8080/swagger-ui.html**.

## 3. Comptes de démonstration

Mot de passe commun : **`Demo1234!`** (boutons de remplissage rapide sur la page de connexion).

| E-mail | Rôle | Espace |
| --- | --- | --- |
| `admin@colisflow.tn` | `ADMIN` | Pilotage, utilisateurs, tarifs, rapprochement, audit |
| `agent@colisflow.tn` | `AGENT` | Réception dépôt, dispatch, import en masse, retours |
| `livreur@colisflow.tn` | `LIVREUR` | Tournée, scan caméra, statuts terrain, portefeuille COD |
| `client@colisflow.tn` | `CLIENT` | Colis, ramassages, finances, profil & RIB |
| `livreur2@colisflow.tn` | `LIVREUR` | Livreur zone Sfax |
| `prospect@colisflow.tn` | `CLIENT` (`PENDING`) | Compte en attente de validation par l'admin |

Le suivi public (**/track**) fonctionne sans authentification avec un code de suivi, par ex. `CF-2026-000101`.

## 4. Fonctionnalités par rôle

**Anonyme / Suivi public** : recherche par code de suivi, progression et historique horodaté, création de compte expéditeur (validation par l'agence), grille tarifaire publique.

**Client expéditeur** : tableau de bord temps réel, création de colis (unitaire ou import CSV/Excel avec modèle téléchargeable), impression de bordereaux CODE128 + QR (A4 / thermique), demandes de ramassage, suivi financier (COD, frais, factures PDF), gestion du profil, RIB et adresses de ramassage.

**Livreur (PWA mobile)** : feuille de route filtrable, scan caméra QR/CODE128 ou saisie manuelle, appel / SMS / WhatsApp en un clic, résultats terrain (`Livré`, `Reporté` + date, `Injoignable`, `Refusé` + motif obligatoire), confirmation des collectes, portefeuille de caisse COD.

**Agent / Administrateur** : réception au dépôt en scan rafale, affectation en lot à un livreur, gestion des retours et restitutions, validation des comptes expéditeurs, zones & tarifs VIP, rapprochements de caisse avec détection d'écart, génération et règlement des factures/bordereaux PDF, indicateurs de performance, journal d'audit complet.

**Cycle de vie des colis** : `EN_ATTENTE → RAMASSE → AU_DEPOT → EN_COURS_LIVRAISON → LIVRE | REPORTE | INJOIGNABLE | RETOUR_EN_COURS → RETOURNE_EXPEDITEUR | PAYE`. Chaque transition est validée côté serveur et tracée dans `parcel_status_history` et `audit_logs`.

## 5. Structure du projet

```text
agence-livraison/
├── .vscode/                     # Workspace, tâches et configurations de lancement VS Code
├── backend/                     # Spring Boot 3.5 (Java 21)
│   ├── mvnw.cmd
│   └── src/main/
│       ├── java/com/colisflow/  # controller, service, repository, entity, dto, security, config
│       └── resources/
│           ├── application.yml
│           └── db/migration/    # V1__init_schema.sql, V2__seed_data.sql
├── database/create_database.sql # Script autonome de création de la base
├── frontend/                    # Angular 21
│   └── src/app/
│       ├── core/                # models, api, auth, guards, interceptor, toasts, utilitaires
│       ├── shared/              # UI, bordereaux CODE128/QR, scan caméra, modales colis
│       └── pages/               # login, register, public-tracking, client/, courier/, admin/
├── setup-database.ps1           # Assistant de création de colisflow_db
└── README.md
```

## 6. Vérification des builds

```powershell
cd frontend; npm.cmd run build
cd ..\backend; .\mvnw.cmd -DskipTests compile
```

## 7. Dépannage

- **`password authentication failed for user "postgres"`** : renseigner le vrai mot de passe via `$env:DB_PASSWORD` ou `setup-database.ps1`.
- **CORS / 401 sur l'API** : vérifier que le backend tourne sur `8080` et le frontend sur `4200` (`app.cors.allowed-origins` dans `application.yml`).
- **Caméra non disponible** : le dialogue de scan propose toujours une saisie manuelle du code de suivi (HTTPS ou `localhost` requis pour `getUserMedia`).
- **Réinitialiser la démo** : `DROP SCHEMA public CASCADE; CREATE SCHEMA public;` puis redémarrer le backend (Flyway rejoue V1 et V2).
