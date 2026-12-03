#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/../.."
log=$(mktemp)
trap 'rm -f -- "$log"' EXIT

central_archive='https://repo\.maven\.apache\.org/maven2/org/apache/maven/apache-maven/[^/[:space:]]+/apache-maven-[^/[:space:]]+-bin\.(zip|tar\.gz)'

is_wrapper_throttle() {
    grep -Eq "HTTP response code: 429 for URL: ${central_archive}$" "$log" ||
        {
            grep -Eq "(wget|curl): Failed to fetch ${central_archive}$" "$log" &&
                grep -Eq '(^|[[:space:]])ERROR 429:|^curl: \(22\) The requested URL returned error: 429$' "$log"
        }
}

bootstrap_wrapper() {
    local service=$1 attempt delay status
    for attempt in 1 2 3; do
        if (cd "services/$service-service" && LC_ALL=C MVNW_VERBOSE=true ./mvnw --version) 2>&1 | tee "$log"; then
            return 0
        else
            status=$?
        fi
        if [[ $attempt == 3 ]] || ! is_wrapper_throttle; then
            return "$status"
        fi
        delay=$((attempt * 10))
        printf 'Maven Central limited the %s wrapper download (attempt %s/3). Retrying in %ss.\n' \
            "$service" "$attempt" "$delay" >&2
        sleep "$delay"
    done
}

bootstrap_wrapper authorization
bootstrap_wrapper station
