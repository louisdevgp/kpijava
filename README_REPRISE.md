# Reprise Projet KPI (Back + Front)

Date de reprise: 2026-03-08

## Objectif
- Se limiter aux données TPE: statut, batterie, géoloc, geofence.
- Supprimer GoInsight et utiliser le SDK PAX: `TerminalApi` + `TerminalGeoFenceWhiteListApi`.
- Stocker un **record courant** et des **snapshots** (bucket 30 min).
- Calculer/afficher la disponibilité côté front selon 3 critères: **TPE allumé**, **geofence**, **batterie**.

## Backend (kpijava)

### Ce qui a été fait
- Ingestion PAX via `TerminalIngestionService`.
- Geofence = présence dans whitelist (API `TerminalGeoFenceWhiteListApi`).
- Snapshots 30 min et record courant.
- Suppression/clean des parties GoInsight.
- API d’ingestion: `POST /api/ingest/terminal` (option `serialNo`).
- Scheduler activable via `terminal.ingestion.*`.
- Modèle KPI simplifié: uniquement `tpe_on`, `geofence`, `battery`.

### Fichiers clés
- `src/main/java/com/example/paxapi/terminal/TerminalIngestionService.java`
- `src/main/java/com/example/paxapi/web/TerminalIngestionController.java`
- `src/main/java/com/example/paxapi/scheduler/TerminalScheduler.java`
- `src/main/resources/application.yml`
- `src/main/resources/db/migration/V3__reshape_greenpay_tables.sql`
- `src/main/resources/db/migration/V4__update_greenpay_views.sql`

### Endpoints utiles
- Santé: `GET /health`
- Ingestion globale: `POST /api/ingest/terminal`
- Ingestion single: `POST /api/ingest/terminal?serialNo=TEST8000999`
- Disponibilité: `GET /api/availability/daily` + `GET /api/availability/weekly`

## Frontend (kpiFrontGoinsight)

### Ce qui a été fait
- Pages **Policies** et **Daily** nettoyées pour n’afficher que TPE/geofence/batterie.
- Raison d’indisponibilité réduite: `STATUS_INACTIVE`, `GEOFENCE_OUT`, `BATTERY_LOW`, `NO_DATA`.
- Ajout du composant manquant: `src/components/form/input/Checkbox.tsx`.

### Config API
Par défaut `src/lib/api.js` pointe sur `https://kpiapijs.onrender.com`.  
Pour local: créer `kpiFrontGoinsight/.env.local`:
```
VITE_API_BASE=http://localhost:8080
```

## Base de données

### Nouvelles tables minimales
- `users`
- `terminals`
- `goinsight_greenpay_record`
- `goinsight_greenpay_snapshot`
- `kpi_policy`
- `kpi_policy_week_lock`
- `tpe_daily_kpi`
- `tpe_weekly_kpi`
- Vues: `vw_tpe_daily_kpi`, `vw_tpe_weekly_kpi`, `vw_greenpay_latest`, `vw_greenpay_timeline`

### Dump historique
- Ancien dump: `devgp_paxws (2).sql` (contient aussi kpi2_*, merchants, etc.)

## Démarrage rapide

### Prérequis
- Java 17
- Maven 3.9+
- MySQL local (db `devgp_paxws`)

### Back
```
$env:SPRING_PROFILES_ACTIVE="dev"
$env:DB_URL="jdbc:mysql://localhost:3306/devgp_paxws?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true"
$env:DB_USER="root"
$env:DB_PASSWORD="root"
$env:PAX_BASE_URL="https://api.whatspos.com/p-market-api"
$env:PAX_KEY="TA_KEY"
$env:PAX_SECRET="TON_SECRET"
mvn -q -DskipTests spring-boot:run
```

### Front
```
cd ..\kpiFrontGoinsight
npm install
npm run dev
```

## Points d’attention
- `application.example.yml` contient des valeurs fictives : le copier en `./application.yml` (ignoré par git) et le remplir, ou utiliser les variables d’environnement.
- Les anciennes clés PAX ont été publiées dans l’historique git (commit `1c3bb6d`) : elles doivent être régénérées dans la console PAX.
- Variables d’environnement de sécurité :
  - `JWT_SECRET` : au moins 32 caractères. Sinon une clé aléatoire est générée à chaque démarrage (les tokens expirent au redémarrage).
  - `AUTH_ENABLED=true` (ou profil `prod`) pour exiger un token sur `/api/**`.
  - `AUTH_SEED_PASSWORD` (+ `AUTH_SEED_EMAIL`) : crée un premier compte seulement si la table `users` est vide. Plus de mot de passe par défaut.
- Les vues `vw_tpe_daily_kpi` / `vw_tpe_weekly_kpi` ne sont pas dans les migrations : sans elles, `/api/availability`, `/api/export` et `/api/metrics` échouent.
- Flyway n’est pas branché : les scripts `db/migration` ne s’exécutent pas automatiquement.

## TODO court
- Vérifier que la DB locale est recréée avec le nouveau schéma.
- Lancer une ingestion PAX et valider record/snapshot.
- Vérifier les vues KPI côté front.
