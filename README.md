# Film Festival Submission Portal

Spring Boot Lab 02 project for managing **filmmaker profiles** (`FilmmakerProfile`) and their **draft film entries** (`FilmEntry`) backed by PostgreSQL and Spring Data JPA.

- **Application name:** `Film Festival Submission Portal`
- **Base package:** `edu.sst.filmfestivalsubmissionportal`
- **Entry point:** `edu.sst.filmfestivalsubmissionportal.FilmFestivalSubmissionPortalApplication`
- **Stack:** Java 21, Spring Boot 4.1.2 (`spring-boot-starter-webmvc`, `spring-boot-starter-data-jpa`), PostgreSQL JDBC (`42.7.14`), Maven

---

## Project Structure

```text
film-festival-submission-portal/
├── pom.xml
├── README.md
├── postman/
│   └── Film-Festival-Submission-Portal.postman_collection.json
├── scripts/
│   └── verify-api.ps1
└── src/
    ├── main/
    │   ├── java/edu/sst/filmfestivalsubmissionportal/
    │   │   ├── FilmFestivalSubmissionPortalApplication.java
    │   │   ├── controller/
    │   │   │   ├── FilmmakerProfileController.java
    │   │   │   └── FilmEntryController.java
    │   │   ├── dto/
    │   │   │   ├── FilmmakerProfileCreateRequest.java
    │   │   │   ├── FilmmakerProfileReplaceRequest.java
    │   │   │   ├── FilmmakerProfilePatchRequest.java
    │   │   │   ├── FilmmakerProfileResponse.java
    │   │   │   ├── FilmEntryCreateRequest.java
    │   │   │   ├── FilmEntryReplaceRequest.java
    │   │   │   ├── FilmEntryPatchRequest.java
    │   │   │   └── FilmEntryResponse.java
    │   │   ├── entity/
    │   │   │   ├── FilmmakerProfile.java
    │   │   │   └── FilmEntry.java
    │   │   ├── repository/
    │   │   │   ├── FilmmakerProfileRepository.java
    │   │   │   └── FilmEntryRepository.java
    │   │   └── service/
    │   │       ├── FilmmakerProfileService.java
    │   │       └── FilmEntryService.java
    │   └── resources/
    │       └── application.properties
    └── test/
        └── java/edu/sst/filmfestivalsubmissionportal/
            ├── FilmmakerProfileControllerTest.java
            ├── FilmEntryControllerTest.java
            ├── FilmmakerProfileServiceTest.java
            ├── FilmEntryServiceTest.java
            └── RepositoryQueryContractTest.java
```

---

## Setup and Database Instructions

### 1. Create the PostgreSQL Database

Ensure PostgreSQL is running (default `localhost:5432`) and create the database:

```sql
CREATE DATABASE film_festival;
```

Tables are created and updated automatically on startup via Hibernate (`spring.jpa.hibernate.ddl-auto=update`):
- `filmmaker_profiles` (unique constraint `uk_filmmaker_profile_email` on `email`)
- `filmmaker_profile_tags` (`@ElementCollection` for genre tags)
- `film_entries` (foreign key `fk_film_entry_owner` referencing `filmmaker_profiles.id`)
- `film_entry_tags` (`@ElementCollection` for genre/format tags)

### 2. Configure Environment Variables

`src/main/resources/application.properties` reads standard environment variables with local defaults:

| Variable | Default | Purpose |
|---|---|---|
| `SERVER_PORT` | `8080` | HTTP port |
| `DB_URL` | `jdbc:postgresql://localhost:5432/film_festival` | PostgreSQL JDBC URL |
| `DB_USERNAME` | `postgres` | Database user |
| `DB_PASSWORD` | `postgres` | Database password |
| `DDL_AUTO` | `update` | Hibernate schema strategy |
| `SHOW_SQL` | `false` | Log SQL statements |

### 3. Build, Test, and Run

PowerShell:
```powershell
$env:DB_URL="jdbc:postgresql://localhost:5432/film_festival"
$env:DB_USERNAME="postgres"
$env:DB_PASSWORD="your-password"

mvn test
mvn package -DskipTests
java -jar target\film-festival-submission-portal-0.0.1-SNAPSHOT.jar
```

Bash/macOS/Linux:
```bash
export DB_URL="jdbc:postgresql://localhost:5432/film_festival"
export DB_USERNAME="postgres"
export DB_PASSWORD="your-password"

mvn test
mvn package -DskipTests
java -jar target/film-festival-submission-portal-0.0.1-SNAPSHOT.jar
```

---

## API Endpoints

### Filmmaker Profiles (`/api/profiles`)

