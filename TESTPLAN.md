# Kakum Lodge API: Test Strategy and Test Plan

| | |
|---|---|
| **Project** | API Testing Fundamentals (SE07 / Evalu8) |
| **System under test** | Kakum Lodge Cabins API, base path `/api/v1` |
| **API version** | 1.2.0: the release of this API, from `info.version` in its description |
| **OpenAPI Specification version** | 3.1.0: the format the description is written in, from its `openapi` field |
| **Plan status** | Revision 4, approved on 2026-12-23. Since revision 3, DEF-05, section 18.5 and the evidence notes were added. On 2026-12-24 the status of the work and of the defects was updated: sections 3, 14.1, 15, 17, 19 and 20.2, and AC-10 |
| **Date** | 2026-12-23 |

## 1. Project overview

Kakum Lodge rents out cabins. Its front desk uses an existing Spring Boot API to manage cabins and bookings.
This plan describes an independent, black-box test suite for that API. The API is the system under test and is not
changed by this work.

The front desk relies on two guarantees:

1. **Retry safety:** repeating a booking request must not create a second booking.
2. **Conflict prevention:** a booking that overlaps another booking of the same cabin must be rejected.

The API version and the OpenAPI Specification version are independent. A new API release changes the first; only a change of
description format changes the second.

**Evidence.** Every scenario's expected result was confirmed by sending requests to an isolated copy of the API on
2026-12-23. Section 20 records what is verified, unverified and undecided. Section 21 lists the requests and responses
behind each scenario ID.

## 2. Testing objectives

1. Prove the two guarantees over real HTTP, including under concurrent requests.
2. Verify every public endpoint for success, invalid input and missing resources.
3. Verify the response contract: status, headers, body, field types and error structure.
4. Verify the resulting state through follow-up requests, not only the status code.
5. Report defects clearly without weakening tests to make them pass.
6. Produce repeatable results in any order, in parallel, locally and in CI.

## 3. Scope

- All 12 operations under `/api/v1` (section 5).
- Business rules visible over HTTP: overlap, idempotency, capacity, stay length, pricing and history.
- Validation and protocol errors: `400`, `404`, `405`, `406`, `409` and `415`.
- The OpenAPI description at `/v3/api-docs`.
- Supporting deliverables, built in phases 3 and 9 to 11: Allure reports, a Postman collection, a containerised test
  environment and CI workflows. Section 18 gives their acceptance criteria.

## 4. Out of scope

| Item | Reason |
|---|---|
| Changes to the API, its configuration, schema or existing tests | The API is the system under test |
| Unit tests of the API's classes | Covered by the API's own suite |
| Direct database assertions | The suite is black-box; state is checked through the API |
| Authentication and authorisation | The API has none (section 14) |
| Load, soak and penetration testing | Not a goal of this project |
| Swagger UI rendering | Third-party page; only the OpenAPI JSON is tested |
| Rejection of past dates | The API deliberately accepts them |

## 5. API endpoint inventory

| Method | Path | Purpose | Success | Documented errors | Planned coverage |
|---|---|---|---|---|---|
| GET | `/api/v1/cabins` | List cabins | 200 | none | CAB-01 |
| GET | `/api/v1/cabins/{id}` | Get a cabin | 200 | 400, 404 | CAB-02 to CAB-04 |
| GET | `/api/v1/cabins/available` | Find free cabins with a price quote | 200 | 400 | AVL-01 to AVL-05 |
| POST | `/api/v1/cabins` | Add a cabin | 201 | 400 | CAB-05 to CAB-07 |
| PUT | `/api/v1/cabins/{id}` | Replace a cabin | 200 | 400, 404, 409 | CAB-08 to CAB-11 |
| DELETE | `/api/v1/cabins/{id}` | Remove a cabin | 204 | 400, 404, 409 | CAB-12 to CAB-14 |
| GET | `/api/v1/bookings` | List active bookings, optional `cabinId` | 200 | 400 | BKG-01 to BKG-04 |
| GET | `/api/v1/bookings/{id}` | Get an active booking | 200 | 400, 404 | BKG-05, BKG-06 |
| POST | `/api/v1/bookings` | Create a booking, optional `Idempotency-Key` | 201 | 400, 404, 409 | BKG-07 to BKG-13, IDM, CON |
| PUT | `/api/v1/bookings/{id}` | Replace a booking | 200 | 400, 404, 409 | BKG-14 to BKG-18, CON-09, CON-10 |
| DELETE | `/api/v1/bookings/{id}` | Cancel a booking | 204 | 400, 404, 409 | BKG-19 to BKG-21 |
| GET | `/api/v1/bookings/{id}/history` | List changes to a booking | 200 | 400, 404 | HIS-01 to HIS-04 |

The documented `409` for a lost database lock race cannot be triggered reliably over HTTP. It is **unverified** and no test
targets it.

## 6. Test environment requirements

| Requirement | Detail |
|---|---|
| Java | JDK 21, with `JAVA_HOME` pointing to it |
| API | The unmodified API, started from its built jar |
| Database | A dedicated PostgreSQL 18 database, used only by this suite |
| Ports | Configurable, so the suite never targets a development instance by accident |
| Docker | Engine running, for the containerised environment |

**Database isolation is mandatory.** The API's default database, `kakum_lodge`, holds development data, and
`kakum_lodge_test` is wiped by the API's own tests. This suite uses neither. The API is directed to the dedicated
database with environment variables at start-up, so no project file changes:

| Variable | Purpose |
|---|---|
| `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` | Dedicated database |
| `SERVER_PORT` | Port for the instance under test |
| `LODGE_SEED_MODE=none` | Start without demo data |
| `LODGE_IDEMPOTENCY_TTL` | Short key lifetime, for the expiry test only (IDM-12) |

The API has no health endpoint. Readiness is a `200` from `/v3/api-docs`.

## 7. Tools and framework versions

All versions are pinned. Version ranges and `LATEST` are not used. The set below was run together on JDK 21 on
2026-12-23, in a temporary probe outside this repository, against an isolated copy of the API.

| Tool | Pinned version | Role |
|---|---|---|
| Java | 21 | Language |
| Maven | 3.10.1, through the test repository's own wrapper | Build |
| Maven Wrapper plugin | 3.3.4, `only-script` type | Generates the wrapper files |
| JUnit 5 (`junit-bom`, `junit-jupiter`) | 5.14.5 | Test framework |
| REST Assured | 6.0.1 | HTTP client and response checks |
| Allure Java (`allure-bom`, `allure-jupiter`, `allure-rest-assured`) | 2.35.6 | Test results for reporting |
| Allure Maven plugin | 2.18.0 | Runs the report generator |
| Allure report generator (`reportVersion`) | 2.36.0 | Builds the HTML report. Pinned explicitly, because the plugin otherwise chooses it |
| AssertJ | 3.27.7 | Assertions on collections and values |
| networknt json-schema-validator | 3.0.9 | JSON Schema 2020-12 validation, as OpenAPI 3.1 requires |
| Maven Surefire plugin | 3.7.0 | Test execution |
| Maven Compiler plugin | 3.16.0 | Compilation |
| PostgreSQL | 18 | Dedicated test database |

**Compatibility constraints**

- **JUnit 5 requires Allure 2.x here.** Allure 3.2.0 is built against JUnit 6.1.0, so it is not used. Allure 2.35.6 is
  built against JUnit 5.
- **The Allure artifact is `allure-jupiter`.** `allure-junit5` is its old name and only redirects to it.
- **All JUnit artifacts must resolve to 5.14.5** (platform 1.14.5). Importing `junit-bom` ensures this.

| Compatibility check | Result |
|---|---|
| Compile and run parameterised tests with the parallel and random-order settings enabled | Passed; real parallel load is covered by AC-07 |
| Send Java records with dates and decimals; read money as decimals | Passed |
| Validate a response against the API's live OpenAPI 3.1 schema | Valid accepted, invalid rejected |
| Write Allure results with request and response attachments, and generate the report | Passed |
| A failing test in the gate | Build fails |
| A tag filter that matches no tests | Build fails |
| Generate the HTML report after a failed test | Report created and shows the failure; the test command's exit code is still 1 |
| Generate a wrapper with the wrapper plugin, then run it | `mvnw`, `mvnw.cmd` and the properties file created; it runs Maven 3.10.1 |

