# Driver simulator session ownership

[Task #847](https://github.com/Suthankan1/voltgrid/issues/847) supplies the simulator ownership prerequisite for [#526](https://github.com/Suthankan1/voltgrid/issues/526). This slice covers Driver-originated remote start.

Station records the signed Driver subject on the durable start command. The existing OCPP correlation locks the command while applying an accepted response and the matching `Started` event. The event must be a remote start with the same station, remote-start ID and requested EVSE, and the response transaction ID must agree when supplied. Station accepts either message order. The transaction and ownership insert share the same transaction when `Started` arrives second. When the response arrives second, the matching transaction already exists and the insert commits with the response.

The recorded organization must still own the station. The existing ownership uniqueness constraint protects an established owner on retries and conflicts. Ordinary operator commands and existing command rows have no Driver subject. An unconfirmed, rejected, or ambiguous start leaves ownership empty. Session access, history, receipts and stop still use the existing persisted owner and tenant checks. No charging or payment gate changes.

## Verification

- In `services/station-service`, `./mvnw -B -Dtest=DriverRemoteCommandServiceTests,StationRemoteStartIdAllocatorIntegrationTests,StationCommandLifecycleIntegrationTests,DriverSessionOwnershipMigrationTests test` passed 44 cases. The ownership cases cover both message orders, rejection, wrong EVSE, repeat events and a cross-subject retry.
- `VOLTGRID_DRIVER_JOURNEY=1 bash integration-tests/oidc/run-membership-lifecycle.sh` passed six browser cases and the existing membership lifecycle. The authenticated browser starts a fresh simulator transaction, reads fresh telemetry, stops it, follows it from history and verifies that same-tenant and cross-tenant peers cannot view it. The SQL fixture supplies a separate historical receipt record.
- Flyway V68 adds nullable command evidence columns. The schema remains compatible with prior application code, which can ignore those columns. Existing ownership stays in place when application code is reverted.

The PR records the exact head and hosted release run. Driver complaint intake and the remaining product workflow are tracked under [#896](https://github.com/Suthankan1/voltgrid/issues/896), [#526](https://github.com/Suthankan1/voltgrid/issues/526), and the [Driver PWA trace](C-DRV01-01-driver-pwa-acceptance-trace.md).
