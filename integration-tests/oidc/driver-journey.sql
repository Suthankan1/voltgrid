-- Synthetic data for the isolated driver journey. V33 ownership is seeded explicitly.
INSERT INTO organization_memberships (id, organization_id, user_id, user_email, role)
VALUES ('mem_fixture_a_driver_peer', 'org_fixture_a', '50f9650b-b49b-4ae2-a511-32315eb42fd0', 'driver-peer@example.test', 'OPERATOR');

INSERT INTO sites (id, organization_id, name, latitude, longitude)
VALUES ('site_fixture_a', 'org_fixture_a', 'Fixture A Charging Site', 6.90, 79.85);

UPDATE charging_stations SET site_id = 'site_fixture_a' WHERE id = 'VG-FIXTURE-A-STATION';

INSERT INTO station_evses (station_id, evse_id)
VALUES ('VG-FIXTURE-A-STATION', 1), ('VG-FIXTURE-A-STATION', 2);

INSERT INTO station_connectors
    (station_id, evse_id, connector_id, status, status_updated_at, connector_standard, power_type, rated_power_kw, supported_commands_json)
VALUES
    ('VG-FIXTURE-A-STATION', 1, 1, 'AVAILABLE', now(), 'CCS2', 'DC', 50, '["RequestStartTransaction","RequestStopTransaction"]'),
    ('VG-FIXTURE-A-STATION', 2, 1, 'OCCUPIED', now(), 'CCS2', 'DC', 50, '["RequestStartTransaction","RequestStopTransaction"]');

INSERT INTO charging_transactions
    (station_id, transaction_id, evse_id, connector_id, status, started_at, ended_at, last_sequence_number)
VALUES
    ('VG-FIXTURE-A-STATION', 'driver-fixture-past', 1, 1, 'ENDED', now() - interval '2 hours', now() - interval '1 hour', 2),
    ('VG-FIXTURE-A-STATION', 'driver-fixture-active', 2, 1, 'ACTIVE', now() - interval '1 minute', NULL, 1);

INSERT INTO driver_session_ownership
    (id, organization_id, driver_subject_id, station_id, transaction_id, linked_at, linkage_source)
VALUES
    ('driver-fixture-past-own', 'org_fixture_a', '65203c33-875b-499b-97d3-5851bc2eec61', 'VG-FIXTURE-A-STATION', 'driver-fixture-past', now() - interval '2 hours', 'AUTHORIZATION_ACCEPT'),
    ('driver-fixture-active-own', 'org_fixture_a', '65203c33-875b-499b-97d3-5851bc2eec61', 'VG-FIXTURE-A-STATION', 'driver-fixture-active', now() - interval '1 minute', 'AUTHORIZATION_ACCEPT');

INSERT INTO transaction_meter_samples
    (station_id, transaction_id, sequence_number, sampled_at, value, measurand, unit)
VALUES
    ('VG-FIXTURE-A-STATION', 'driver-fixture-past', 2, now() - interval '1 hour', 2, 'Energy.Active.Import.Register', 'kWh'),
    ('VG-FIXTURE-A-STATION', 'driver-fixture-active', 1, now(), 1, 'Energy.Active.Import.Register', 'kWh');

INSERT INTO tariff_versions (id, organization_id, scope, version, effective_from, status, components_json, created_by)
VALUES ('driver-fixture-tariff', 'org_fixture_a', 'ORGANIZATION', 1, now() - interval '1 day', 'ACTIVE',
    '[{"type":"ENERGY_KWH","unitPriceLkr":"40.00"}]', 'voltgrid-test-fixture');
