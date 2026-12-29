# PawLedger

PawLedger is a veterinary clinic API. Pet owners register animals, book appointments, and read invoices. Veterinarians confirm visits and write medical records. Administrators manage clinics, staff, billing, and reports.

The domain uses joined-table inheritance: `Animal` is the parent, and `Dog`, `Cat`, and `ExoticPet` add the attributes that are specific to each kind of patient.

## Requirements map

| Requirement | Where it lives |
| --- | --- |
| At least eight tables and one inheritance hierarchy | Flyway migration `V1__init.sql` (14 tables). `Animal` uses `JOINED` inheritance. |
| Users with email, password, profile image, and personal details | `User`, registration, profile update, and `PUT /api/v1/users/me/profile-image`. |
| REST, validation, and consistent errors | Controllers under `/api/v1` and `GlobalExceptionHandler`. |
| JWT authentication and three roles | `ADMIN`, `VETERINARIAN`, and `PET_OWNER`. |
| Filtering, sorting, and aggregations | Appointment, animal, and invoice searches. Revenue, veterinarian load, and animal census reports. |
| Two third-party APIs used by the domain | Dog CEO and Cat Facts validate breeds. Open-Meteo classifies weather risk on a booking. |
| Runnable project and this README | `compose.yaml`, `.env.example`, and this file. |
| Postman collection | `postman/PawLedger.postman_collection.json`. |

## Stack

- Java 25
- Spring Boot 3.5
- Spring Security with stateless JWT
- PostgreSQL 16
- Flyway
- JUnit 5, Mockito, ArchUnit, and Testcontainers

## Roles

| Role | Access |
| --- | --- |
| `PET_OWNER` | Own profile, own animals, own appointments, own medical records, and own invoices. |
| `VETERINARIAN` | Own appointments, clinic schedule, and medical records for assigned visits. A license and specialization are required. |
| `ADMIN` | Users, clinics, invoices, reports, and every clinical record. |

Self-registration always creates a pet owner. An administrator creates veterinarians and other administrators. Authorization reloads roles from the database on every request, so a disabled account or a role change takes effect before the access token expires. Refresh tokens are stored only as a SHA-256 digest and are rotated on use. A revoked refresh token revokes the other active tokens for that user.

## Run

```bash
cp .env.example .env
# Edit JWT_SECRET so it contains at least 32 characters.
docker compose --env-file .env up -d
set -a && source .env && set +a
mvn spring-boot:run
```

The Compose database is published on host port `5433`, because a local PostgreSQL often already occupies `5432`. `localhost:5432` then reaches that local server, which does not have the `pawledger` role.

The API listens on `http://localhost:8080`. Health is `GET /actuator/health`.

With `BOOTSTRAP_ADMIN_ENABLED=true`, the first start creates the administrator from the bootstrap variables. The password is never written to the log.

Profile images are stored under `PROFILE_IMAGE_DIR`. The directory is created on startup. Allowed types are JPEG, PNG, and WebP, checked against the file signature.

## Environment

Secrets and deployment values come from the environment. Limits, external URLs, token lifetimes, pagination, billing amounts, and weather thresholds are in `src/main/resources/application.yml` and can be overridden with the variables documented in `.env.example`.

Required to start:

- `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD`
- `JWT_SECRET` (at least 32 bytes)

PostgreSQL for Compose:

- `POSTGRES_IMAGE`, `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD`, `POSTGRES_PORT`

Optional bootstrap administrator:

- `BOOTSTRAP_ADMIN_ENABLED`
- `BOOTSTRAP_ADMIN_EMAIL`
- `BOOTSTRAP_ADMIN_PASSWORD`
- `BOOTSTRAP_ADMIN_FIRST_NAME`
- `BOOTSTRAP_ADMIN_LAST_NAME`
- `BOOTSTRAP_ADMIN_PHONE`

Passwords need 12 to 72 characters, including upper case, lower case, and a digit. Phone numbers use the international form, for example `+351910000000`.

## Third-party APIs

