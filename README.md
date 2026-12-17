# College Students List (Java demo)

Three-tier demo app, same layout as the reference diagram:

```
frontend (port 3000)  --API_URL-->  api (port 4000)  --DATABASE_URL-->  db (postgres:17-alpine, port 5432)
```

- **frontend** – `com.college.frontend.FrontendServer`: serves the university portal UI (`src/main/resources/static/index.html`) and proxies `/api/*` to `API_URL`. Features: dashboard stats, enrolment charts, search + department/year/status filters, sorting, pagination, add/edit/delete dialogs, CSV export.
- **api** – `com.college.api.ApiServer`: REST API using the JDK `HttpServer` and JDBC.
  - `GET /students`, `POST /students`, `PUT /students/{id}`, `DELETE /students/{id}`, `GET /health`
  - Student fields: name, rollNo (unique), department, year (1-4), email, phone, cgpa (0-10), status (Active / On Leave / Graduated / Suspended). Invalid input returns 400, duplicate roll number returns 409.
  - Uses Postgres when `DATABASE_URL` is set (optional `DB_USER`, `DB_PASSWORD`); otherwise falls back to in-memory storage. Both are seeded with sample students when empty.
- **db** – Postgres 17; the `students` table is created automatically.

## Run with Docker

```
docker compose up --build
```

Open http://localhost:3000

## Run locally (JDK 21 + Maven)

```
mvn package
# api (in-memory data; set DATABASE_URL=jdbc:postgresql://localhost:5432/college DB_USER=... DB_PASSWORD=... for Postgres)
java -cp "target/classes;target/lib/*" com.college.api.ApiServer
# frontend (in another terminal)
java -cp "target/classes;target/lib/*" com.college.frontend.FrontendServer
```

Use `:` instead of `;` in the classpath on Linux/macOS. Environment variables: `PORT`, `API_URL` (default `http://localhost:4000`), `DATABASE_URL`.