REST Assured 6.3.0 and 7.0.1 exist but were not tested with this set. An upgrade is a deliberate change that repeats these
checks.

## 8. Test architecture

A separate Maven project in its own directory and Git repository (section 19). It has no dependency on the API's code and
knows only its HTTP contract.

```
kakum-lodge-api-tests/
├── .github/workflows/                       workflow that runs the required tests
├── .mvn/wrapper/maven-wrapper.properties    pins Maven 3.10.1
├── docker/run-tests.sh                      runs the tests in the container and saves the reports
├── postman/                                 collection and environment
├── src/test/
│   ├── java/com/kakum/lodge/apitests/
│   │   ├── config/      environment settings
│   │   ├── client/      CabinClient, BookingClient, request and response specifications
│   │   ├── model/       the suite's own request and response records
│   │   ├── data/        test data factories and cleanup
│   │   ├── contract/    OpenAPI schema validation
│   │   ├── report/      Allure steps, attachments and masking
│   │   └── tests/       cabins, bookings, idempotency, conflicts, contract, protocol
│   └── resources/       default settings, Allure settings
├── Dockerfile           image that runs the tests
├── compose.yaml         starts the database, the API and the tests
├── .gitattributes       keeps mvnw with LF line endings
├── .gitignore
├── mvnw                 wrapper for Linux, macOS and CI
├── mvnw.cmd             wrapper for Windows
├── pom.xml
├── README.md
└── TESTPLAN.md
```

**Maven Wrapper.** The test repository contains its own wrapper, so it builds without an installed Maven and without any
file from the API repository.

- The three wrapper files are committed: `mvnw`, `mvnw.cmd` and `.mvn/wrapper/maven-wrapper.properties`.
- They are generated inside the test repository with the wrapper plugin, not copied from the API repository.
- `distributionUrl` points to the Maven 3.10.1 binary on Maven Central. The `only-script` type needs no wrapper JAR.
- `mvnw` is committed as executable, so that Linux CI can run it.
- Every documented command, container and workflow uses the wrapper, never a global `mvn`.

| Element | Responsibility | Must not |
|---|---|---|
| JUnit | Lifecycle, parameterised cases, tags, parallel execution | Control test order |
| REST Assured | Send requests, read responses | Contain business expectations |
| Request specification | Base URL, JSON content type, Allure filter; one definition | Hold per-test data |
| Response specifications | Shared checks: JSON success, `ApiError` structure | Assert scenario-specific values |
| Configuration | Base URL from a system property, then an environment variable, then a default | Hold credentials |
| Data factories | Build valid requests; tests override only what matters | Send requests |
| API clients | One method per operation, returning the raw response | Assert, retry or hide failures |
| Tests | State the scenario and its expected result | Build URLs or JSON by hand, except malformed bodies |

**Kept simple on purpose:** no dependency injection, no base-class hierarchy, no generic client and no custom test
runner. Records replace a code-generation library.

**Tags:** `smoke`, `cabins`, `bookings`, `history`, `availability`, `idempotency`, `conflict`, `concurrency`,
`contract`, `protocol`, `known-defect`, `short-ttl`.

## 9. Test data strategy

| Rule | How |
|---|---|
| No reliance on seeded records | Run with `LODGE_SEED_MODE=none`. Never use a fixed ID as an existing record |
| Own data | Each test creates its own cabin, then its bookings in that cabin |
| No shared mutable records | A cabin belongs to one test. Overlap is checked per cabin, so tests cannot conflict with each other |
| Unique keys | A new random UUID per scenario, because idempotency keys are global |
| Unknown IDs | A cabin or booking created and then deleted by the same test |
| Fixed dates | Constant dates with an explicit year, listed below |
| Order independence | No test reads data made by another |

**Dates.** Every date is a written constant in ISO format (`YYYY-MM-DD`). Tests never calculate a date from today's date, the
clock or the time zone, so a run gives the same result on any day.

| Name | Check-in | Check-out | Nights | Used by |
|---|---|---|---|---|
| Standard stay | 2030-06-10 | 2030-06-15 | 5 | Every booking scenario, unless its row gives other dates |
| Other stay in the same cabin | 2030-06-20 | 2030-06-22 | 2 | IDM-02, CON-09 |
| Longest allowed stay | 2030-01-01 | 2031-01-01 | 365 | BKG-12 |
| One night too long | 2032-01-01 | 2033-01-01 | 366 (2032 is a leap year) | BKG-12 |

The same dates can be reused in every test, because each test has its own cabin. The API accepts past dates (confirmed live
with a 2001 stay), so these constants keep working after 2030. If the API ever starts to reject past dates, only these
constants need to change. IDM-12 waits for a key to expire; that depends on elapsed time, not on the calendar date.

**Cleanup.** Each test registers what it creates. After the test, passed or failed, its bookings are cancelled and then
its cabins are deleted. A cabin can be deleted once its bookings are cancelled. A cleanup failure is reported but does
not hide the test's own result. If the response to a booking was lost, cleanup finds the booking through the test's cabin.

**What cleanup cannot remove.** Booking history and idempotency keys have no delete endpoint. They are harmless to other
tests, and are removed by starting each full run with an empty database.

**Parallel execution.** Because every test owns its cabin, test classes can run in parallel. Tests that list all cabins or
bookings check that their own records are present; they never assert a total count. Concurrency tests run separately so that
their timing is not disturbed.

**Random order.** Classes and tests run in random order. Every run prints its seed, and the same seed gives the same order.

## 10. Test scenarios and expected results

Each error scenario also checks the `ApiError` structure (section 13). **P1** is critical, **P2** important,
**P3** supporting. Scenarios marked **‡** were confirmed live, but the API's documentation does not promise the result
(section 20).

**One fault per request.** Each negative request is valid except for one fault, so no result depends on the order in which
the API checks things. The exceptions are the empty-body scenarios, because the API documents that every missing field is
reported. Where a scenario lists several faults, each is a separate request.

**What is asserted.** Tests check the status, the `ApiError` structure and, where a single field is at fault, that
`fields` contains its name. They do not check message wording, the order of `fields`, or that no other field is listed.

### 10.1 Cabins

| ID | Scenario | Expected result | Priority |
|---|---|---|---|
| CAB-01 | List cabins | 200; includes the test's cabin, with IDs in ascending order | P1 |
| CAB-02 | Get an existing cabin | 200; all fields equal the created values | P1 |
| CAB-03 | Get an unknown cabin | 404 | P1 |
| CAB-04 | Get a cabin with a non-numeric ID | 400; `fields.id` present | P2 |
| CAB-05 | Create a valid cabin | 201; `Location` ends with the new ID and returns the cabin | P1 |
| CAB-06 | Create with an empty body `{}` | 400; `fields` names `name`, `sleeps` and `nightlyRate` | P1 |
| CAB-07 | Create with one invalid value: blank name, 101-character name, `sleeps` 0, rate negative, rate with 3 decimals | 400; `fields` names the invalid field | P2 |
| CAB-08 | Update a cabin | 200; a later GET shows the new values | P1 |
| CAB-09 | Update an unknown cabin | 404 | P2 |
| CAB-10 | Update with one invalid value | 400; a later GET shows the old values | P2 |
| CAB-11 | Lower `sleeps` below a booked party | 409; cabin unchanged | P2 |
| CAB-12 | Delete a cabin without bookings | 204 with no body; a later GET is 404 | P1 |
| CAB-13 | Delete an unknown or already deleted cabin | 404 | P2 |
| CAB-14 | Delete a cabin with an active booking | 409; cabin and booking still exist | P1 |

### 10.2 Availability

| ID | Scenario | Expected result | Priority |
|---|---|---|---|
| AVL-01 | Search 2030-06-10 to 2030-06-15 when the test's cabin is free | 200; cabin listed with the correct `nights` and `totalPrice` | P2 |
| AVL-02 | With the standard stay booked, search 2030-06-14 to 2030-06-16, and 2030-06-15 to 2030-06-16 | 200; cabin not listed for the first, listed for the second | P1 |
| AVL-03 | Search the standard dates for one guest more than the cabin sleeps, and for exactly as many | 200; cabin not listed for the first, listed for the second | P2 |
| AVL-04 | Send only `checkOut=2030-01-02`, and only `checkIn=2030-01-02` | 400; `fields` names the omitted parameter | P2 |
| AVL-05 | Reversed dates (2030-06-15 to 2030-06-10), and `guests` 0 | 400; `fields` names `checkOut` or `guests` | P2 |

