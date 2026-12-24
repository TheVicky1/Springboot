# Volunteer Shift Hub (Lab 02)

A Spring Boot REST API for managing a directory of community **organizer profiles** (`OrganizerProfile`) and the **volunteer shifts** (`VolunteerShift`) they list, backed by a persistent relational database and DTO-based APIs.

---

## Setup & Database Instructions

### Prerequisites
- **Java:** JDK 21+ (verified on Java 26.0.1)
- **Maven:** Included via the Maven Wrapper (`mvnw` / `mvnw.cmd`)

### Database Configuration
By default, the application connects to a **file-backed H2 relational database** (`./data/volunteershifthub`) configured in `src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:h2:file:./data/volunteershifthub;DB_CLOSE_ON_EXIT=TRUE;AUTO_RECONNECT=TRUE
spring.datasource.driver-class-name=org.h2.Driver
spring.datasource.username=sa
spring.datasource.password=
spring.jpa.hibernate.ddl-auto=update
```

- Records are persisted to disk in `./data/` and **survive application restarts**.
- The PostgreSQL driver (`org.postgresql:postgresql`) is also included in `pom.xml` if you wish to point `spring.datasource.url` to a PostgreSQL instance.
- Tests use an isolated in-memory H2 database configured in `src/test/resources/application.properties`.

### Running the Application & Tests
```bash
# Run all automated tests
./mvnw.cmd test        # Windows PowerShell / CMD
./mvnw test            # macOS / Linux

# Start the application (http://localhost:8080)
./mvnw.cmd spring-boot:run
```

---

## Architecture & DTO Decisions

- **Base Package:** `edu.sst.volunteershifthub` (`VolunteerShiftHubApplication`)
- **Layer Isolation:** Entities (`OrganizerProfile`, `VolunteerShift`) remain strictly inside the persistence and service layers. Controllers only accept request DTOs and return response DTOs.
- **Separate DTOs per Operation:**
  - `OrganizerProfile`: `OrganizerProfileCreateRequest`, `OrganizerProfileReplaceRequest`, `OrganizerProfilePatchRequest`, `OrganizerProfileResponse`
  - `VolunteerShift`: `VolunteerShiftCreateRequest`, `VolunteerShiftReplaceRequest`, `VolunteerShiftPatchRequest`, `VolunteerShiftResponse`
- **`PUT` vs. `PATCH` & Explicit `null` Handling:**
  - `PUT` (`ReplaceRequest`) requires the **full editable state** (`@NotBlank` / `@NotEmpty` / `@NotNull`) and replaces all editable fields while preserving the generated `id`.
  - `PATCH` (`PatchRequest`) allows partial updates. **Explicit `null` or omitted fields are ignored and preserve the existing stored values.** Non-null fields are validated (e.g., blank strings, invalid emails, or empty tag lists return `400 Bad Request`).
- **Tag Search:** Custom JPQL queries (`findDistinctByTag`) use bound parameters (`LOWER(t) = LOWER(:tag)`) to match **complete tags case-insensitively** and return each matching record once (`DISTINCT`).
- **Owner Lookups:** `VolunteerShiftService.findByOwnerId` verifies that the `OrganizerProfile` exists before querying `VolunteerShiftRepository.findByOwner_Id`, returning `404 Not Found` for unknown owners and `200 OK` (`[]` if empty) for existing owners.

---

## API Endpoints & Examples

A ready-to-import Postman collection is included at [`postman/VolunteerShiftHub.postman_collection.json`](postman/VolunteerShiftHub.postman_collection.json).

### Organizer Profiles (`/api/profiles`)

| Method | Endpoint | Description | Status Codes |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/profiles` | Create an organizer profile | `201`, `400`, `409` |
| `GET` | `/api/profiles` | List all organizer profiles | `200` |
| `GET` | `/api/profiles/{id}` | Get organizer profile by ID | `200`, `404` |
| `PUT` | `/api/profiles/{id}` | Replace full editable profile state | `200`, `400`, `404`, `409` |
| `PATCH` | `/api/profiles/{id}` | Partially update profile fields | `200`, `400`, `404`, `409` |
| `GET` | `/api/profiles/search?tag=...` | Search profiles by exact tag (case-insensitive) | `200`, `400` |

#### Example: Create Sample Organizer Profile
```bash
curl -X POST http://localhost:8080/api/profiles \
  -H "Content-Type: application/json" \
  -d '{
    "name": "River Cleanup Collective",
    "email": "river-team@example.test",
    "mission": "Organizes riverside cleanups",
    "causes": ["environment"]
  }'
```

### Volunteer Shifts (`/api/listings`)

| Method | Endpoint | Description | Status Codes |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/listings` | Create a shift listing for an existing owner | `201`, `400`, `404` |
| `GET` | `/api/listings` | List all shift listings | `200` |
| `GET` | `/api/listings/{id}` | Get shift listing by ID | `200`, `404` |
| `PUT` | `/api/listings/{id}` | Replace full editable shift state | `200`, `400`, `404` |
| `PATCH` | `/api/listings/{id}` | Partially update shift fields | `200`, `400`, `404` |
| `GET` | `/api/listings/search?tag=...` | Search shifts by exact tag (case-insensitive) | `200`, `400` |
| `GET` | `/api/listings/by-owner/{ownerId}` | List shifts owned by an organizer | `200`, `404` |

#### Example: Create Sample Volunteer Shift
```bash
curl -X POST http://localhost:8080/api/listings \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Riverside sorting shift",
    "description": "Saturday 09:00 at the east entrance",
    "tags": ["cleanup"],
    "ownerId": 1
  }'
```

---

## Verification Results

### Automated Integration Tests (`./mvnw.cmd test`)
- **Result:** `Tests run: 4, Failures: 0, Errors: 0, Skipped: 0` (`BUILD SUCCESS`)
- Verified:
  - Sample walkthrough (*River Cleanup Collective* + *Riverside sorting shift*), mixed-case complete-tag search (`EnViRoNmEnT`, `ClEaNuP`), partial-tag non-match (`env` → `[]`), and owner lookup (`/api/listings/by-owner/{ownerId}`).
  - `PUT` full replacement and `PATCH` partial updates (including explicit `null` preservation).
  - Error responses: `400` invalid input, `404` missing profile/listing/unknown owner, `409` duplicate contact email (case-insensitive).

### Live Restart Persistence Check
- Started packaged JAR (`target/volunteershifthub-0.0.1-SNAPSHOT.jar`), created the sample `OrganizerProfile` (`id=1`) and `VolunteerShift` (`id=1`), stopped the JVM, restarted the JAR, and queried `GET /api/profiles` and `GET /api/listings`.
- Both records were returned intact with all DTO fields after restart.
