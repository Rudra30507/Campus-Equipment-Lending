# Campus Equipment Lending (Lab 02 & Lab 03)

Spring Boot REST API for managing campus lending desks (`LendingDeskProfile`) and equipment units (`EquipmentItem`) backed by PostgreSQL.

Base package: `edu.sst.campusequipmentlending`  
Entry point: `CampusEquipmentLendingApplication`  
Stack: Java 17+, Spring Boot 4.1.2, Spring Data JPA, Jakarta Bean Validation, PostgreSQL

## What is included

- `LendingDeskProfile` module (`/api/profiles`): create, paged list, get by ID, full replace (`PUT`), partial update (`PATCH`), and paged case-insensitive tag search.
- `EquipmentItem` module (`/api/listings`): create, paged list, get by ID, full replace (`PUT`), partial update (`PATCH`), paged case-insensitive tag search, and paged lookup by owning desk ID.
- Separate `CreateRequest`, `ReplaceRequest`, `PatchRequest`, `Response`, and `PageResponse` DTOs for both resources under `edu.sst.campusequipmentlending.dto`.
- Jakarta Bean Validation on request DTOs, nested tag elements, path variables, and query parameters (`@Valid` + `@Validated`).
- Database-level pagination (`Pageable` sorted by `id` ascending) with explicit distinct `countQuery` for tag searches.
- Custom exceptions (`LendingDeskProfileNotFoundException`, `EquipmentItemNotFoundException`, `DuplicateLendingDeskProfileEmailException`, `InvalidRequestException`) and centralized `GlobalExceptionHandler` returning `ErrorResponse`.
- Postman collections under `postman/` (`CampusEquipmentLending-Lab02.postman_collection.json` and `CampusEquipmentLending-Lab03.postman_collection.json`).

## Local setup and PostgreSQL

### Option 1: Local PostgreSQL

1. Make sure PostgreSQL is running on `localhost:5432`.
2. Create the database:

```sql
CREATE DATABASE campus_equipment_lending;
```

3. Update credentials if yours differ from the defaults (`postgres` / `postgres`) in `src/main/resources/application.properties` or via environment variables:

```powershell
$env:DB_URL="jdbc:postgresql://localhost:5432/campus_equipment_lending"
$env:DB_USERNAME="postgres"
$env:DB_PASSWORD="your_password"
```

### Option 2: Docker Compose (PostgreSQL only)

```bash
docker compose up -d
```

Starts PostgreSQL on port `5432` with database `campus_equipment_lending` and persistent volume `pg_data`.

### Running the app and tests

```bash
# Run automated tests (H2 in PostgreSQL compatibility mode)
mvn test

# Start the API server (PostgreSQL)
mvn spring-boot:run
```

On Windows PowerShell with JDK 24 installed at `C:\Program Files\Java\jdk-24`, set `JAVA_HOME` first if needed:

```powershell
$env:JAVA_HOME="C:\Program Files\Java\jdk-24"
```

`spring.jpa.hibernate.ddl-auto=update` is enabled so tables are updated automatically and records survive restarts.

## Validation rules (Lab 03)

Strings and tag elements are trimmed in DTO setters before Bean Validation runs:

| Field | Rule |
|---|---|
| `deskName` / `assetName` | Required, nonblank, 2 to 100 chars after trimming |
| `email` | Required, valid email format, at most 254 chars |
| `equipmentSummary` / `description` | Required, nonblank, 5 to 1000 chars after trimming |
| `supportedCategories` / `categories` | Array required on create/replace; 0 to 10 tags, each nonblank and 1 to 40 chars after trimming |
| `ownerId` | Required on create/replace; positive integer |
| `id` / `ownerId` path vars | Positive integer (`@Positive`) |
| `tag` search query param | Required, trimmed, nonblank, 1 to 40 chars |
| `page` query param | Default `0`, minimum `0` |
| `size` query param | Default `10`, range `1` to `100` |

### PATCH rules

- Omitted fields are preserved unchanged.
- An empty body `{}` is a valid no-op (`200 OK`).
- Explicit `null` for required fields (e.g. `{"email": null}`, `{"supportedCategories": null}`, `{"ownerId": null}`) is rejected with `400 Bad Request` and leaves stored data unchanged.
- Passing `[]` for `supportedCategories` or `categories` clears the tags (`200 OK`).

## API endpoints

### Lending Desk Profiles (`/api/profiles`)