### 10.3 Bookings

| ID | Scenario | Expected result | Priority |
|---|---|---|---|
| BKG-01 | List bookings | 200; includes the test's booking | P1 |
| BKG-02 | Filter by `cabinId` | 200; only that cabin's bookings | P1 |
| BKG-03 | Filter by an unknown cabin ‡ | 200; empty array | P2 |
| BKG-04 | Filter by a non-numeric `cabinId` | 400; `fields.cabinId` present | P2 |
| BKG-05 | Get an existing booking | 200; all fields equal the created values | P1 |
| BKG-06 | Get an unknown booking | 404 | P1 |
| BKG-07 | Create a valid booking | 201; `Location` returns it; `nights` and `totalPrice` = nights × rate | P1 |
| BKG-08 | Create with an empty body `{}` | 400; `fields` names all six fields | P1 |
| BKG-09 | Create with one invalid value: `guests` 0, or phone containing letters | 400; `fields` names the invalid field | P2 |
| BKG-10 | Create for an unknown cabin | 404; nothing created | P1 |
| BKG-11 | Create with more guests than the cabin sleeps | 400; `fields.guests` present; nothing created | P1 |
| BKG-12 | Stay of 365 nights (2030-01-01 to 2031-01-01), and of 366 nights (2032-01-01 to 2033-01-01) | 201, and 400 | P2 |
| BKG-13 | Malformed JSON, and an impossible check-in date (2030-02-30 to 2030-03-04) | 400; nothing created | P2 |
| BKG-14 | Change guest details after the cabin's rate changed | 200; `totalPrice` unchanged | P2 |
| BKG-15 | Shorten the stay to 2030-06-10 to 2030-06-14 after the cabin's rate changed | 200; re-priced at the current rate | P2 |
| BKG-16 | Move a booking to another cabin | 200; listed under the new cabin only | P2 |
| BKG-17 | Update an unknown booking with a valid body, and move an existing booking to an unknown cabin | 404; the existing booking is unchanged | P1 |
| BKG-18 | Update with an empty body, and with too many guests | 400; booking unchanged | P2 |
| BKG-19 | Cancel a booking | 204 with no body; a later GET is 404; not listed | P1 |
| BKG-20 | Cancel an unknown or already cancelled booking | 404 | P2 |
| BKG-21 | Rebook the dates of a cancelled booking | 201 | P1 |

### 10.4 History

| ID | Scenario | Expected result | Priority |
|---|---|---|---|
| HIS-01 | Create, update, then cancel a booking | 200; `CREATED`, `UPDATED`, `CANCELLED` in that order, with increasing `eventId` | P1 |
| HIS-02 | Check the snapshots | `before` is null for `CREATED`; `after` is null for `CANCELLED`; values match each change | P2 |
| HIS-03 | Check the phone number | Masked except the last four characters; the booking itself shows it in full | P2 |
| HIS-04 | History of a booking that never existed | 404 | P2 |

### 10.5 Protocol

| ID | Scenario | Expected result | Priority |
|---|---|---|---|
| PRT-01 | Unsupported method, such as PATCH on a booking | 405; `Allow` includes GET, PUT and DELETE, in any order | P2 |
| PRT-02 | `Accept: application/xml` | 406 | P3 |
| PRT-03 | `Content-Type: text/plain` on a create | 415 | P2 |
| PRT-04 | Unknown path, such as `/api/v1/unknown` | 404 | P3 |

`405`, `406`, `415` and the `404` for unknown paths are promised in the API's README but missing from its OpenAPI description
(section 14).

## 11. Retry-safety tests

> **Retry-safety proof: IDM-01.** Repeating the same booking request with the same idempotency key creates only one
> booking.

| ID | Scenario | Expected result | Priority |
|---|---|---|---|
| **IDM-01** | Send the same request twice with the same key | Both 201; the second has `Idempotent-Replayed: true` and the first does not; body and `Location` are equal; **the cabin has exactly one booking**; its history has one `CREATED` event | P1 |
| IDM-02 | Same key, different body (2030-06-20 to 2030-06-22) | 409; the original booking is unchanged; no second booking | P1 |
| IDM-03 | Same body, different key | 409 from the overlap rule; one booking | P1 |
| IDM-04 | Same body twice without a key | 201, then 409; one booking; no `Idempotent-Replayed` header | P1 |
| IDM-05 | A rejected request, then a corrected one with the same key | 400, then 201 without a replay header; one booking | P1 |
| IDM-06 | Same key and values, different JSON field order and spacing ‡ | 201 replay | P2 |
| IDM-07 | Replay after the booking was updated to end on 2030-06-16 | 201 replay with the original body; the updated booking is unchanged | P2 |
| IDM-08 | Replay after the booking was cancelled ‡ | 201 replay; the booking stays cancelled, so its `Location` returns 404 | P2 |
| IDM-09 | Blank key, and a 256-character key | 400; `fields.Idempotency-Key` present; nothing created | P2 |
| IDM-10 | 255-character key, sent twice | 201, then a 201 replay | P3 |
| **IDM-11** | 12 simultaneous identical requests with one key, 20 rounds | All 201 with the same ID; exactly one without the replay header; one booking per round | P1 |
| IDM-12 | Cancel the booking, wait for its key to expire, then repeat the request (needs an instance with a short key lifetime) | 201 without a replay header; a new booking with a new ID | P3 |

IDM-01 procedure:

1. Create a cabin. Confirm that it has no bookings.
2. Send `POST /api/v1/bookings` with a new UUID key. Expect 201.
3. Send exactly the same request with the same key. Expect 201 and `Idempotent-Replayed: true`.
4. Compare both bodies and both `Location` headers.
5. Send `GET /api/v1/bookings?cabinId={id}`. Expect exactly one booking, with the ID from step 2.

## 12. Conflict-prevention tests

> **Conflict-prevention proof: CON-02.** An overlapping booking for the same cabin is rejected and does not alter the
> existing booking.

A stay includes the check-in night and excludes the check-out day. The existing stay is
**2030-06-10 to 2030-06-15**. CON-08 and CON-11 start with an empty cabin instead. After every rejection, the test confirms that the cabin still has exactly the original booking, with every field unchanged.

| ID | Scenario | Requested stay | Expected result | Priority |
|---|---|---|---|---|
| CON-01 | Identical dates | 2030-06-10 to 2030-06-15 | 409 | P1 |
| **CON-02** | Partial overlap at the start, and at the end | 2030-06-08 to 2030-06-11, and 2030-06-14 to 2030-06-16 | **409; original booking unchanged** | P1 |
| CON-03 | Encloses the existing stay | 2030-06-08 to 2030-06-17 | 409 | P1 |
| CON-04 | Inside the existing stay | 2030-06-11 to 2030-06-13 | 409 | P1 |
| CON-05 | Ends on the existing check-in day | 2030-06-08 to 2030-06-10 | 201; both bookings exist | P1 |
| CON-06 | Starts on the existing check-out day | 2030-06-15 to 2030-06-17 | 201; both bookings exist | P1 |
| CON-07 | Same dates, different cabin | 2030-06-10 to 2030-06-15 | 201; one booking in each cabin | P1 |
| CON-08 | Same-day, and reversed dates | 2030-06-10 to 2030-06-10, and 2030-06-15 to 2030-06-10 | 400; `fields.checkOut` present; nothing created | P1 |
| CON-09 | Move another booking (2030-06-20 to 2030-06-22) into the stay | 2030-06-12 to 2030-06-14 | 409; both bookings unchanged; no history event added | P1 |
| CON-10 | Extend a booking over its own dates | 2030-06-10 to 2030-06-16 | 200; no conflict with itself | P2 |
| **CON-11** | 12 simultaneous overlapping requests, 20 rounds | Check-in 2030-06-10, 2030-06-11 or 2030-06-12; check-out 2030-06-15 | Exactly one 201 and eleven 409 per round; one booking stored | P1 |

