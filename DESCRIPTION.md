# Description Projets KPIS (Greenpay)

**Resume**
- Deux projets distincts : `kpijava` (backend Java/Spring Boot) et `kpiFrontGoinsight` (frontend React/Vite).
- Objectif global : ingestion et exposition d'indicateurs KPI/TPE cote backend, avec un tableau de bord cote frontend.

**kpijava (Backend API)**
- Tech stack : Java 17, Spring Boot 3.5.x, Spring Web, Spring Data JPA, Spring Security, Lombok, MySQL, PAX Market SDK, JWT (jjwt), Retry.
- Entree principale : `src/main/java/com/example/paxapi/PaxapiApplication.java`.
- Configuration principale : `src/main/resources/application.yml` (port 8080, CORS, MySQL, GoInsight, JWT).
- Domaine fonctionnel principal :
  - Ingestion GoInsight "Greenpay" (fusion base + batterie) avec pagination robuste, upsert en base, snapshots par creneau 30 minutes.
  - Planification automatique via scheduler + endpoints d'administration pour lancer/reinitialiser.
  - Exposition de donnees "timeline" et d'historiques TPE.
  - Gestion des KPI "policies".
  - Integration PAX Reseller (SDK).

**Endpoints majeurs (groupes)**
- Ingestion GoInsight :
  - `POST /api/ingest/goinsight/greenpay`
  - `POST /api/ingest/goinsight/greenpay/all`
  - `POST /api/admin/ingest/run`
  - `GET  /api/admin/ingest/status`
  - `POST /api/admin/ingest/reset-lock`
- Donnees TPE / Timeline :
  - `GET /api/tpe` (liste + recherche)
  - `GET /api/tpe/{sn}/history`
  - `GET /api/tpe/history/last`
  - `GET /api/timeline/window`
  - `GET /api/timeline/{sn}/window`
- KPI Policies :
  - `GET /api/kpi/policies`
  - `GET /api/kpi/policies/{id}`
  - `GET /api/kpi/policies/latest`
  - `POST /api/kpi/policies`
  - `PUT /api/kpi/policies/{id}`
  - `DELETE /api/kpi/policies/{id}`
  - `GET /api/kpi/policies/{id}/export`
- Alias Policies (front) :
  - `GET /api/policies`
  - `GET /api/policies/{id}`
  - `POST /api/policies`
  - `PUT /api/policies/{id}`
  - `DELETE /api/policies/{id}`
- KPI Availability & Exports :
  - `GET /api/availability/daily`
  - `POST /api/availability/daily/compute`
  - `GET /api/availability/weekly`
  - `POST /api/availability/weekly/compute`
  - `GET /api/export/daily/export`
  - `GET /api/export/weekly/export`
- KPI Metrics & Locks :
  - `GET /api/metrics/metrics/summary/latest`
  - `POST /api/locks/{policyId}/lock`
- Auth / Resellers :
  - `POST /api/auth/login`
  - `GET /api/resellers`

**Notes techniques**
- `SecurityConfig` est stateless, et l'auth se pilote via `AUTH_ENABLED`.
- Les secrets sont passes par variables d'environnement (`PAX_*`, `DB_*`, `JWT_SECRET`).

**kpiFrontGoinsight (Frontend Web)**
- Tech stack : React 19, Vite, TypeScript, Tailwind CSS v4, Axios, React Router, Sonner.
- Base de template : TailAdmin (nettoye/allege pour ne garder que le KPI).
- Entree principale : `src/main.tsx`, routes dans `src/App.tsx`.
- Styles : `src/index.css`.
- API client : `src/lib/api.js` (Axios). Base par defaut : `https://kpiapijs.onrender.com` (override via `VITE_API_BASE`).
- Proxy dev Vite : `/api` -> `http://localhost:8080` (voir `vite.config.ts`).

**Pages KPI principales**
- `/kpi-policies-availability` : gestion/edition des policies (page `src/pages/Kpi/Policies/Policies.jsx`).
- `/kpi-policies-locks` : gestion des verrous (page `src/pages/Kpi/Policies/Locks.jsx`).
- `/kpi-daily-monitoring` : disponibilite quotidienne (page `src/pages/Kpi/Availibility/Daily.jsx`).
- `/kpi-weekly-review` : disponibilite hebdo (page `src/pages/Kpi/Availibility/Weekly.jsx`).

**Services API cote front**
- `src/services/policies.js` -> `/api/policies`

**Commandes locales (indicatives)**
- Backend : `./mvnw spring-boot:run`
- Frontend : `npm install` puis `npm run dev`