| HTTP | Path | Controller Method | Success Status |
|---|---|---|---|
| `POST` | `/api/profiles` | `create` | `201 Created` |
| `GET` | `/api/profiles` | `findAll` | `200 OK` |
| `GET` | `/api/profiles/{id}` | `findById` | `200 OK` |
| `PUT` | `/api/profiles/{id}` | `replace` | `200 OK` |
| `PATCH` | `/api/profiles/{id}` | `patch` | `200 OK` |
| `GET` | `/api/profiles/search?tag=...` | `searchByTag` | `200 OK` |

### Film Entries (`/api/listings`)

| HTTP | Path | Controller Method | Success Status |
|---|---|---|---|
| `POST` | `/api/listings` | `create` | `201 Created` |
| `GET` | `/api/listings` | `findAll` | `200 OK` |
| `GET` | `/api/listings/{id}` | `findById` | `200 OK` |
| `PUT` | `/api/listings/{id}` | `replace` | `200 OK` |
| `PATCH` | `/api/listings/{id}` | `patch` | `200 OK` |
| `GET` | `/api/listings/search?tag=...` | `searchByTag` | `200 OK` |
| `GET` | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | `200 OK` |

### Status Code Policy

- `201 Created` — resource created
- `200 OK` — read, search, list, replace, or patch succeeded (empty list/search returns `[]`)
- `400 Bad Request` — invalid or missing required input, blank tag/query param, invalid email, explicit `null` on a required PATCH field
- `404 Not Found` — missing profile, missing listing, or unknown `ownerId` (including `GET /api/listings/by-owner/{unknownOwnerId}`)
- `409 Conflict` — duplicate contact email (case-insensitive)

*(Authentication, pagination, and a global error handler are intentionally outside Lab 02 scope; services throw `ResponseStatusException` directly.)*

---

## Sample Walkthrough (`curl`)

### 1. Create Mira Sen

```bash
curl -i -X POST http://localhost:8080/api/profiles \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Mira Sen",
    "email": "mira@example.test",
    "bio": "Independent documentary filmmaker",
    "tags": ["documentary"]
  }'
```

Response (`201 Created`):
```json
{
  "id": 1,
  "name": "Mira Sen",
  "email": "mira@example.test",
  "bio": "Independent documentary filmmaker",
  "tags": ["documentary"]
}
```

### 2. Create Night Market under Mira Sen

```bash
curl -i -X POST http://localhost:8080/api/listings \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Night Market",
    "synopsis": "Short documentary about an evening market",
    "tags": ["short-film"],
    "ownerId": 1
  }'
```

Response (`201 Created`):
```json
{
  "id": 1,
  "title": "Night Market",
  "synopsis": "Short documentary about an evening market",
  "tags": ["short-film"],
  "ownerId": 1
}
```

### 3. Search by Tag (Case-Insensitive) & Retrieve by Owner

```bash
curl -i "http://localhost:8080/api/profiles/search?tag=DoCuMeNtArY"
curl -i "http://localhost:8080/api/listings/search?tag=ShOrT-FiLm"
curl -i "http://localhost:8080/api/listings/by-owner/1"
```

### 4. Replace (`PUT`) vs Partial Update (`PATCH`)

```bash
# PUT supplies full editable state (preserves generated id)
curl -i -X PUT http://localhost:8080/api/profiles/1 \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Mira Sen",
    "email": "mira@example.test",
    "bio": "Independent documentary filmmaker and editor",
    "tags": ["documentary", "non-fiction"]
  }'

# PATCH updates only supplied fields; omitted fields stay unchanged
curl -i -X PATCH http://localhost:8080/api/profiles/1 \
  -H "Content-Type: application/json" \
  -d '{"bio": "Based in Bengaluru"}'

# Explicit null clears optional bio, while explicit null on required name returns 400
curl -i -X PATCH http://localhost:8080/api/profiles/1 \
  -H "Content-Type: application/json" \
  -d '{"bio": null}'

curl -i -X PATCH http://localhost:8080/api/profiles/1 \
  -H "Content-Type: application/json" \
  -d '{"name": null}'
```

---

## DTO and Repository Design Decisions

- **Separate DTOs per operation** in `edu.sst.filmfestivalsubmissionportal.dto`: `CreateRequest`, `ReplaceRequest`, `PatchRequest`, and `Response` for both `FilmmakerProfile` and `FilmEntry`. Entities never leave the service layer.
- **Immutability where appropriate:** `CreateRequest`, `ReplaceRequest`, and `Response` DTOs are Java `record`s. `PatchRequest` DTOs are classes with presence flags (`hasName()`, `hasEmail()`, `hasBio()`, `hasTags()`, `hasTitle()`, `hasSynopsis()`, `hasOwnerId()`) toggled inside each setter so Jackson deserialization distinguishes omitted fields from explicit JSON `null`.
- **Explicit `null` policy on `PATCH`:**
  - **Omitted field:** preserved unchanged.
  - **Required field set to `null`** (`name`, `email`, `tags`, `title`, `ownerId`): rejected with `400 Bad Request`.
  - **Optional text field set to `null`** (`bio`, `synopsis`): clears the stored value to `null`. Blank whitespace-only strings return `400 Bad Request`.