Passing concurrency tests are strong evidence, not proof that every possible timing is safe.

## 13. Contract validation strategy

Two layers are used, because the OpenAPI description alone is not strict enough.

**Layer 1: OpenAPI schema validation.** Responses are validated against the schemas served at `/v3/api-docs`. The
description follows OpenAPI Specification 3.1.0, whose schemas follow JSON Schema 2020-12, so the validator must support that version.

**Layer 2: explicit assertions.** No response schema declares required fields: an empty object `{}` passes the published
booking schema. The suite therefore checks these itself:

| Item | Check |
|---|---|
| Status | Exact code for every scenario |
| Content type | `application/json` for every response with a body; 204 has no body |
| `Location` | Present on 201; ends with the new ID; a GET on it returns the created resource |
| Required fields | Every field listed below is present. Extra fields are allowed, so a compatible addition does not break the suite |
| Types | IDs and counts are integers; dates are `YYYY-MM-DD`; timestamps are ISO-8601 in UTC |
| Money | Compared as decimal numbers, never as floating-point values |
| Values | Equal to the request, with calculated `nights` and `totalPrice` |

| Response | Required fields |
|---|---|
| Cabin | `id`, `name`, `sleeps`, `nightlyRate` |
| Booking | `id`, `cabinId`, `checkIn`, `checkOut`, `guests`, `guestName`, `phone`, `nights`, `totalPrice` |
| Availability | `cabinId`, `name`, `sleeps`, `nights`, `totalPrice` |
| History event | `eventId`, `bookingId`, `type`, `occurredAt`, `before`, `after` |
| Error | `timestamp`, `status`, `error`, `message`, `fields` |

**Errors.** `status` must equal the HTTP status. `timestamp` must be a valid UTC timestamp. `error` and `message` must be
non-empty text, but their wording is not checked, because it is not a documented guarantee. `fields` must be an object.

| ID | Contract scenario | Expected result | Priority |
|---|---|---|---|
| CTR-01 | Fetch `/v3/api-docs` | 200; all 12 operations and their documented statuses are present. The API and OpenAPI version numbers are recorded in the report, not asserted | P1 |
| CTR-02 | Validate cabin, booking and availability responses | Match the schema and the required fields | P1 |
| CTR-03 | Validate documented error responses (400, 404, 409) | Match `ApiError` and the required fields | P1 |
| CTR-04 | Validate undocumented error responses (405, 406, 415) | Same `ApiError` structure | P2 |
| CTR-05 | Check history events with explicit assertions | All required fields present, with correct types and nulls. The published schema requires no fields (GAP-01) | P2 |

## 14. Defects and risks

### 14.1 Fixed defects

**All five defects are fixed** in the API since 2026-12-24 (commit `9e5fb42` on its `main` branch). There are no known defects
at the moment. The table describes the API before the fix.

These contradicted the API's own documentation. The actual results were confirmed live. The expected `400` for DEF-01,
DEF-02 and DEF-05 is **derived**: the API documents `400` for an invalid body and does not document `500`, and its schema
declares the DEF-05 fields as integers. DEF-05 was first recorded as OBS-01; the repository owner classified it as a defect
on 2026-12-23.

| ID | Severity | Defect | Actual | Expected |
|---|---|---|---|---|
| DEF-01 | Medium | A null character (`\u0000`) in `guestName` or a cabin `name` | 500 | 400; nothing created |
| DEF-02 | Medium | A date beyond the database's range, such as `+6000000-01-01` to `+6000000-01-02` | Booking returns 500, while availability quotes a price | 400; nothing created |
| DEF-03 | Medium | The `Idempotency-Key` description says keys are kept in memory and lost on restart | Keys are stored in the database and shared between instances | Correct description |
| DEF-04 | Medium | The history schema requires `before` and `after` to be both null and a booking | Every real history response fails validation | Schema allows null or a booking |
| DEF-05 | Medium | A decimal in an integer field is silently cut to a whole number | `guests` 1.9 books 1 guest; `cabinId` 2.7 books cabin 2; cabin `sleeps` 1.9 becomes 1 | 400; nothing created |

DEF-03 is a documentation defect. It is recorded here and has no automated test.

**How known defects are tested**

The tests of DEF-01, DEF-02, DEF-04 and DEF-05 followed these rules until the fix and are now in the required suite. The rules
apply again if a new defect is confirmed.

1. Each defect that can be tested gets a test that asserts the **correct** result. The test fails while the defect exists.
2. These tests carry the `known-defect` tag and are **not part of the required suite**. They have their own command,
   `-Pknown-defects`, and their own CI workflow. The workflow was removed with the last defect, because a run without tests
   fails.
3. That workflow is allowed to be red. Its failure is shown as a failure and is never converted to a pass, a skip or a
   warning.
4. No test may be disabled, skipped by an assumption, retried until it passes, or written to expect the wrong result.
5. A test may carry the tag only if its defect is listed above and the repository owner has agreed. A new failure in the
   required suite is therefore a build failure, not a new known defect.
6. The tag covers only the defective check. Related behaviour stays in the required suite: CTR-05 still checks history.
7. When a defect is fixed, its test passes. The tag is then removed, and the test becomes part of the required suite.

### 14.2 Behaviour that needs a decision

The API accepts input that its schema does not describe. It is not yet agreed whether these are defects. Until then they
are recorded, not asserted.

| ID | Behaviour |
|---|---|
| OBS-02 | `guests` is accepted as text; dates are accepted as a date-time, an array or a number |
| OBS-03 | Unknown request fields are ignored |

### 14.3 Contract gaps

| ID | Gap | Handling |
|---|---|---|
| GAP-01 | Response schemas declare no required fields | Explicit assertions (section 13) |
| GAP-02 | 405, 406, 415 and 500 are missing from the OpenAPI description; the README describes them | 405, 406 and 415 are tested; 500 is never an expected result |

### 14.4 Accepted behaviour and risks

| Item | Handling |
|---|---|
| No authentication; guest names and phone numbers are readable by any caller | Reported risk. Tests use invented personal data only |
| Past dates, duplicate cabin names and one-digit phone numbers are accepted | Not tested as errors |
| A retry without a key returns 409, so the client cannot tell its own booking from another guest's | Reported risk; behaviour covered by IDM-04 |
| Running against the wrong database | Dedicated database and an explicit base URL |
| Concurrency tests are sensitive to machine load | Run separately; failures are investigated, never retried away |

## 15. Test execution strategy

| Suite | Contents | Required to pass | When |
|---|---|---|---|
| Smoke | CAB-01, CAB-02, CAB-05, BKG-01, BKG-05, BKG-07, IDM-01, CON-02 | **Yes** | First, to fail fast |
| Regression | Every test except `concurrency`, `known-defect` and `short-ttl` | **Yes** | Every change |
| Concurrency | IDM-11 and CON-11, one at a time | **Yes** | Every change, after regression |
| Known defects | None at the moment | No; reported separately | Every change while there are any, in its own workflow |
| Short key lifetime | IDM-12, against a second instance | No; P3 | On request |

- **The regression suite is defined by exclusion.** A new test, or one with a missing tag, is included automatically and
  cannot escape the gate by accident.
- **A run that finds no tests fails**, so a mistyped tag cannot produce a false pass.
- Surefire's `testFailureIgnore` and `rerunFailingTestsCount` are not used.
- Order for a full run: empty database, start the API, wait for readiness, run the tests, produce the report, remove the
  environment.
- The report is produced even when tests fail. The test exit code is saved first and returned last, so reporting and
  cleanup cannot change it.
- If the API is unreachable, the run fails with one clear message.

## 16. Reporting strategy

- **Allure** is the main report. Tests are grouped by feature and carry their scenario ID and priority.
- Requests and responses are attached, so a failure can be understood without running it again.
- Known defects show their `DEF` ID and have a separate report, so they cannot be confused with regressions.
- **An HTML report is generated after every run, including failed ones.** Failed runs need it most.
- **Each suite has its own results directory and report.** Smoke tests also run in regression, and Allure can treat a second
  result for the same test as a retry. Separate directories stop a later pass from hiding an earlier failure.