| Method | Path | Method | Response |
|---|---|---|---|
| `POST` | `/api/profiles` | `create` | `201` `LendingDeskProfileResponse` |
| `GET` | `/api/profiles?page=0&size=10` | `findAll` | `200` `LendingDeskProfilePageResponse` |
| `GET` | `/api/profiles/{id}` | `findById` | `200` `LendingDeskProfileResponse` |
| `PUT` | `/api/profiles/{id}` | `replace` | `200` `LendingDeskProfileResponse` |
| `PATCH` | `/api/profiles/{id}` | `patch` | `200` `LendingDeskProfileResponse` |
| `GET` | `/api/profiles/search?tag=...&page=0&size=10` | `searchByTag` | `200` `LendingDeskProfilePageResponse` |

### Equipment Items (`/api/listings`)

| Method | Path | Method | Response |
|---|---|---|---|
| `POST` | `/api/listings` | `create` | `201` `EquipmentItemResponse` |
| `GET` | `/api/listings?page=0&size=10` | `findAll` | `200` `EquipmentItemPageResponse` |
| `GET` | `/api/listings/{id}` | `findById` | `200` `EquipmentItemResponse` |
| `PUT` | `/api/listings/{id}` | `replace` | `200` `EquipmentItemResponse` |
| `PATCH` | `/api/listings/{id}` | `patch` | `200` `EquipmentItemResponse` |
| `GET` | `/api/listings/search?tag=...&page=0&size=10` | `searchByTag` | `200` `EquipmentItemPageResponse` |
| `GET` | `/api/listings/by-owner/{ownerId}?page=0&size=10` | `findByOwnerId` | `200` `EquipmentItemPageResponse` |

## Pagination response format

All five collection routes return:

```json
{
  "content": [],
  "page": 0,
  "size": 10,
  "totalElements": 0,
  "totalPages": 0,
  "first": true,
  "last": true
}
```

Results are filtered in the database before pagination and sorted by generated `id` ascending. Out-of-range pages return `200 OK` with empty `content` and accurate totals. When there are no matching records, `totalPages` is `0` and both `first` and `last` are `true`.

## Error response format

All errors are handled centrally by `GlobalExceptionHandler` (`@RestControllerAdvice`) and return:

```json
{
  "status": 400,
  "message": "Validation failed",
  "path": "/api/profiles",
  "errors": {
    "deskName": "Desk name must be 2 to 100 characters"
  }
}
```

- `400`: `InvalidRequestException`, `MethodArgumentNotValidException`, `ConstraintViolationException`, `HandlerMethodValidationException`, malformed JSON, wrong parameter type, missing required parameter
- `404`: `LendingDeskProfileNotFoundException`, `EquipmentItemNotFoundException`, unknown route
- `405` / `415`: preserved framework HTTP statuses
- `409`: `DuplicateLendingDeskProfileEmailException` (also translated from DB `DataIntegrityViolationException` on `saveAndFlush`)
- `500`: `catchAll` logs the cause server-side and returns `{"status": 500, "message": "Internal server error", "path": "...", "errors": {}}`

## Verification results

Ran `CampusEquipmentLendingIntegrationTest` and `GlobalExceptionHandlerTest` on 2026-12-23:

- `Tests run: 5, Failures: 0, Errors: 0, Skipped: 0` (`BUILD SUCCESS`)
- Covered:
  - Walkthrough create, get, paged list, mixed-case tag search (`MEDIA`, `CaMeRa`), partial tag non-match (`cam`), and owner lookup.
  - All five paginated routes sorted by `id` ascending, distinct tag counts, empty matches (`totalPages=0`, `first=true`, `last=true`), and out-of-range pages.
  - Valid/invalid trimmed length boundaries, max 10 tags, blank element inside array, blank email in `PATCH`, tag > 40 chars on search.
  - Empty `PATCH` `{}` no-op, `[]` clearing tags, and explicit `null` rejection with `400` leaving stored data unchanged.
  - Invalid path IDs, invalid `page`/`size`, missing `tag`, malformed JSON, and wrong JSON field types (`400`).
  - Missing profiles, listings, and unknown owners (`404`); duplicate email on `POST`/`PUT`/`PATCH` (`409`).
  - Framework statuses (`405`, `415`) and `catchAll` simulated unexpected exception returning safe `500` `ErrorResponse`.

Note: Live PostgreSQL was not running during the automated test run; tests ran against H2 in PostgreSQL compatibility mode. Before submitting, run the app against local PostgreSQL and execute `postman/CampusEquipmentLending-Lab03.postman_collection.json`.
