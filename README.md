# Kakum Lodge API Tests

Black-box tests for the Kakum Lodge booking API. The suite talks to a running API over HTTP and does not use any of
the API's code. What is tested, and why, is in [TESTPLAN.md](TESTPLAN.md).

**Status:** all scenarios in the test plan are automated and reported with Allure. Docker and CI follow.

## Requirements

- JDK 21, with `JAVA_HOME` pointing to it. Maven uses `JAVA_HOME`, not the `java` on `PATH`.
- Network access for the first build. The wrapper downloads Maven 3.10.1; no installed Maven is needed.

## Run

Start the API first, on port 18080, with a dedicated, empty database and `LODGE_SEED_MODE=none`. TESTPLAN.md section 6 lists
the settings.

| Task | PowerShell | Bash |
|---|---|---|
| Check the Java and Maven versions | `.\mvnw.cmd -v` | `./mvnw -v` |
| Compile without running tests | `.\mvnw.cmd test-compile` | `./mvnw test-compile` |
| **Run the required tests** | `.\mvnw.cmd test` | `./mvnw test` |
| Run one class | `.\mvnw.cmd test "-Dtest=GetCabinTest"` | `./mvnw test -Dtest=GetCabinTest` |
| Run one group, such as `bookings`, `idempotency`, `conflict`, `concurrency` or `contract` | `.\mvnw.cmd test "-Dgroups=bookings"` | `./mvnw test -Dgroups=bookings` |
| Run the known-defect tests | `.\mvnw.cmd test -Pknown-defects` | `./mvnw test -Pknown-defects` |
| Run the expired-key test | `.\mvnw.cmd test -Pshort-ttl` | `./mvnw test -Pshort-ttl` |

- **The known-defect tests fail on purpose.** They assert the correct result for defects that the API still has (TESTPLAN.md
  section 14), so they are kept out of the required run. When one passes, its defect is fixed.
- **The expired-key test (IDM-12) needs its own API instance**, started with `LODGE_IDEMPOTENCY_TTL=PT3S`, so it is not part
  of the required run either.
- The concurrency tests never run at the same time as other tests. By default they send 12 requests at once, in 20 rounds.
  Change this with `-Dconcurrency.requests` and `-Dconcurrency.rounds`.
- A run that finds no tests fails, so that it cannot look like a pass.
- A test that takes longer than 2 minutes fails. A run that takes longer than 15 minutes is stopped and fails; change this
  with `-Dsurefire.timeout=<seconds>`. A stopped run cannot clean up, so give the next one an empty database.

### Independence and random order

Each test creates its own data and deletes only that. A failed cleanup fails the test and names what may be left.

Four test classes run at a time; the tests within a class run one after another. The order of classes and tests is random,
so that a hidden dependency shows up. Every run prints its seed, which is also saved in the reports. To repeat an order:

```
./mvnw test "-Djunit.jupiter.execution.order.random.seed=<seed>"
```

The seed fixes the order, but not the timing between classes that run at the same time. Add
`"-Djunit.jupiter.execution.parallel.enabled=false"` to run one class at a time in exactly the same order. If a failure then
disappears, look for tests that disturb each other.

## Test report

Every Maven test run writes Allure results. Two more commands turn them into an HTML report, also after a failed run:

| Task | PowerShell | Bash |
|---|---|---|
| Create the report and open it in the browser | `.\mvnw.cmd allure:serve` | `./mvnw allure:serve` |
| Only create the report, in `target/allure-report` | `.\mvnw.cmd allure:report` | `./mvnw allure:report` |

`allure:serve` runs until you press Ctrl+C, for one hour at most. For another suite, add its profile to both the test command
and the report command, for example `.\mvnw.cmd allure:serve -Pknown-defects`.

- **Nothing needs to be installed.** The first report downloads the generator (about 30 MB) and unpacks it in `.allure`.
- **Versions**, all fixed in `pom.xml`: Allure libraries 2.35.6, Maven plugin 2.18.0, report generator 2.36.0. Allure 3 is
  built for JUnit 6, so it does not fit this project.
- **Results** are in `target/allure-results`. The known defects and the expired-key test have their own directories, ending
  in `-known-defects` and `-short-ttl`.
- **Every Maven build first deletes the old results and report of its suite**, so a report shows one run only. Copy a report
  that you want to keep. A test started directly in an IDE adds to the existing results.
- **Behaviors** groups the tests by feature, and **Categories** groups failures by cause. `failed` means that the API gave a
  wrong result; `broken` means that the test could not finish.
- **Each HTTP call is a step** with its status and response time, and the request and response attached.
- **Masked in the attachments:** guest names, phone numbers, cookies, and headers such as `Authorization`. Failure messages
  are not masked, and can contain the invented guest names that the tests use.
- The report never changes the result of a run. Only the exit code of the test command counts.

| Problem | Solution |
|---|---|
| The report stays on "Loading" | Use `allure:serve`. Browsers block the report when `index.html` is opened as a file |
| "Allure report was skipped because there is no results directories found" | Run the tests first, with the same profile |
| The generator cannot be downloaded | Check the network or proxy, delete `.allure` and try again |

## Configuration

Each setting is read from a system property, then an environment variable, then
[`api-test.properties`](src/test/resources/api-test.properties).

| Setting | System property | Environment variable | Default |
|---|---|---|---|
| Root address of the API, without `/api/v1` | `api.base-url` | `API_BASE_URL` | `http://localhost:18080` |
| Longest wait for a connection | `api.connect-timeout-ms` | `API_CONNECT_TIMEOUT_MS` | `5000` |
| Longest wait for data once connected | `api.response-timeout-ms` | `API_RESPONSE_TIMEOUT_MS` | `10000` |

In PowerShell, put quotes around a system property: `.\mvnw.cmd test "-Dapi.base-url=http://localhost:9090"`.

**Never point the suite at a development instance.** It creates and deletes data. The default port is 18080 because the
API's own default, 8080, is normally used for development. Do not commit credentials; the suite needs none.

## Structure

| Path | Purpose |
|---|---|
| `pom.xml` | Dependencies and plugins, all with fixed versions |
| `src/test/java/.../config` | Reads and checks the settings, and chooses the random order |
| `src/test/java/.../client` | REST Assured setup, API clients and shared response checks |
| `src/test/java/.../contract` | Checks responses against the OpenAPI schemas that the running API publishes |
| `src/test/java/.../model` | Request bodies |
| `src/test/java/.../data` | Valid test data, and `TestLodge`, which records and deletes what a test creates |
| `src/test/java/.../report` | What the Allure report shows and hides |
| `src/test/java/.../tests` | The tests, one class for each operation |
| `src/test/resources` | Default settings, parallel and random-order execution, and the report's categories and templates |

All code is under `src/test`, because the project ships no application.

## API version

The test plan's results were recorded against API version 1.2.0, local commit `6cfc0ab` of the API project.