- The report is for reading. The test exit code, never the report, decides whether a run passed.
- The HTML report is one file, which opens with a double-click.
- **Surefire XML** is kept for CI.
- Every P1 scenario must be traceable from this plan to a test and its result.

## 17. CI/CD strategy

A GitHub Actions workflow runs this strategy. It runs on GitHub since 2026-12-24.

**Required workflow.** This is the merge gate.

1. Set up JDK 21 and the Maven cache.
2. Start PostgreSQL and the unmodified API in containers, with an empty database.
3. Wait for readiness. Fail if the API does not start.
4. Run smoke, regression and concurrency. **Any failed test, or a suite with no tests, fails the workflow.**
5. Generate the Allure HTML report, even after a failure.
6. Publish three artifacts, even after a failure: the HTML report, the raw Allure results and the Surefire reports.
7. Remove the environment, even after a failure.

The test steps never use `continue-on-error`, `|| true` or any other way of hiding an exit code. Steps 5 to 7 are separate
steps set to run always. A successful report or cleanup cannot turn a failed test step into a pass. If the report itself
cannot be produced, the workflow also fails, because the evidence is missing.

**Known-defects workflow.** It existed while the API had known defects (section 14.1). It used the same environment, ran only the
`known-defect` tag and was not a required check, so it was visibly red without blocking or weakening the gate.

No credentials are stored in the repository. The container database needs no password, because only
the API container can reach it.

## 18. Acceptance criteria

### 18.1 Automated suite

The suite is accepted when all of these are true:

| ID | Criterion |
|---|---|
| AC-01 | Each of the 12 operations has at least one success test, and an error test for every operation that documents errors |
| AC-02 | Every P1 and P2 scenario in sections 10 to 13 is automated, belongs to a required suite and passes |
| AC-03 | **Retry safety:** IDM-01 passes, and IDM-11 creates exactly one booking in each of 20 rounds |
| AC-04 | **Conflict prevention:** CON-01 to CON-11 pass, and CON-11 stores exactly one booking in each of 20 rounds |
| AC-05 | Every rejected write in sections 11 and 12 is followed by a check that stored data did not change |
| AC-06 | Every response with a body is checked for status, content type and required fields |
| AC-07 | Three consecutive full runs give the same result, in random order, with test classes in parallel |
| AC-08 | The suite passes against an empty database without seed data |
| AC-09 | After a run, no cabins or active bookings created by the suite remain |
| AC-10 | DEF-01, DEF-02, DEF-04 and DEF-05 have tests that assert the correct result, run outside the required suite and are visibly red while the defects exist, and join the required suite once they are fixed |
| AC-11 | The suite has no dependency on the API's code, and the API project is unchanged |
| AC-12 | One documented command runs the required suites, and the Allure report is generated |
| AC-13 | A deliberately broken test in each required suite makes CI fail. The broken test is then removed |
| AC-14 | No test in a required suite is disabled, skipped or retried |
| AC-15 | No test calculates a date from the current date |
| AC-16 | A fresh clone builds with its own wrapper (Maven 3.10.1), with no global Maven and no file from the API repository |

### 18.2 Reporting in CI

| ID | Criterion |
|---|---|
| CI-01 | The Allure HTML report is generated after a passing run and after a failing run |
| CI-02 | The HTML report and the raw Allure results are published as artifacts in both cases |
| CI-03 | With a deliberately broken test, the workflow fails **and** its report is published and shows that failure |
| CI-04 | No test step hides its exit code, and no report or cleanup step changes the result |

### 18.3 Postman collection

The collection is for demonstration and exploration. It does not replace the automated suite.

| ID | Criterion |
|---|---|
| PM-01 | One collection (format v2.1) and one environment are committed under `postman/` |
| PM-02 | All 12 operations have at least one request, grouped into Cabins, Availability, Bookings, History, Retry safety and Conflicts |
| PM-03 | Requests use a `baseUrl` variable. IDs and keys are saved from earlier responses, never typed in |
| PM-04 | Each request has a short description, a realistic example body where it needs one, and a saved example response |
| PM-05 | Each request checks its status, content type and main fields. Creation requests also check `Location` |
| PM-06 | Retry safety is shown: same request and key, `Idempotent-Replayed: true`, the same ID, and one stored booking |
| PM-07 | Conflict prevention is shown: 409 for an overlap, and the original booking unchanged |
| PM-08 | Error examples cover 400, 404 and 409 |
| PM-09 | The whole collection passes in order in an isolated environment that starts empty, passes again without a reset, and removes the cabins and bookings it creates |
| PM-10 | It uses the fixed dates in section 9 and invented guest details |
| PM-11 | The files contain no passwords, tokens, personal data or private addresses. The environment holds only `baseUrl` for a local address and empty variables. This is checked before each commit |

### 18.4 Containerised test environment

| ID | Criterion |
|---|---|
| DK-01 | One Compose file starts PostgreSQL 18, the API and the test suite, with pinned image versions |
| DK-02 | The API runs from its unmodified jar. Only environment variables configure it, and the API commit or jar checksum is recorded |
| DK-03 | The database is used only by this environment, starts empty on every run (also after an interrupted one), and is not reachable from the host. The development database is never used |
| DK-04 | The tests start only after the database is ready and the API answers 200 on `/v3/api-docs` |
| DK-05 | The tests reach the API only over HTTP, on the container network |
| DK-06 | The command exits with 0 when all required tests pass |
| DK-07 | **The command exits with a non-zero code when a test fails.** This is proven with a deliberately broken test, which is then removed |
| DK-08 | The command also exits with a non-zero code when the API does not start or no tests are found |
| DK-09 | Allure results and the HTML report are available on the host after passing and failing runs |
| DK-10 | No credentials are committed. The database has no password; it is in memory and only the containers can reach it |
| DK-11 | The README documents the commands below for PowerShell and Bash |

**Commands**, run from the test repository:

```
docker compose down
docker compose run --build --rm tests
docker compose down
```

1. The first command removes anything left by an interrupted run. Without it, a second run could reuse the old database
   and would not start empty.
2. The second starts the database and the API, runs the required suites and returns the test container's exit code. Read the
   result here: `$LASTEXITCODE` in PowerShell, `$?` in Bash.
3. The third removes the environment. It is a separate command, so it cannot replace a result that was already read.

DK-01 to DK-11 were checked on 2026-12-24 with Docker 29.9.3 and Compose 5.7.0 on Windows. Linux is not checked yet.

### 18.5 Criteria by capability

Each capability is accepted when its criterion holds and all the listed scenarios pass.

