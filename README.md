# Campus Equipment Lending (Lab 02)

Spring Boot REST API for managing campus lending desks (`LendingDeskProfile`) and individual equipment units (`EquipmentItem`) backed by PostgreSQL.

Base package: `edu.sst.campusequipmentlending`  
Entry point: `CampusEquipmentLendingApplication`  
Stack: Java 17+, Spring Boot 4.1.2, Spring Data JPA, Jakarta Bean Validation, PostgreSQL

## What is included

- `LendingDeskProfile` module (`/api/profiles`): create, list all, get by ID, full replace (`PUT`), partial update (`PATCH`), and case-insensitive tag search.
- `EquipmentItem` module (`/api/listings`): create, list all, get by ID, full replace (`PUT`), partial update (`PATCH`), case-insensitive tag search, and lookup by owning desk ID.
- Separate `CreateRequest`, `ReplaceRequest`, `PatchRequest`, and `Response` DTOs for both resources under `edu.sst.campusequipmentlending.dto`.
- Custom JPQL queries (`findDistinctByTag`) using bound parameters (`:tag`) so tag searches match whole tags case-insensitively without returning duplicate records.
- Postman collection at `postman/CampusEquipmentLending-Lab02.postman_collection.json`.

Per Lab 02 scope, authentication, pagination, loan requests, and a global `@RestControllerAdvice` error handler are not part of this submission. Standard Spring MVC validation and `ResponseStatusException` handle `400`, `404`, and `409` responses.

## Local setup and PostgreSQL

### Option 1: Local PostgreSQL

1. Make sure PostgreSQL is running on `localhost:5432`.
2. Create the database:

```sql
CREATE DATABASE campus_equipment_lending;
```

3. Update credentials if yours differ from the defaults (`postgres` / `postgres`) either in `src/main/resources/application.properties` or via environment variables:

```powershell
$env:DB_URL="jdbc:postgresql://localhost:5432/campus_equipment_lending"
$env:DB_USERNAME="postgres"
$env:DB_PASSWORD="your_password"
```

### Option 2: Docker Compose (PostgreSQL only)

```bash
docker compose up -d
```

This starts PostgreSQL on port `5432` with database `campus_equipment_lending` and persistent volume `pg_data`.

### Running the app and tests

```bash
# Run automated integration tests (uses H2 in PostgreSQL compatibility mode)
mvn test

# Start the API server (uses PostgreSQL configured above)
mvn spring-boot:run
```

On Windows PowerShell with JDK 24 installed at `C:\Program Files\Java\jdk-24`, set `JAVA_HOME` first if `java` on `PATH` points somewhere else:

```powershell
$env:JAVA_HOME="C:\Program Files\Java\jdk-24"
```

`spring.jpa.hibernate.ddl-auto=update` is enabled so tables are created automatically and records persist across application restarts.

## API endpoints

### Lending Desk Profiles (`/api/profiles`)

| Method | Path | Service / Controller Method | Status |
|---|---|---|---|
| `POST` | `/api/profiles` | `create` | `201 Created`, `400`, `409` |
| `GET` | `/api/profiles` | `findAll` | `200 OK` |
| `GET` | `/api/profiles/{id}` | `findById` | `200 OK`, `404` |
| `PUT` | `/api/profiles/{id}` | `replace` | `200 OK`, `400`, `404`, `409` |
| `PATCH` | `/api/profiles/{id}` | `patch` | `200 OK`, `400`, `404`, `409` |
| `GET` | `/api/profiles/search?tag=...` | `searchByTag` | `200 OK`, `400` |

### Equipment Items (`/api/listings`)

| Method | Path | Service / Controller Method | Status |
|---|---|---|---|
| `POST` | `/api/listings` | `create` | `201 Created`, `400`, `404` |
| `GET` | `/api/listings` | `findAll` | `200 OK` |
| `GET` | `/api/listings/{id}` | `findById` | `200 OK`, `404` |
| `PUT` | `/api/listings/{id}` | `replace` | `200 OK`, `400`, `404` |
| `PATCH` | `/api/listings/{id}` | `patch` | `200 OK`, `400`, `404` |
| `GET` | `/api/listings/search?tag=...` | `searchByTag` | `200 OK`, `400` |
| `GET` | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | `200 OK`, `404` |

## Example requests (walkthrough)

Create the Media Lab profile:

```bash
curl -X POST http://localhost:8080/api/profiles \
  -H "Content-Type: application/json" \
  -d '{
    "deskName": "Media Lab Lending Desk",
    "email": "media-desk@example.test",
    "equipmentSummary": "Camera and audio equipment",
    "supportedCategories": ["media"]
  }'
```

Response (`201 Created`):

```json
{
  "id": 1,
  "deskName": "Media Lab Lending Desk",
  "email": "media-desk@example.test",
  "equipmentSummary": "Camera and audio equipment",
  "supportedCategories": ["media"]
}
```

Create `Camera CAM-014` under profile `1`:

