#!/bin/sh
# Runs Maven with the given arguments, creates the HTML report and copies everything to /reports. The exit code is
# always the one of the tests.
#
# The tests write their results inside the container first: thousands of small files are slow to write to a Windows or
# macOS folder one by one.

# Old reports must never be mistaken for the result of this run.
rm -rf /reports/allure-results* /reports/allure-report* /reports/surefire-reports
if ! touch /reports/.writable || ! rm /reports/.writable; then
    echo "Cannot write to /reports. On Linux, run the container with your own user ID; see README.md." >&2
    exit 1
fi

./mvnw "$@"
result=$?

# The report needs the same profile as the tests, because each profile has its own results.
profile=
for argument in "$@"; do
    case $argument in
        -P*) profile=$argument ;;
    esac
done
./mvnw --quiet allure:report $profile || echo "The HTML report could not be created." >&2

for reports in target/allure-results* target/allure-report* target/surefire-reports; do
    if [ -d "$reports" ]; then
        cp -r "$reports" /reports/ || echo "Could not copy $reports." >&2
    fi
done

exit $result