| Capability | Measurable criterion | Scenarios |
|---|---|---|
| **Cabins** | | |
| List | 200; contains every cabin the test created, in ascending ID order | CAB-01 |
| Retrieve | 200; every field equals the created value | CAB-02 |
| Unknown ID | 404 for GET, PUT and DELETE | CAB-03, CAB-09, CAB-13 |
| Create | 201; `Location` returns the new cabin | CAB-05 |
| Update | 200; a later GET returns the new values | CAB-08 |
| Delete | 204; a later GET returns 404. With an active booking: 409, and nothing is removed | CAB-12, CAB-14 |
| Invalid requests | 400 naming the invalid field, or 409 for a capacity below a booked party; stored data unchanged | CAB-04, CAB-06, CAB-07, CAB-10, CAB-11 |
| Availability search | Lists exactly those of the test's cabins that are free and large enough, with the correct price | AVL-01 to AVL-05 |
| **Bookings** | | |
| List | 200; contains the booking the test created | BKG-01 |
| Filter by cabin | 200; only that cabin's bookings; empty when there are none | BKG-02 to BKG-04 |
| Retrieve | 200; every field equals the created value | BKG-05 |
| Create | 201; `Location` returns the booking; `totalPrice` = nights × rate | BKG-07, BKG-12 |
| Update | 200; price kept or recalculated as documented; a moved booking appears only under its new cabin | BKG-14 to BKG-16 |
| Cancel | 204; a later GET returns 404; its dates can be booked again | BKG-19, BKG-21 |
| History | Every change is listed in order, with correct before and after values and a masked phone number | HIS-01 to HIS-03 |
| Invalid and missing resources | 400 or 404 as documented; nothing created or changed | BKG-06, BKG-08 to BKG-11, BKG-13, BKG-17, BKG-18, BKG-20, HIS-04 |
| **Retry safety** | | |
| Exact retry | Marked as a replay; same body and `Location`; exactly one booking | IDM-01 |
| Same key, different body | 409; the original is the only booking | IDM-02 |
| Different key, or no key | 409 from the overlap rule; exactly one booking | IDM-03, IDM-04 |
| Failed, then corrected | 400, then 201 with the same key; exactly one booking | IDM-05 |
| Concurrent retries | Exactly one booking in each of 20 rounds of 12 requests | IDM-11 |
| Key rules and replay details | As described for each scenario | IDM-06 to IDM-10, IDM-12 |
| **Conflict prevention** | | |
| Identical, partial, enclosing and inside | 409; the original is the only booking, with every field unchanged | CON-01 to CON-04 |
| Back-to-back | 201 on both sides; both bookings stored | CON-05, CON-06 |
| Different cabin, same dates | 201; one booking in each cabin | CON-07 |
| Invalid date ranges | 400; nothing created | CON-08 |
| Update into a conflict | 409; both bookings unchanged | CON-09 |
| Update over its own dates | 200 | CON-10 |
| Concurrent overlaps | Exactly one booking in each of 20 rounds of 12 requests | CON-11 |
| **Contract and protocol** | Statuses, headers, required fields, types and error structure as in section 13 | CTR-01 to CTR-05, PRT-01 to PRT-04 |

IDM-12 has priority P3 and runs on request, so it does not block acceptance.

## 19. Git repository arrangement

**Approved on 2026-12-23.** The test project gets its own Git repository, in a folder next to the API project:

```
Desktop/
├── kakum-lodge - api-test/     existing API copy, own repository, unchanged
└── kakum-lodge-api-tests/      new test project, own repository
```

| Topic | Arrangement |
|---|---|
| Why separate | The API's history and build stay untouched, and the suite cannot depend on its classes |
| Nesting | Neither repository is inside the other. No submodules |
| This plan | `TESTPLAN.md` becomes the first commit of the test repository, before any tests. The uncommitted copy in the API folder is then removed, so that only one plan exists |
| Commit message | `docs(test): add API testing strategy and test plan` |
| Git identity | The repository owner's existing identity, unchanged |
| Remote | None. Creating one and pushing are the owner's decisions |
| Version link | The test repository's README records the API commit it was tested against |
| Maven Wrapper | The test repository's own (section 8). Nothing is shared with the API repository |
| Ignored files | `target/`, `.allure/`, reports, local settings and credentials |

**Alternative considered:** a subfolder of the API repository. It is simpler for CI, but mixes test commits into the API's history and
makes "the API is unchanged" harder to show.

With separate repositories, CI needs the API's jar or read access to its code. It builds the
jar from the `main` branch of the public repository `david-karikari/kakum-lodge`. On 2026-12-24 its source code was identical;
later that day the defects in section 14.1 were fixed there.

## 20. Evidence register

### 20.1 Verified

The numbers below count **scenario IDs**, not test methods or requests. One scenario can contain several requests, and will
often become several automated tests. All 76 scenario IDs were run against an isolated copy of the API on 2026-12-23
and gave the expected result. Section 21 lists the evidence for each.

| Scenario IDs | Count | Basis |
|---|---|---|
| CAB-01 to CAB-14 | 14 | Live and documented |
| AVL-01 to AVL-05 | 5 | Live and documented |
| BKG-01, BKG-02, BKG-04 to BKG-21 | 20 | Live and documented |
| HIS-01 to HIS-04 | 4 | Live and documented |
| PRT-01 to PRT-04 | 4 | Live and documented in the README, not in the OpenAPI description |
| IDM-01 to IDM-05, IDM-07, IDM-09 to IDM-12 | 10 | Live and documented |
| CON-01 to CON-11 | 11 | Live and documented |
| CTR-01 to CTR-05 | 5 | Live; field lists from the OpenAPI description |
| BKG-03, IDM-06, IDM-08 (‡) | 3 | **Live only.** The documentation does not promise the exact result. If one changes, review it before calling it a defect |

**Repeated.** The whole set was run a second time later the same day, on new empty databases, with the same results.

**Established in Phase 0 or later.** Here, "Phase 0" means the assessment made for this testing project. It is not
`docs/EXISTING_SYSTEM_ASSESSMENT.md` in the API project, which describes an earlier version of the API. The Phase 0
report stated a live result for 23 of these IDs. The other 53 were first confirmed live while this plan was prepared. Section 21 marks each one.

The actual results of DEF-01, DEF-02, DEF-04 and DEF-05 were also confirmed live, and DEF-03 by comparing the description with
the API's behaviour.

### 20.2 Unverified

| Item | Why | Handling |
|---|---|---|
| `409` after a lost database lock race | Cannot be triggered reliably over HTTP | Not tested |
| `500` uses the `ApiError` structure for every internal error | Seen only for DEF-01 and DEF-02 | Not asserted |
| Docker environment on a Linux computer | Checked on Windows, in a Linux container with a Linux folder and another user ID, and on GitHub's Linux runner | DK-01 to DK-11 |
| Field types in history events | The live check covered field presence and nulls. The published schema could not confirm the types before DEF-04 was fixed | CTR-05 checks them explicitly |

**Verified since the plan was approved.** On 2026-12-24, against the API before the defects were fixed (`6cfc0ab`), each run
with a new, empty database.

| Item | Result | Criteria |
|---|---|---|
| Stability of the finished suite | Three consecutive Docker runs and one local Maven run, each in a different random order: 212 tests, all passed, exit code 0 | AC-07, AC-08 |
| Cleanup | No cabin or active booking left after any run | AC-09 |
| Known defects | 7 tests, all failed with the documented defect, exit code 1, outside the required run | AC-10 |
| Expired key | IDM-12 passed against an API with a 3-second key lifetime | IDM-12 |
| Separate results directory for each suite | `allure-results`, `allure-results-known-defects` and `allure-results-short-ttl`, each with its own report | Section 16 |
| Postman collection | Newman ran all 63 requests and 200 assertions without a failure, twice without a reset, and left no data | PM-01 to PM-11; import into the Postman application not repeated |

After the fix (`9e5fb42`), on the same day:

| Item | Result | Criteria |
|---|---|---|
| Fixed defects | The API returns the `400` expected for DEF-01, DEF-02 and DEF-05, and history matches its published schema (DEF-04) | Section 14.1 |
| Required suite | One Docker run: 219 tests, all passed, exit code 0 | AC-02 |
| Workflow on GitHub | The required tests passed. Passing runs, and failing runs of the earlier known-defects workflow, published all three artifacts | CI-01, CI-02 |

### 20.3 Undecided

| Item | Question | Recommendation |
|---|---|---|
| OBS-02 | Is accepting other JSON types a defect? | No; record as leniency |
| OBS-03 | Is ignoring unknown fields a defect? | No; common API behaviour |

No test asserts an undecided behaviour.

## 21. Supporting evidence

**How it was collected.** A script sent real HTTP requests to the API's own jar and compared each response with the expected
result in this plan. All 76 scenario IDs matched. The script was a one-off check and is not part of the project; this table is
its record.

| | |
|---|---|
| Date | 2026-12-23 |
| API source | Local commit `6cfc0ab`; its files are identical to those of the jar that was tested |
| Runtime | JDK 21, PostgreSQL 18.7 in a temporary instance |
| Settings | Empty database, `LODGE_SEED_MODE=none`. IDM-12 used a second instance with a 3-second key lifetime |
| Default data | Cabin that sleeps 4 at 100.00 per night; 2 guests |

**How to read it**

- Paths omit `/api/v1`. **Bold** is the observed status. `fields` lists the names in the error body.
- "stored" is the number of active bookings the API then listed for that cabin.
- Creating the test's own cabin is left out.
- **P0** means the result was stated as live-verified in the Phase 0 report. **New** means it was first confirmed later.