```bash
curl -X POST http://localhost:8080/api/listings \
  -H "Content-Type: application/json" \
  -d '{
    "assetName": "Camera CAM-014",
    "description": "Mirrorless camera kit with battery and bag",
    "categories": ["camera"],
    "ownerId": 1
  }'
```

Response (`201 Created`):

```json
{
  "id": 1,
  "assetName": "Camera CAM-014",
  "description": "Mirrorless camera kit with battery and bag",
  "categories": ["camera"],
  "ownerId": 1
}
```

Mixed-case tag searches and owner lookup:

```bash
curl "http://localhost:8080/api/profiles/search?tag=MEDIA"
curl "http://localhost:8080/api/listings/search?tag=Camera"
curl "http://localhost:8080/api/listings/by-owner/1"
```

Patching one field while keeping the rest unchanged:

```bash
curl -X PATCH http://localhost:8080/api/profiles/1 \
  -H "Content-Type: application/json" \
  -d '{
    "equipmentSummary": "Mirrorless cameras, lenses, and audio kits",
    "email": null
  }'
```

## DTO and design decisions

- **Separate request and response DTOs:** Controllers never accept or return JPA entities directly. This keeps database relationships (like `@OneToMany` / `@ManyToOne` lazy proxies) inside the service layer and returns flat fields such as `ownerId`.
- **Generated IDs are protected:** Request DTOs do not include `id`. On `PUT` and `PATCH`, the path variable `{id}` identifies the target row and the generated primary key is never overwritten.
- **`PUT` vs `PATCH`:**
  - `PUT` (`ReplaceRequest`) expects the full editable state; missing required fields, blank strings, invalid emails, or empty category lists return `400 Bad Request`.
  - `PATCH` (`PatchRequest`) only updates non-null fields. Because standard Java DTO fields do not distinguish omitted JSON keys from explicit `null`, **explicit `null` in a `PATCH` request is treated as "keep the existing value"** rather than clearing the column. Non-null blank strings (like `"   "`), invalid email formats, or empty category arrays return `400 Bad Request`.
- **Email uniqueness:** Checked case-insensitively with `LendingDeskProfileRepository.findByEmailIgnoreCase`. On `PUT` and `PATCH`, the current profile's own ID is ignored so re-sending its existing email still returns `200 OK`, while reusing another profile's email returns `409 Conflict`.
- **Tag normalization and JPQL search:** Categories are trimmed and deduplicated case-insensitively before saving. `findDistinctByTag` uses `SELECT DISTINCT ... JOIN ... WHERE LOWER(c) = LOWER(:tag)` so partial strings (e.g. `cam`) do not match `camera`, case is ignored, and matching records are returned once.
- **Owner existence check:** `EquipmentItemService.findByOwnerId` checks `profileRepository.existsById(ownerId)` before querying `findByOwner_Id(ownerId)`, so unknown owners return `404 Not Found` while valid owners with no listings return `200 OK` with `[]`.

## Repository methods

- `LendingDeskProfileRepository`: `findByEmailIgnoreCase`, `findDistinctByTag`
- `EquipmentItemRepository`: `findDistinctByTag`, `findByOwner_Id`

## Verification results

Ran `CampusEquipmentLendingIntegrationTest` (Spring Boot `MockMvc` + H2 in PostgreSQL mode) on 2026-12-22:

- `Tests run: 4, Failures: 0, Errors: 0, Skipped: 0` (`BUILD SUCCESS`)
- Verified:
  - Walkthrough create, list, get by ID, mixed-case tag search (`MEDIA`, `CaMeRa`), partial tag non-match (`cam` -> `[]`), and owner lookup (`/api/listings/by-owner/{ownerId}`).
  - Duplicate tag deduplication and single-row return from `findDistinctByTag`.
  - `PUT` full replace preserving generated ID and allowing same-record email, plus reassigning a listing's `ownerId`.
  - `PATCH` partial update preserving omitted fields and ignoring explicit `null`.
  - `409 Conflict` for duplicate case-insensitive email on `POST` and `PATCH`.
  - `400 Bad Request` for blank fields, invalid email, empty category list, and blank search tag.
  - `404 Not Found` for missing profile/listing, creating a listing with an unknown `ownerId`, and `/api/listings/by-owner/{unknownId}`.

Note: PostgreSQL was not running on `localhost:5432` in the environment where the tests were executed. Before submitting, start local PostgreSQL (or `docker compose up -d`), run `mvn spring-boot:run`, run the Postman checklist in `postman/CampusEquipmentLending-Lab02.postman_collection.json`, stop and restart the app, and confirm the created records are still returned by `GET /api/profiles` and `GET /api/listings`.

## Submission checklist

- [ ] Verify PostgreSQL persistence across an app restart using Postman.
- [ ] Initialize/push this project to your GitHub repository and verify instructor access.
- [ ] Copy the full commit hash after pushing and submit it with your SST details on the Lab 02 form.
