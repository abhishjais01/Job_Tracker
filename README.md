# Job Application Tracker

Track job applications against companies, through a pipeline the server enforces.

- **Backend** — Java 17 · Spring Boot 3.4 · Spring Data JPA · Bean Validation · H2
- **Frontend** — React 19 · TypeScript · Vite · Tailwind CSS
- No external database server, no configuration, no environment variables — clone and run.

---

## Domain

| Entity | Fields |
| --- | --- |
| **Company** *(parent)* | `name`, `role`, `location` |
| **Application** *(child)* | `status`, `appliedDate`, `notes`, company reference |

A company holds many applications. Deleting a company that still has applications
is refused unless the deletion is explicitly cascaded.

### The status pipeline

Every application moves through a fixed pipeline, and the server is the only
authority on it:

```
   APPLIED ─────▶ INTERVIEW ─────▶ OFFER      (final)
                            └────▶ REJECTED   (final)
```

- A new application is **always** created as `APPLIED`. The create payload has no
  `status` field and the entity constructor takes none, so an application cannot
  be opened at a later stage.
- `OFFER` and `REJECTED` are **final** — nothing follows them.
- Any other move — skipping a stage, moving out of a final stage, or "changing"
  to the stage already held — is rejected with **409** and a message naming the
  stages that would have been valid.
- Every application response carries `nextStates`, the stages reachable from
  where it is now, so a client can offer only valid actions.

> **A note on `REJECTED`.** The brief's diagram is read strictly, so a rejection
> is reachable only from `INTERVIEW`, not directly from `APPLIED`. In real-world
> tracking you would usually allow both. The entire rule set is a single map in
> [`ApplicationStatus`](backend/src/main/java/com/npst/jobtracker/application/ApplicationStatus.java),
> so relaxing it is a one-entry change and affects nothing else.

---

## Running it

**Prerequisites:** JDK 17+ and Maven 3.9+ (`java -version`, `mvn -v`).

```bash
cd backend
mvn spring-boot:run
```

The API starts on **http://localhost:8080**. No database server is needed — H2
writes to `backend/data/jobtracker.mv.db`, which is git-ignored. Stop and restart
and your data is still there; delete the `data/` folder to start clean.

**The web UI** — in a second terminal:

```bash
cd frontend
npm install
npm run dev
```

Open **http://localhost:5173**. The dev server proxies `/api` to port 8080, so
the browser sees a single origin and CORS never comes into play. The backend
must be running.

**Browse the data** at http://localhost:8080/h2-console

| Field | Value |
| --- | --- |
| JDBC URL | `jdbc:h2:file:./data/jobtracker` |
| User | `sa` |
| Password | *(empty)* |

---

## API

Base path `/api`. All bodies are JSON.

### Companies

| Method | Path | Notes |
| --- | --- | --- |
| `POST` | `/api/companies` | 201 + `Location` header |
| `GET` | `/api/companies` | Paginated. `?page=` `?size=` `?sort=` — newest first by default |
| `GET` | `/api/companies/{id}` | |
| `PUT` | `/api/companies/{id}` | Full replace |
| `DELETE` | `/api/companies/{id}` | 409 if it still has applications; `?cascade=true` deletes them too |

### Applications

| Method | Path | Notes |
| --- | --- | --- |
| `POST` | `/api/companies/{id}/applications` | Always created as `APPLIED` |
| `GET` | `/api/companies/{id}/applications` | **The parent → child listing.** Paginated, `?status=` filters by stage |
| `GET` | `/api/applications/{id}` | |
| `PUT` | `/api/applications/{id}` | Edits `appliedDate` and `notes` only — never the stage |
| `PATCH` | `/api/applications/{id}/status` | **The only way to change stage.** Body: `{"status":"INTERVIEW"}` |
| `DELETE` | `/api/applications/{id}` | 204 |

### Pagination

Paginated responses share one shape:

```json
{
  "content": [ ... ],
  "page": 0,
  "size": 10,
  "totalElements": 12,
  "totalPages": 2,
  "last": false
}
```

`?page=` is zero-based. `?size=` defaults to **10** and is capped at **100**.
`?sort=field,asc|desc` accepts any field on the entity; an unknown field is a
400, not a 500.

### Validation

| Field | Rule |
| --- | --- |
| `name`, `role`, `location` | Required, non-blank, ≤ 120 characters. Surrounding whitespace is trimmed before validation, so `"   "` is rejected as blank |
| Company uniqueness | `(name, role, location)` must be unique, compared case-insensitively |
| `appliedDate` | Required, and cannot be in the future |
| `notes` | Optional, ≤ 1000 characters. Blank notes are stored as `null` rather than `""` |
| `status` (on PATCH) | Required, and must be one of the four known stages |

