# Kakum Lodge API Tests

Black-box tests for the Kakum Lodge booking API. The suite talks to a running API over HTTP and does not use any of
the API's code. What is tested, and why, is in [TESTPLAN.md](TESTPLAN.md).

**Status:** all scenarios in the test plan are automated, reported with Allure, and run in Docker and GitHub Actions.

## Requirements

- JDK 21, with `JAVA_HOME` pointing to it. Maven uses `JAVA_HOME`, not the `java` on `PATH`.
- Network access for the first build. The wrapper downloads Maven 3.10.1; no installed Maven is needed.

## Start the API

The tests need a running API with a dedicated, empty database. The API is not part of this project: build its jar in the API
project with `.\mvnw.cmd package -DskipTests`, or `./mvnw package -DskipTests` in Bash; it is then in `target`. To let
Docker start everything instead, see [Docker](#docker).

**1. Start an empty database.** This needs Docker. The database listens only on your computer, needs no password, and is
deleted when the container stops:

```
docker run -d --rm --name kakum-lodge-test-db -p 127.0.0.1:15432:5432 -e POSTGRES_USER=api_tests -e POSTGRES_DB=api_tests -e POSTGRES_HOST_AUTH_METHOD=trust postgres:18.7-alpine3.24
```

**2. Start the API** with these settings, from this folder rather than the API project's folder, so that the API's local
development settings are not read. The API is ready when it logs `Started LodgeApiApplication`.

| PowerShell | Bash |
|---|---|
| `$env:SPRING_DATASOURCE_URL = "jdbc:postgresql://localhost:15432/api_tests"` | `export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:15432/api_tests` |
| `$env:SPRING_DATASOURCE_USERNAME = "api_tests"` | `export SPRING_DATASOURCE_USERNAME=api_tests` |
| `$env:SERVER_PORT = "18080"` | `export SERVER_PORT=18080` |
| `$env:LODGE_SEED_MODE = "none"` | `export LODGE_SEED_MODE=none` |
| `& "$env:JAVA_HOME\bin\java" -jar C:/path/to/cabins-api-1.0.0.jar` | `"$JAVA_HOME/bin/java" -jar /path/to/cabins-api-1.0.0.jar` |

| Setting | Why |
|---|---|
| `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` | The dedicated database. Without them, the API uses its development database |
| `SERVER_PORT=18080` | The suite's default address. The API's own default, 8080, is normally a development instance |
| `LODGE_SEED_MODE=none` | No demo data |
| `LODGE_IDEMPOTENCY_TTL=PT3S` | Only for the expired-key test (`-Pshort-ttl`), on its own API instance |

**3. Stop** the API with Ctrl+C, then the database with `docker stop kakum-lodge-test-db`. Start a new database before every
full run, so that it starts empty. If the API runs at another address, see [Configuration](#configuration).

## Run

Start the API first, as described above. TESTPLAN.md section 6 lists the settings.

| Task | PowerShell | Bash |
|---|---|---|
| Check the Java and Maven versions | `.\mvnw.cmd -v` | `./mvnw -v` |
| Compile without running tests | `.\mvnw.cmd test-compile` | `./mvnw test-compile` |
| **Run the required tests** | `.\mvnw.cmd test` | `./mvnw test` |
| Run one class | `.\mvnw.cmd test "-Dtest=GetCabinTest"` | `./mvnw test -Dtest=GetCabinTest` |
| Run one group, such as `bookings`, `idempotency`, `conflict`, `concurrency` or `contract` | `.\mvnw.cmd test "-Dgroups=bookings"` | `./mvnw test -Dgroups=bookings` |
| Run the expired-key test | `.\mvnw.cmd test -Pshort-ttl` | `./mvnw test -Pshort-ttl` |

- **There are no known defects at the moment.** The five that were found (TESTPLAN.md section 14.1) are fixed in the API, and
  their tests are part of the required run. An API built before the fix fails those tests.
- **The expired-key test (IDM-12) needs its own API instance**, started with `LODGE_IDEMPOTENCY_TTL=PT3S`, so it is not part
  of the required run.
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
| Only create the report, `target/allure-report/index.html` | `.\mvnw.cmd allure:report` | `./mvnw allure:report` |

`allure:serve` runs until you press Ctrl+C, for one hour at most. For another suite, add its profile to both the test command
and the report command, for example `.\mvnw.cmd allure:serve -Pshort-ttl`.

- **Nothing needs to be installed.** The first report downloads the generator (about 30 MB) and unpacks it in `.allure`.
- **Versions**, all fixed in `pom.xml`: Allure libraries 2.35.6, Maven plugin 2.18.0, report generator 2.36.0. Allure 3 is
  built for JUnit 6, so it does not fit this project.
- **The report is a single file.** Open it with a double-click, or send it to someone.
- **Results** are in `target/allure-results`. The expired-key test has its own directory, ending in `-short-ttl`.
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
| "Allure report was skipped because there is no results directories found" | Run the tests first, with the same profile |
| The generator cannot be downloaded | Check the network or proxy, delete `.allure` and try again |

## Postman

The folder `postman/` holds a collection for manual exploration and demonstration. It does not replace the automated tests.
[postman/README.md](postman/README.md) describes every folder and variable.

1. Start the API as described under [Start the API](#start-the-api).
2. In Postman, select **Import** and choose both files in `postman/`: `kakum-lodge.postman_collection.json` and
   `kakum-lodge-local.postman_environment.json`.
3. Select the environment **Kakum Lodge — Local** at the top right. If the API does not run at `http://localhost:18080`,
   change `baseUrl` there, without `/api/v1`.
4. Run each folder from top to bottom, or the whole collection with the folder menu's **Run**. Each folder creates its own
   data and deletes it at the end.

To run the collection from the command line instead, with Newman in Docker and an API on your computer:

| PowerShell | Bash |
|---|---|
| `docker run --rm -v "${PWD}/postman:/etc/newman:ro" postman/newman:6-alpine run kakum-lodge.postman_collection.json -e kakum-lodge-local.postman_environment.json --env-var baseUrl=http://host.docker.internal:18080` | `docker run --rm --add-host host.docker.internal:host-gateway -v "$PWD/postman:/etc/newman:ro" postman/newman:6-alpine run kakum-lodge.postman_collection.json -e kakum-lodge-local.postman_environment.json --env-var baseUrl=http://host.docker.internal:18080` |

The exit code is 0 only if every assertion passed.

## Docker

Docker runs the tests without Java or Maven on your computer. It needs Docker Desktop, or Docker Engine with Compose 2 or
later, and must be running. The first build downloads about 320 MB.

### In an isolated environment (recommended)

`compose.yaml` starts an empty database, the API and the tests in a private network. You only need the API's jar. Build it in
the API project with `.\mvnw.cmd package -DskipTests`, or `./mvnw package -DskipTests` in Bash; it is then in `target`.

**1. Say where the jar is.** This lasts until you close the terminal. To keep it, put the line `API_JAR=<path>` in a file
named `.env`, which Git ignores.

| PowerShell | Bash |
|---|---|
| `$env:API_JAR = "C:/path/to/cabins-api-1.0.0.jar"` | `export API_JAR=/path/to/cabins-api-1.0.0.jar` |

On Linux, also run `mkdir -p target/docker` and `export TESTS_UID=$(id -u)`, so that the container can save the reports.

**2. Run the tests.** The commands are the same in PowerShell and Bash:

```
docker compose down
docker compose run --build --rm tests
docker compose down
```

The first command removes what an interrupted run may have left, so that the database is empty. The result of the tests is the
exit code of the second: `$LASTEXITCODE` in PowerShell, `$?` in Bash. It is 0 only if every test passed.

Selected tests replace the second command:

| Task | Command |
|---|---|
| Run one class | `docker compose run --build --rm tests test "-Dtest=GetCabinTest"` |
| Run one group | `docker compose run --build --rm tests test "-Dgroups=idempotency"` |

For the expired-key test, set `LODGE_IDEMPOTENCY_TTL` to `PT3S` before the first command, use `-Pshort-ttl`, and remove the
variable afterwards.

### Against an API that already runs

| Task | PowerShell | Bash |
|---|---|---|
| Build the image | `docker build -t kakum-lodge-api-tests .` | `docker build -t kakum-lodge-api-tests .` |
| Run the tests | `docker run --rm -e API_BASE_URL=http://host.docker.internal:18080 -v "${PWD}/target/docker:/reports" kakum-lodge-api-tests` | `docker run --rm --user "$(id -u):1000" --add-host host.docker.internal:host-gateway -e API_BASE_URL=http://host.docker.internal:18080 -v "$PWD/target/docker:/reports" kakum-lodge-api-tests` |

Add `test "-Dtest=GetCabinTest"` at the end to run selected tests. Which address to use depends on where the API runs:

| The API runs | `API_BASE_URL` |
|---|---|
| On your computer, outside Docker | `http://host.docker.internal:18080`. In a container, `localhost` is the container itself |
| In the same Compose file | `http://api:8080`, which is already set |
| On another server | Its normal address |

The API must use a dedicated database, as described under [Run](#run).

### Reports

`target/docker` holds the reports of the last run only: `allure-report/index.html`, `allure-results` and `surefire-reports`.
Every run deletes the previous ones first.

### Safety

- **Database:** it exists only in memory and disappears with `docker compose down`. Only the containers can reach it, so it
  has no password. The containers cannot reach your computer or the internet, and so not the development database either.
- **Image:** contains no credentials and no API address. The tests run as an ordinary user without special rights, and offline:
  all libraries are in the image.

### Problems

| Problem | Solution |
|---|---|
| "failed to connect to the docker API" | Start Docker Desktop |
| "required variable API_JAR is missing a value" | Do step 1 above |
| "dependency failed to start: container ... exited" | `API_JAR` does not point to the jar, or the API cannot start. See `docker compose logs api` |
| "The API is not ready at http://localhost:18080" | Pass `API_BASE_URL` to `docker run` |
| A rare "Connect to host.docker.internal timed out" | Docker Desktop sometimes loses a connection to your computer. Use the isolated environment |
| "Cannot write to /reports" | On Linux, create `target/docker` and run the container with your own user ID, as shown above |

## GitHub Actions

GitHub runs the tests on every push to any branch and on every pull request.

The workflow [Required tests](.github/workflows/required-tests.yml) runs every required test. It is green only if all of them
pass.

It uses [run-tests.yml](.github/workflows/run-tests.yml), which downloads the `main` branch of the public API repository, builds the
API unchanged, and starts it with an empty database using `compose.yaml`, as described under [Docker](#docker). The tests start
once the API answers. If it does not within three minutes, the workflow fails and shows the API's log.

**Reports.** Open the run under **Actions** and scroll down to **Artifacts**. They are kept for 14 days, also when tests fail.

| Artifact | Contents |
|---|---|
| `allure-report` | The report. Unzip it and open `index.html` |
| `allure-results` | The data behind the report |
| `surefire-reports` | Maven's own test reports |

**When a run fails**, open the failed step:

| Failed step | Meaning |
|---|---|
| Build the API, or Build the test image | A download or the compilation failed |
| Start the database and the API | The API did not start. See the step "Show the logs of the API and the database" |
| Run the tests | A test failed. The `allure-report` shows its requests and responses |
| Upload ... | A report is missing |

**Settings.** No secrets are needed. To stop a pull request with failing tests from being merged, add a rule for `main` under
**Settings > Rules** that requires the check `Required / API tests`.

**The tested version of the API** is the latest one on its `main` branch, so a change there can change the results. The step
"Build the API" shows the exact commit. If the API's version number changes, update `API_JAR` in `run-tests.yml`.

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
| `postman/` | Postman collection and environment, see [postman/README.md](postman/README.md) |
| `Dockerfile`, `compose.yaml`, `docker/` | The test image and the isolated environment |
| `.github/workflows` | The GitHub Actions workflows |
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
GitHub Actions tests the `main` branch of the public repository `david-karikari/kakum-lodge`. Since commit `9e5fb42`, that
branch contains the fixes of the defects in TESTPLAN.md section 14.1. The required tests need this commit or a later one.
