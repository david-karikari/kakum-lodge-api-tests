# Kakum Lodge API Tests

Black-box tests for the Kakum Lodge booking API. The suite talks to a running API over HTTP and does not use any of
the API's code. What is tested, and why, is in [TESTPLAN.md](TESTPLAN.md).

**Status:** project setup. There are no tests yet.

## Requirements

- JDK 21, with `JAVA_HOME` pointing to it. Maven uses `JAVA_HOME`, not the `java` on `PATH`.
- Network access for the first build. The wrapper downloads Maven 3.10.1; no installed Maven is needed.

## Build

| Task | PowerShell | Bash |
|---|---|---|
| Check the Java and Maven versions | `.\mvnw.cmd -v` | `./mvnw -v` |
| Compile without running tests | `.\mvnw.cmd test-compile` | `./mvnw test-compile` |

`mvnw test` fails while there are no tests. This is deliberate: a run that finds no tests must not look like a pass.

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
| `src/test/java/.../config` | Reads and checks the settings |
| `src/test/java/.../client` | REST Assured setup; API clients will be added here |
| `src/test/resources` | Default settings |

All code is under `src/test`, because the project ships no application. The other packages in the test plan are added
when they have content.

## API version

The test plan's results were recorded against API version 1.2.0, local commit `6cfc0ab` of the API project.