---

## Error handling

Every failure returns the same shape, so a client can branch on `status` and
`error` without parsing prose:

```json
{
  "timestamp": "2026-08-19T20:44:27.6441964",
  "status": 409,
  "error": "INVALID_STATUS_TRANSITION",
  "message": "Cannot change status from APPLIED to OFFER; allowed next: [INTERVIEW]",
  "path": "/api/applications/1/status"
}
```

Validation failures add a `fieldErrors` array naming each rejected field.

| Status | `error` | When |
| --- | --- | --- |
| **400** | `VALIDATION_FAILED` | A field broke a validation rule; `fieldErrors` lists each one |
| **400** | `MALFORMED_REQUEST` | Unparseable body, wrong parameter type, unknown enum value, or unknown sort field |
| **404** | `NOT_FOUND` | No company or application with that id |
| **409** | `CONFLICT` | Duplicate company, or deleting a company that still has applications |
| **409** | `INVALID_STATUS_TRANSITION` | The pipeline does not allow that stage change |
| **500** | `INTERNAL_ERROR` | Anything unanticipated |

The three categories the brief asks to be distinguishable map directly:
**bad input → 400**, **not found → 404**, **server error → 500**, with **409**
separating "your request is fine but the data's current state disagrees".

A 500 response carries a generated reference id that also appears in the server
log, so an incident can be traced without a stack trace ever leaving the process.
All of this lives in one class —
[`GlobalExceptionHandler`](backend/src/main/java/com/npst/jobtracker/common/GlobalExceptionHandler.java);
controllers and services only throw.

---

## Trying it out

With the app running, this walks the whole feature set including the pipeline:

```bash
# Create a company
curl -i -X POST localhost:8080/api/companies -H 'Content-Type: application/json' \
  -d '{"name":"Acme","role":"Backend Engineer","location":"Bengaluru"}'

# Validation: blank fields are rejected with a message per field
curl -X POST localhost:8080/api/companies -H 'Content-Type: application/json' \
  -d '{"name":"","role":"","location":""}'                      # 400 + fieldErrors

# Duplicate, compared case-insensitively
curl -X POST localhost:8080/api/companies -H 'Content-Type: application/json' \
  -d '{"name":"ACME","role":"backend engineer","location":"BENGALURU"}'   # 409

# Create an application — note it opens at APPLIED even though OFFER was sent
curl -X POST localhost:8080/api/companies/1/applications -H 'Content-Type: application/json' \
  -d '{"appliedDate":"2026-08-10","notes":"referred","status":"OFFER"}'

# The parent -> child listing, paginated and filterable
curl 'localhost:8080/api/companies/1/applications?page=0&size=5&status=APPLIED'
curl localhost:8080/api/companies/9999/applications             # 404, not an empty list

# The pipeline: skipping a stage is refused
curl -X PATCH localhost:8080/api/applications/1/status \
  -H 'Content-Type: application/json' -d '{"status":"OFFER"}'   # 409, allowed next: [INTERVIEW]

# Walking it properly
curl -X PATCH localhost:8080/api/applications/1/status \
  -H 'Content-Type: application/json' -d '{"status":"INTERVIEW"}'   # 200
curl -X PATCH localhost:8080/api/applications/1/status \
  -H 'Content-Type: application/json' -d '{"status":"OFFER"}'       # 200, nextStates []

# OFFER is final
curl -X PATCH localhost:8080/api/applications/1/status \
  -H 'Content-Type: application/json' -d '{"status":"REJECTED"}'    # 409, final stage

# Deleting a company that still has applications
curl -X DELETE localhost:8080/api/companies/1                   # 409
curl -X DELETE 'localhost:8080/api/companies/1?cascade=true'    # 204
```

---

## Project structure

```
backend/src/main/java/com/npst/jobtracker/
├── JobTrackerApplication.java
├── company/                       # parent entity and everything about it
│   ├── Company.java
│   ├── CompanyRepository.java
│   ├── CompanyService.java        # all company business rules
│   ├── CompanyController.java
│   └── dto/                       # CompanyRequest, CompanyResponse
├── application/                   # child entity
│   ├── Application.java
│   ├── ApplicationStatus.java     # the pipeline rules, in one map
│   ├── InvalidStatusTransitionException.java
│   ├── ApplicationRepository.java
│   ├── ApplicationService.java
│   ├── ApplicationController.java           # /api/applications/{id}
│   ├── CompanyApplicationController.java    # /api/companies/{id}/applications
│   └── dto/                       # ApplicationRequest, ApplicationResponse, StatusChangeRequest
└── common/                        # shared, domain-agnostic
    ├── Auditable.java             # createdAt / updatedAt
    ├── ApiError.java
    ├── GlobalExceptionHandler.java
    ├── PageResponse.java
    ├── ResourceNotFoundException.java
    ├── ConflictException.java
    └── WebConfig.java
```