- **Email uniqueness:** emails are trimmed and stored lowercased (`mira@example.test`), guarded by both a DB unique constraint (`uk_filmmaker_profile_email`) and a service-level `findByEmailIgnoreCase` check. Updating a profile while keeping its own email (even with different casing) is allowed; colliding with another profile returns `409 Conflict`.
- **Tag normalization & JPQL search:** incoming tags are trimmed, rejected if blank/null, and deduplicated case-insensitively inside a `LinkedHashSet` while preserving first-seen casing. Both repositories expose `findDistinctByTag` with bound `:tag` JPQL (`SELECT DISTINCT ... JOIN ... t WHERE LOWER(t) = LOWER(:tag) ORDER BY ...`), matching complete tags case-insensitively and returning each record once.
- **Owner lookups:** `FilmEntryService.findByOwnerId` checks `profileRepository.existsById(ownerId)` before calling `entryRepository.findByOwner_Id(ownerId)` so an unknown owner returns `404 Not Found`, while an existing owner with no listings returns `[]`.

---

## Verification Results

### Automated Build & Tests (Verified)

Ran offline Maven test suite and executable jar packaging with Java 21 / Spring Boot 4.1.2:

| Suite | Tests | Failures | Errors | Status |
|---|---:|---:|---:|---|
| `FilmEntryControllerTest` | 7 | 0 | 0 | Passed |
| `FilmEntryServiceTest` | 5 | 0 | 0 | Passed |
| `FilmmakerProfileControllerTest` | 8 | 0 | 0 | Passed |
| `FilmmakerProfileServiceTest` | 7 | 0 | 0 | Passed |
| `RepositoryQueryContractTest` | 2 | 0 | 0 | Passed |
| **Total** | **29** | **0** | **0** | **BUILD SUCCESS** |

- `mvn package -DskipTests` succeeded and produced `target/film-festival-submission-portal-0.0.1-SNAPSHOT.jar`.
- Covered behaviors: `201` on create, `200` on read/update, `[]` on empty list/search, `400` on invalid input and missing query params, `404` on missing record/owner, `409` on duplicate email, Jackson 3 `PATCH` omitted vs explicit `null` handling, email normalization & case-insensitive uniqueness, tag deduplication, and JPQL contract verification.

### Live PostgreSQL & Restart Verification (Verified)

Ran the packaged jar against PostgreSQL `19.0` (`jdbc:postgresql://localhost:5432/film_festival`), executed `scripts/verify-api.ps1`, stopped the server (`PID 9000`), restarted it (`PID 11908`), and re-queried the persisted records:

```text
Initial GET /api/profiles: []
PASS [201] Create Mira Sen
PASS [409] Duplicate email rejected
PASS [400] Invalid email rejected
PASS [404] Missing profile 404
PASS [200] Profile mixed-case tag search
PASS [200] Profile search no match
PASS [200] Replace profile (PUT)
PASS [200] Patch profile bio only
PASS [200] Patch profile bio null clears field
PASS [400] Patch profile required name null rejected
PASS [201] Create Night Market
PASS [404] Create listing unknown owner 404
PASS [404] Listings by unknown owner 404
PASS [200] Listing mixed-case tag search
PASS [200] Listings by existing owner
PASS [200] Patch listing title only
PASS [400] Patch listing required ownerId null rejected
```

Post-restart responses confirmed persistence and DTO shapes:

```text
GET /api/profiles/1:
{"id":1,"name":"Mira Sen","email":"mira@example.test","bio":null,"tags":["documentary","non-fiction"]}

GET /api/listings/1:
{"id":1,"title":"Night Market: Extended Cut","synopsis":"Short documentary about an evening market","tags":["short-film"],"ownerId":1}

GET /api/listings/by-owner/1:
[{"id":1,"title":"Night Market: Extended Cut","synopsis":"Short documentary about an evening market","tags":["short-film"],"ownerId":1}]

GET /api/profiles/search?tag=DOCUMENTARY:
[{"id":1,"name":"Mira Sen","email":"mira@example.test","bio":null,"tags":["documentary","non-fiction"]}]

GET /api/listings/search?tag=Short-Film:
[{"id":1,"title":"Night Market: Extended Cut","synopsis":"Short documentary about an evening market","tags":["short-film"],"ownerId":1}]
```

---

## Submission Checklist

- [x] Run live API + restart persistence test against PostgreSQL and record the output in `README.md`.
- [ ] Push this repository to GitHub (confirm the instructor has access).
- [ ] Copy the full commit hash of the pushed commit (`git rev-parse HEAD`).
- [ ] Submit the SST Lab 02 form with your full name, SST email address, SST roll number, GitHub repo URL, and full commit hash.