| ID | First verified | Requests and observed results |
|---|---|---|
| CAB-01 | New | GET /cabins → **200**. Both cabins created by the check listed; IDs ascending |
| CAB-02 | New | GET /cabins/{id} → **200** |
| CAB-03 | New | DELETE /cabins/{id} → **204**; GET /cabins/{id} → **404** |
| CAB-04 | New | GET /cabins/abc → **400** (fields: id) |
| CAB-05 | New | POST /cabins → **201**. `Location` returned the cabin |
| CAB-06 | New | POST /cabins → **400** (fields: name, nightlyRate, sleeps) |
| CAB-07 | New | POST /cabins → **400** (fields: name) ×2; POST /cabins → **400** (fields: sleeps); POST /cabins → **400** (fields: nightlyRate) ×2 |
| CAB-08 | New | PUT /cabins/{id} → **200**; GET /cabins/{id} → **200** |
| CAB-09 | New | DELETE /cabins/{id} → **204**; PUT /cabins/{id} → **404** |
| CAB-10 | New | PUT /cabins/{id} → **400** (fields: sleeps); GET /cabins/{id} → **200**. Cabin unchanged |
| CAB-11 | New | POST /bookings 2030-06-10→2030-06-15 → **201**; PUT /cabins/{id} → **409**; GET /cabins/{id} → **200**. Cabin unchanged |
| CAB-12 | New | DELETE /cabins/{id} → **204**; GET /cabins/{id} → **404** |
| CAB-13 | New | DELETE /cabins/{id} → **204**; DELETE /cabins/{id} → **404** |
| CAB-14 | New | POST /bookings 2030-06-10→2030-06-15 → **201**; DELETE /cabins/{id} → **409**; GET /cabins/{id} → **200**; GET /bookings/{id} → **200**. Both unchanged |
| AVL-01 | New | GET /cabins/available checkIn=2030-06-10 checkOut=2030-06-15 guests=2 → **200**. Cabin listed: 5 nights, total 500 |
| AVL-02 | New | POST /bookings 2030-06-10→2030-06-15 → **201**; GET /cabins/available checkIn=2030-06-14 checkOut=2030-06-16 → **200**; GET /cabins/available checkIn=2030-06-15 checkOut=2030-06-16 → **200**. Cabin absent, then listed |
| AVL-03 | New | GET /cabins/available checkIn=2030-06-10 checkOut=2030-06-15 guests=5 → **200**; GET /cabins/available checkIn=2030-06-10 checkOut=2030-06-15 guests=4 → **200**. Cabin absent, then listed |
| AVL-04 | New | GET /cabins/available checkOut=2030-01-02 → **400** (fields: checkIn); GET /cabins/available checkIn=2030-01-02 → **400** (fields: checkOut) |
| AVL-05 | New | GET /cabins/available checkIn=2030-06-15 checkOut=2030-06-10 → **400** (fields: checkOut); GET /cabins/available checkIn=2030-06-10 checkOut=2030-06-15 guests=0 → **400** (fields: guests) |
| BKG-01 | New | POST /bookings 2030-06-10→2030-06-15 → **201**; GET /bookings → **200** |
| BKG-02 | New | POST /bookings 2030-06-10→2030-06-15 → **201** ×2; GET /bookings?cabinId={id} → **200** (1 stored) |
| BKG-03 | New | DELETE /cabins/{id} → **204**; GET /bookings?cabinId={id} → **200** (0 stored) |
| BKG-04 | New | GET /bookings?cabinId=abc → **400** (fields: cabinId) |
| BKG-05 | New | POST /bookings 2030-06-10→2030-06-15 → **201**; GET /bookings/{id} → **200** |
| BKG-06 | New | POST /bookings 2030-06-10→2030-06-15 → **201**; DELETE /bookings/{id} → **204**; GET /bookings/{id} → **404** |
| BKG-07 | New | POST /bookings 2030-06-10→2030-06-15 → **201** (total 499.95). Rate 99.99 × 5 nights; `Location` returned the booking |
| BKG-08 | New | POST /bookings → **400** (fields: cabinId, checkIn, checkOut, guestName, guests, phone) |
| BKG-09 | New | POST /bookings 2030-06-10→2030-06-15 → **400** (fields: guests); POST /bookings 2030-06-10→2030-06-15 → **400** (fields: phone); GET /bookings?cabinId={id} → **200** (0 stored) |
| BKG-10 | New | DELETE /cabins/{id} → **204**; POST /bookings 2030-06-10→2030-06-15 → **404**; GET /bookings?cabinId={id} → **200** (0 stored) |
| BKG-11 | New | POST /bookings 2030-06-10→2030-06-15 → **400** (fields: guests); GET /bookings?cabinId={id} → **200** (0 stored) |
| BKG-12 | P0 | POST /bookings 2030-01-01→2031-01-01 → **201**; POST /bookings 2032-01-01→2033-01-01 → **400** (fields: checkOut) |
| BKG-13 | New | POST /bookings with malformed JSON → **400**; POST /bookings 2030-02-30→2030-03-04 → **400** (fields: checkIn); GET /bookings?cabinId={id} → **200** (0 stored) |
| BKG-14 | New | POST /bookings 2030-06-10→2030-06-15 → **201** (total 500); PUT /cabins/{id} → **200**; PUT /bookings/{id} 2030-06-10→2030-06-15 → **200** (total 500). Rate raised from 100 to 200; price kept |
| BKG-15 | New | POST /bookings 2030-06-10→2030-06-15 → **201** (total 500); PUT /cabins/{id} → **200**; PUT /bookings/{id} 2030-06-10→2030-06-14 → **200** (total 800). 4 nights at the new rate of 200 |
| BKG-16 | New | POST /bookings 2030-06-10→2030-06-15 → **201**; PUT /bookings/{id} 2030-06-10→2030-06-15 → **200**; GET /bookings?cabinId={id} → **200** (0 stored); GET /bookings?cabinId={id} → **200** (1 stored) |
| BKG-17 | New | POST /bookings 2030-06-10→2030-06-15 → **201**; DELETE /cabins/{id} → **204**; PUT /bookings/{id} 2030-06-10→2030-06-15 → **404**; GET /bookings/{id} → **200**; DELETE /bookings/{id} → **204**; PUT /bookings/{id} 2030-06-10→2030-06-15 → **404**. Booking unchanged after the first 404 |
| BKG-18 | New | POST /bookings 2030-06-10→2030-06-15 → **201**; PUT /bookings/{id} → **400** (fields: cabinId, checkIn, checkOut, guestName, guests, phone); PUT /bookings/{id} 2030-06-10→2030-06-15 → **400** (fields: guests); GET /bookings/{id} → **200**. Booking unchanged |
| BKG-19 | New | POST /bookings 2030-06-10→2030-06-15 → **201**; DELETE /bookings/{id} → **204**; GET /bookings/{id} → **404**; GET /bookings?cabinId={id} → **200** (0 stored) |
| BKG-20 | New | POST /bookings 2030-06-10→2030-06-15 → **201**; DELETE /bookings/{id} → **204**; DELETE /bookings/{id} → **404** |
| BKG-21 | New | POST /bookings 2030-06-10→2030-06-15 → **201**; DELETE /bookings/{id} → **204**; POST /bookings 2030-06-10→2030-06-15 → **201** |
| HIS-01 | New | POST /bookings 2030-06-10→2030-06-15 → **201**; PUT /bookings/{id} 2030-06-10→2030-06-15 → **200**; DELETE /bookings/{id} → **204**; GET /bookings/{id}/history → **200**. CREATED, UPDATED, CANCELLED with increasing `eventId` |
| HIS-02 | New | The history response from HIS-01 → `before` null for CREATED, `after` null for CANCELLED, guests 2 then 3 |
| HIS-03 | New | The history response from HIS-01 → phone `******4567`; the booking itself returned `0241234567` |
| HIS-04 | New | GET /bookings/999999999/history → **404** |
| PRT-01 | P0 | PATCH /bookings/{id} → **405**. `Allow`: GET, PUT, DELETE |
| PRT-02 | P0 | GET /cabins with `Accept: application/xml` → **406** |
| PRT-03 | P0 | POST /cabins with `Content-Type: text/plain` → **415** |
| PRT-04 | New | GET /unknown → **404** |
| IDM-01 | P0 | POST /bookings 2030-06-10→2030-06-15 → **201**; POST /bookings 2030-06-10→2030-06-15 → **201** (replayed); GET /bookings?cabinId={id} → **200** (1 stored); GET /bookings/{id}/history → **200**. Bodies and `Location` equal; one CREATED event |
| IDM-02 | P0 | POST /bookings 2030-06-10→2030-06-15 → **201**; POST /bookings 2030-06-20→2030-06-22 → **409**; GET /bookings?cabinId={id} → **200** (1 stored) |
| IDM-03 | P0 | POST /bookings 2030-06-10→2030-06-15 → **201**; POST /bookings 2030-06-10→2030-06-15 → **409**; GET /bookings?cabinId={id} → **200** (1 stored) |
| IDM-04 | P0 | POST /bookings 2030-06-10→2030-06-15 → **201**; POST /bookings 2030-06-10→2030-06-15 → **409**; GET /bookings?cabinId={id} → **200** (1 stored) |
| IDM-05 | P0 | POST /bookings 2030-06-10→2030-06-15 → **400** (fields: guests); POST /bookings 2030-06-10→2030-06-15 → **201**; GET /bookings?cabinId={id} → **200** (1 stored) |
| IDM-06 | New | POST /bookings 2030-06-10→2030-06-15 → **201**; POST /bookings with reordered, re-spaced JSON → **201** (replayed) |
| IDM-07 | New | POST /bookings 2030-06-10→2030-06-15 → **201** (total 500); PUT /bookings/{id} 2030-06-10→2030-06-16 → **200** (total 600); POST /bookings 2030-06-10→2030-06-15 → **201** (replayed; total 500); GET /bookings/{id} → **200** |
| IDM-08 | P0 | POST /bookings 2030-06-10→2030-06-15 → **201**; DELETE /bookings/{id} → **204**; POST /bookings 2030-06-10→2030-06-15 → **201** (replayed); GET /bookings/{id} → **404**; GET /bookings?cabinId={id} → **200** (0 stored) |
| IDM-09 | P0 | POST /bookings 2030-06-10→2030-06-15 → **400** (fields: Idempotency-Key) ×2, for a blank and a 256-character key; GET /bookings?cabinId={id} → **200** (0 stored) |
| IDM-10 | New | POST /bookings 2030-06-10→2030-06-15 → **201**; POST /bookings 2030-06-10→2030-06-15 → **201** (replayed) |
| IDM-11 | P0 | 20 rounds of 12 simultaneous POST /bookings with one key → **201** for all 240; per round, one ID, one response without the replay header, 1 stored |
| IDM-12 | New | POST /bookings 2030-06-10→2030-06-15 → **201**; POST /bookings 2030-06-10→2030-06-15 → **201** (replayed); DELETE /bookings/{id} → **204**; POST /bookings 2030-06-10→2030-06-15 → **201**. Key lifetime 3 seconds, 4 seconds waited; new ID |
| CON-01 | P0 | POST /bookings 2030-06-10→2030-06-15 → **201**; POST /bookings 2030-06-10→2030-06-15 → **409**; GET /bookings?cabinId={id} → **200** (1 stored) |
| CON-02 | P0 | POST /bookings 2030-06-10→2030-06-15 → **201**; POST /bookings 2030-06-08→2030-06-11 → **409**; GET /bookings?cabinId={id} → **200** (1 stored); POST /bookings 2030-06-10→2030-06-15 → **201**; POST /bookings 2030-06-14→2030-06-16 → **409**; GET /bookings?cabinId={id} → **200** (1 stored) |
| CON-03 | P0 | POST /bookings 2030-06-10→2030-06-15 → **201**; POST /bookings 2030-06-08→2030-06-17 → **409**; GET /bookings?cabinId={id} → **200** (1 stored) |
| CON-04 | P0 | POST /bookings 2030-06-10→2030-06-15 → **201**; POST /bookings 2030-06-11→2030-06-13 → **409**; GET /bookings?cabinId={id} → **200** (1 stored) |
| CON-05 | P0 | POST /bookings 2030-06-10→2030-06-15 → **201**; POST /bookings 2030-06-08→2030-06-10 → **201**; GET /bookings?cabinId={id} → **200** (2 stored) |
| CON-06 | P0 | POST /bookings 2030-06-10→2030-06-15 → **201**; POST /bookings 2030-06-15→2030-06-17 → **201**; GET /bookings?cabinId={id} → **200** (2 stored) |
| CON-07 | P0 | POST /bookings 2030-06-10→2030-06-15 → **201** ×2; GET /bookings?cabinId={id} → **200** (1 stored) ×2 |
| CON-08 | P0 | POST /bookings 2030-06-10→2030-06-10 → **400** (fields: checkOut); POST /bookings 2030-06-15→2030-06-10 → **400** (fields: checkOut); GET /bookings?cabinId={id} → **200** (0 stored) |
| CON-09 | P0 | POST /bookings 2030-06-10→2030-06-15 → **201**; POST /bookings 2030-06-20→2030-06-22 → **201**; PUT /bookings/{id} 2030-06-12→2030-06-14 → **409**; GET /bookings?cabinId={id} → **200** (2 stored); GET /bookings/{id}/history → **200**. History still has one event |
| CON-10 | New | POST /bookings 2030-06-10→2030-06-15 → **201**; PUT /bookings/{id} 2030-06-10→2030-06-16 → **200** |
| CON-11 | P0 | 20 rounds of 12 simultaneous overlapping POST /bookings → per round, one **201**, eleven **409**, 1 stored |
| CTR-01 | P0 | GET /v3/api-docs → **200**; 12 operations; documented statuses equal to the table in section 5 |
| CTR-02 | New | GET /cabins/available checkIn=2030-06-10 checkOut=2030-06-15 → **200**; POST /bookings 2030-06-10→2030-06-15 → **201**. Cabin, booking and availability responses pass the schema and have all required fields |
| CTR-03 | New | POST /bookings 2030-06-10→2030-06-15 → **201**; POST /cabins → **400** (fields: name, nightlyRate, sleeps); GET /bookings/{id} → **404**; POST /bookings 2030-06-10→2030-06-15 → **409**. All pass the `ApiError` schema and have all required fields |
| CTR-04 | New | PATCH /bookings/{id} → **405**; GET /cabins → **406**; POST /cabins → **415**. All pass the `ApiError` schema and have all required fields |
| CTR-05 | New | POST /bookings 2030-06-10→2030-06-15 → **201**; PUT /bookings/{id} 2030-06-10→2030-06-16 → **200**; DELETE /bookings/{id} → **204**; GET /bookings/{id}/history → **200**. 3 events, all six required fields present in each |