Packages are organised **by feature** rather than by layer, so everything about
companies sits together and the boundary between the two entities is visible in
the directory listing.

```
frontend/src/
├── types.ts               # mirrors the backend DTOs
├── api/
│   ├── client.ts          # fetch wrapper; turns the error envelope into ApiError
│   └── resources.ts       # one function per endpoint
├── hooks/useAsync.ts      # loading / data / error for one request
├── components/
│   ├── ui.tsx             # badge, button, modal, pagination, empty and error states
│   ├── StatusPipeline.tsx # progress track and the transition buttons
│   ├── CompanyForm.tsx
│   └── ApplicationForm.tsx
└── pages/
    ├── CompaniesPage.tsx
    └── CompanyDetailPage.tsx
```

No state-management or data-fetching library: the app has two screens, and
`useAsync` is a few lines that do what they need. Every component reads from the
API through `resources.ts`, so no component builds a URL itself.

---

## Design notes

**The pipeline rule lives in exactly one place.** `ApplicationStatus` holds a
single map of stage → reachable stages. `canTransitionTo`, `isTerminal` and
`nextStates` all read from it, and a final stage is simply one mapped to an empty
set — there is no separate flag to keep in sync.

**The rule is enforced by the entity, not the service.** `Application.changeStatus`
performs the check, and `status` is private with that method as its only writer.
No code path — service, controller, or anything added later — can reach an
illegal stage.

**Illegal states are made unrepresentable where possible.** `ApplicationRequest`
has no `status` field at all, so "create an application already at OFFER" is not
a request that can be expressed, let alone one that has to be validated away.

**Entities never leave the service layer.** Controllers speak DTOs
(`record` types), so the JSON contract is independent of the persistence model.

**No Lombok.** Constructors, getters and factory methods are written out. Slightly
more code, but nothing in the class is generated at build time.

**No `@OneToMany` on `Company`.** The child list is always read through
`ApplicationRepository` with paging, so mapping a collection would only invite
accidental full-collection loads.

**Duplicate detection is explicit in the service**, backed by a database unique
constraint. The service check produces a readable message and is testable without
a database; the constraint remains as the race-condition backstop.

**`PageResponse` instead of Spring's `Page`.** Spring's `Page` serialises
framework internals and its JSON shape is not guaranteed across versions, so
paginated endpoints return a small wrapper with only the fields a client needs.

**An unknown parent is a 404, not an empty list.** Listing applications for a
company that does not exist fails loudly, so a mistyped id is never mistaken for
a company that simply has no applications yet.

**Updates use `saveAndFlush`.** `@LastModifiedDate` is applied on flush; a plain
dirty check would flush *after* the response was built and return a stale
`updatedAt`.

**The UI never decides what is legal.** The transition buttons are rendered
straight from `nextStates` on the response, so an application in a final stage
simply has no buttons. The client is a convenience; the server remains the
authority, and a refusal is surfaced rather than swallowed.

**Validation messages are placed back on their fields.** The `fieldErrors` array
is matched to inputs by name, so a rejected form shows the problem next to the
field that caused it rather than as one lump of text.

### A trade-off worth naming

Hibernate derives the schema at startup (`ddl-auto: update`). That is the right
call for a self-contained project that has to run with zero setup, but it is not
what you would ship: a real deployment wants versioned migrations so schema
changes are reviewable and reversible. The project ran on Flyway earlier and
moved to H2 for portability.

---

## Tests

```bash
cd backend
mvn test
```

56 unit tests, no Spring context and no database — they run in about two
seconds. Repositories are mocked, so every assertion is about a decision the
code makes rather than about the framework.

| Suite | Covers |
| --- | --- |
| `ApplicationStatusTest` | The pipeline, exhaustively: all 16 ordered stage pairs, plus `nextStates` and `isTerminal` |
| `ApplicationTest` | The entity invariant — that an illegal move throws and leaves the stage unchanged |
| `ApplicationServiceTest` | Create opens at `APPLIED`, unknown parent is a not-found, filtered vs. unfiltered listing, and that a refused stage change persists nothing |
| `CompanyServiceTest` | Duplicate detection, the delete guard, and cascade ordering |

The expected transitions are written out in `ApplicationStatusTest` rather than
read from `ApplicationStatus`, so the test constrains the production map instead
of restating it. Widening `APPLIED` to reach `OFFER` fails five tests across
three classes.

---

## Not yet implemented

- Authentication on write operations.
- Automated tests for the frontend.