- Dog CEO (`https://dog.ceo`) supplies the dog breed catalog. A dog cannot be saved unless the breed exists in that catalog.
- Cat Facts (`https://catfact.ninja`) does the same for cats. The catalog is read page by page.
- Open-Meteo (`https://api.open-meteo.com`) supplies the hourly forecast for the clinic. Heat, cold, and precipitation thresholds are configuration. If the forecast cannot be loaded, the appointment is still booked and the risk is stored as `UNAVAILABLE`.

Catalogs are cached for the configured number of minutes.

## Main routes

| Method | Path | Who |
| --- | --- | --- |
| POST | `/api/v1/auth/register` | Public. Creates a pet owner. |
| POST | `/api/v1/auth/login` | Public. |
| POST | `/api/v1/auth/refresh` | Public. Rotates the refresh token. |
| POST | `/api/v1/auth/logout` | Public. Revokes the refresh token. |
| GET, PATCH | `/api/v1/users/me` | Authenticated. |
| PUT | `/api/v1/users/me/password` | Authenticated. |
| PUT, GET | `/api/v1/users/me/profile-image` | Authenticated. |
| GET, POST | `/api/v1/users` | Administrator. |
| GET | `/api/v1/users/{id}` | Self or administrator. |
| PUT | `/api/v1/users/{id}/roles` | Administrator. |
| PATCH | `/api/v1/users/{id}/enabled` | Administrator. |
| GET | `/api/v1/breeds/dogs` and `/api/v1/breeds/cats` | Authenticated. |
| POST, GET | `/api/v1/animals/dogs`, `/cats`, `/exotics` | Owner or administrator creates. Veterinarians can read. |
| GET, PATCH, DELETE | `/api/v1/animals/{id}` | Owner or administrator changes. Delete is rejected when appointments exist. |
| POST, GET | `/api/v1/clinics` | Administrator creates. Any authenticated user lists. |
| GET | `/api/v1/clinics/{id}/weather?at=` | Authenticated. |
| POST, GET | `/api/v1/appointments` | Owner books for an own animal. Listing requires `from` and `to`. |
| GET | `/api/v1/appointments/schedule` | Administrator or veterinarian. |
| PATCH | `/api/v1/appointments/{id}/status` | Staff confirms or completes. The owner can cancel. |
| POST, GET | `/api/v1/medical-records` | Assigned veterinarian or administrator writes. Creating the record completes the appointment. |
| POST, GET, PATCH | `/api/v1/invoices` | Administrator issues and changes status. The owner can read. |
| GET | `/api/v1/reports/revenue` | Administrator. Sum by status. |
| GET | `/api/v1/reports/appointments-by-veterinarian` | Administrator. Count by veterinarian. |
| GET | `/api/v1/reports/animals-by-type` | Administrator. Native count by discriminator. |

List endpoints accept `page`, `size`, `sort`, and `direction`. Sort fields are allow-listed in configuration. Appointment booking uses serializable isolation so two overlapping slots for the same veterinarian cannot both succeed.

Errors use one JSON shape: `timestamp`, `status`, `code`, `message`, and `fields`. Messages come from `messages.properties` and do not echo rejected values.

## Logging

Logs contain event names, numeric identifiers, status codes, counts, and durations. They do not contain passwords, tokens, emails, clinical summaries, file bytes, or request bodies. Hibernate SQL logging is off so bound parameters are not printed.

## Tests

```bash
mvn test
```

`ApplicationFlowTest` starts PostgreSQL with Testcontainers when Docker is available. Without Docker, point it at an empty database:

```bash
export PAWLEDGER_TEST_JDBC_URL=jdbc:postgresql://127.0.0.1:5432/pawledger_it
export PAWLEDGER_TEST_DB_USER=postgres
export PAWLEDGER_TEST_DB_PASSWORD=postgres
mvn test
```

ArchUnit checks that the `com.pawledger` packages do not form a cycle. The external breed and weather calls are mocked in the flow test and covered with fixture payloads in the unit tests.

## Postman

Import `postman/PawLedger.postman_collection.json` and `postman/PawLedger.local.postman_environment.json`. Run the requests in folder order. The login requests save the access and refresh tokens into collection variables.
