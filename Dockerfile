# Runs the API tests. Holds no API address and no credentials; pass the address with API_BASE_URL.
#
# One stage only: Maven compiles and runs the tests at run time, so the JDK, Maven and the libraries are all needed.
FROM eclipse-temurin:21.0.13.1_2-jdk-alpine-3.24

RUN adduser -D -u 1000 tests && install -d -o tests -g tests -m 775 /work /reports
USER tests
WORKDIR /work

# "umask 002" lets every member of the group tests (1000) use the downloads, for "--user <ID>:1000" on Linux.
#
# Only changes when the build setup changes, so that Docker can reuse the downloads.
COPY --chown=tests:tests .mvn .mvn
COPY --chown=tests:tests mvnw pom.xml ./
RUN umask 002 && ./mvnw -B -ntp test-compile allure:report

COPY --chown=tests:tests docker/run-tests.sh docker/
COPY --chown=tests:tests src src
# Compiles the tests and downloads the test runner. The group "none" matches no test, because there is no API here.
RUN umask 002 && ./mvnw -B -ntp test -Dgroups=none -DfailIfNoTests=false && rm -rf target

# Everything is in the image, so a run needs no internet access and always uses the same versions.
ENV MAVEN_ARGS="--batch-mode --offline"
# Another user has no home directory of its own.
ENV HOME=/home/tests MAVEN_OPTS=-Duser.home=/home/tests

ENTRYPOINT ["docker/run-tests.sh"]
CMD ["test"]
