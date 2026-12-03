#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."

export OIDC_ISSUER=http://127.0.0.1:8180/realms/voltgrid-test
export SERVICE_OIDC_JWKS_URI=http://identity-provider:8080/realms/voltgrid-test/protocol/openid-connect/certs
export OIDC_LOCAL_HTTP=true OIDC_CLIENT_ID=voltgrid-operator-web OIDC_AUDIENCE=voltgrid-api
export VOLTGRID_SECURITY_REQUIRE_AUTH=true
export OPERATOR_WEB_ORIGIN=http://127.0.0.1:4312
export STATION_ORIGIN=http://127.0.0.1:18080 OPERATIONS_ORIGIN=http://127.0.0.1:18081
export STATION_GRAPHQL_URL="$STATION_ORIGIN/graphql" OPERATIONS_GRAPHQL_URL="$OPERATIONS_ORIGIN/graphql"

VG_TEST_OIDC_CLIENT_SECRET=$(openssl rand -hex 32)
VG_TEST_OIDC_PASSWORD=$(openssl rand -hex 24)
AUTHORIZATION_TOKEN_HMAC_KEY=$(openssl rand -hex 32)
SERVICE_IDENTITY_STATION_SERVICE_KEY=$(openssl rand -hex 32)
export VG_TEST_OIDC_CLIENT_SECRET VG_TEST_OIDC_PASSWORD AUTHORIZATION_TOKEN_HMAC_KEY SERVICE_IDENTITY_STATION_SERVICE_KEY
export OIDC_CLIENT_SECRET="$VG_TEST_OIDC_CLIENT_SECRET"
if [[ ${GITHUB_ACTIONS:-} == true ]]; then
    for value in "$VG_TEST_OIDC_CLIENT_SECRET" "$VG_TEST_OIDC_PASSWORD" "$AUTHORIZATION_TOKEN_HMAC_KEY" "$SERVICE_IDENTITY_STATION_SERVICE_KEY"; do
        echo "::add-mask::$value"
    done
fi

compose=(docker compose -p "voltgrid-membership-${GITHUB_RUN_ID:-local}-$$"
    -f compose.yaml -f compose.operator-test.yaml -f compose.oidc-test.yaml)
if [[ ${VOLTGRID_DRIVER_JOURNEY:-} == 1 ]]; then
    compose+=(-f compose.driver-test.yaml)
    export DRIVER_WEB_ORIGIN=http://127.0.0.1:4315
fi
build_log=$(mktemp)
web_pid=
driver_pid=
phase=build
cleanup() {
    local result=$?
    if (( result != 0 )); then
        printf 'Membership fixture failed in phase %s (exit %s). Service state before teardown:\n' "$phase" "$result" >&2
        "${compose[@]}" ps --all --format '{{.Service}} {{.State}} {{.Health}} {{.ExitCode}}' >&2 || true
    fi
    rm -f -- "$build_log"
    if [[ -n $web_pid ]]; then
        kill "$web_pid" 2>/dev/null || true
        wait "$web_pid" 2>/dev/null || true
    fi
    if [[ -n $driver_pid ]]; then
        kill "$driver_pid" 2>/dev/null || true
        wait "$driver_pid" 2>/dev/null || true
    fi
    "${compose[@]}" down --volumes --remove-orphans --rmi local
}
trap cleanup EXIT

# Retry the Maven Wrapper distribution throttle without retrying service startup or tests.
for attempt in 1 2 3; do
    if "${compose[@]}" --progress plain build 2>&1 | tee "$build_log"; then
        break
    fi
    if [[ $attempt == 3 ]] || ! grep -qE \
        'HTTP response code: 429 for URL: https://repo\.maven\.apache\.org/maven2/org/apache/maven/apache-maven/[^ ]+-bin\.(tar\.gz|zip)' \
        "$build_log"; then
        exit 1
    fi
    delay=$((attempt * 10))
    printf 'Maven Central limited the wrapper download (attempt %s/3). Retrying in %ss.\n' "$attempt" "$delay" >&2
    sleep "$delay"
done
phase=startup
"${compose[@]}" up -d --no-build
for url in "$OIDC_ISSUER/.well-known/openid-configuration" "$STATION_ORIGIN/actuator/health" "$OPERATIONS_ORIGIN/readyz"; do
    printf 'Waiting for fixture readiness at %s\n' "$url"
    curl --fail --silent --show-error --max-time 5 --retry 60 --retry-all-errors --retry-delay 2 "$url" >/dev/null
done
phase=seed
"${compose[@]}" exec -T postgres psql -v ON_ERROR_STOP=1 -U voltgrid -d voltgrid_station < integration-tests/oidc/organizations.sql
"${compose[@]}" exec -T operations-postgres psql -v ON_ERROR_STOP=1 -U voltgrid -d voltgrid_operations < integration-tests/oidc/operations-projection.sql
if [[ ${VOLTGRID_DRIVER_JOURNEY:-} == 1 ]]; then
    "${compose[@]}" exec -T postgres psql -v ON_ERROR_STOP=1 -U voltgrid -d voltgrid_station < integration-tests/oidc/driver-journey.sql
    phase=driver-startup
    (cd apps/driver-web && OIDC_CLIENT_ID=voltgrid-driver-web exec node node_modules/next/dist/bin/next start --hostname 127.0.0.1 --port 4315) &
    driver_pid=$!
    curl --fail --silent --show-error --max-time 5 --retry 20 --retry-all-errors --retry-delay 1 "$DRIVER_WEB_ORIGIN/vehicles" >/dev/null
    phase=driver-journey
    OIDC_CLIENT_ID=voltgrid-driver-web node integration-tests/oidc/driver-journey.mjs
    phase=seed
fi
# This journey needs a second owner to downgrade and revoke the first owner.
"${compose[@]}" exec -T postgres psql -v ON_ERROR_STOP=1 -U voltgrid -d voltgrid_station <<'SQL'
INSERT INTO organization_memberships (id, organization_id, user_id, user_email, role)
SELECT 'mem_fixture_a_second_owner', 'org_fixture_a', user_id, user_email, 'ORG_OWNER'
FROM organization_memberships WHERE id = 'mem_fixture_b_owner';
SQL

phase=operator-startup
(cd apps/operator-web && exec node node_modules/next/dist/bin/next start --hostname 127.0.0.1 --port 4312) &
web_pid=$!
curl --fail --silent --show-error --max-time 5 --retry 20 --retry-all-errors --retry-delay 1 "$OPERATOR_WEB_ORIGIN/login" >/dev/null
phase=membership-journey
node integration-tests/oidc/membership-lifecycle.mjs