For IDM-01 and CON-09, the history check is new; the rest was established in Phase 0.

**Known defects, before the fix**

| ID | Requests and observed results |
|---|---|
| DEF-01 | POST /bookings with `\u0000` in `guestName` → **500**; POST /cabins and PUT /cabins/{id} with `\u0000` in `name` → **500** |
| DEF-02 | POST /bookings +6000000-01-01→+6000000-01-02 → **500**; GET /cabins/available for the same dates → **200** with prices |
| DEF-03 | A key saved by one API instance was replayed by another instance started later, although the description says keys are kept in memory |
| DEF-04 | Real CREATED, UPDATED and CANCELLED events checked against the published schema → all invalid |
| DEF-05 | POST /bookings with `guests` 1.9 → **201** with `guests` 1; POST /bookings with `cabinId` 2.7 → **201** in cabin 2; POST /cabins with `sleeps` 1.9 → **201** with `sleeps` 1 |

**Supporting facts used by the strategy**

| Fact | Observed |
|---|---|
| Past dates are accepted | POST /bookings 2001-01-01→2001-01-02 → **201** |
| Cleanup is possible | DELETE /cabins/{id} after its only booking was cancelled → **204** |
| History outlives its cabin | GET /bookings/{id}/history after the cabin was deleted → **200**, 5 events |
| Response schemas are too loose | `{}` passes the published booking schema |
| Guarantees hold across instances | 20 rounds of 10 simultaneous requests split over two API instances, for one key and for one stay → one booking per round |
