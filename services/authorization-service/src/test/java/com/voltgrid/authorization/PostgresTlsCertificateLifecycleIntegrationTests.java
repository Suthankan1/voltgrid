package com.voltgrid.authorization;

import io.netty.handler.ssl.util.SelfSignedCertificate;
import org.junit.jupiter.api.Test;
import org.testcontainers.images.builder.Transferable;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Certificate expiry and dual-trust rotation cells for VG-203 residual acceptance (Refs #5).
 */
class PostgresTlsCertificateLifecycleIntegrationTests {

    @Test
    void rejectsExpiredServerCertificateOnTheWire() throws Exception {
        Path workDir = Files.createTempDirectory("voltgrid-pg-expired-");
        Path caCert = workDir.resolve("ca.crt");
        Path caKey = workDir.resolve("ca.key");
        Path serverCert = workDir.resolve("server.crt");
        Path serverKey = workDir.resolve("server.key");
        try {
            // Leaf expiry is only enforced when the trusted material is a separate CA
            // (self-signed trust anchors are not date-checked by PKIX).
            generateCaSignedExpiredLocalhostCertificate(caCert, caKey, serverCert, serverKey);

            try (var postgres = sslPostgres(serverCert, serverKey)) {
                postgres.start();
                String secureUrl = jdbcUrl(postgres) + "?sslmode=verify-full";
                Properties credentials = credentials(postgres, caCert);

                assertThatThrownBy(() -> connect(secureUrl, credentials))
                        .isInstanceOf(SQLException.class)
                        .hasMessageContaining("SSL");
            }
        } finally {
            deleteRecursively(workDir);
        }
    }

    @Test
    void acceptsRotatedLeafWhenTrustBundleContainsOldAndNewCertificates() throws Exception {
        var retired = new SelfSignedCertificate("localhost");
        var current = new SelfSignedCertificate("localhost");
        Path dualTrust = null;
        Path retiredOnly = null;
        try {
            dualTrust = Files.createTempFile("voltgrid-pg-dual-trust-", ".pem");
            Files.writeString(
                    dualTrust,
                    Files.readString(retired.certificate().toPath())
                            + Files.readString(current.certificate().toPath()),
                    StandardCharsets.US_ASCII
            );
            retiredOnly = Files.createTempFile("voltgrid-pg-retired-trust-", ".pem");
            Files.writeString(retiredOnly, Files.readString(retired.certificate().toPath()), StandardCharsets.US_ASCII);

            try (var postgres = sslPostgres(current.certificate().toPath(), current.privateKey().toPath())) {
                postgres.start();
                String secureUrl = jdbcUrl(postgres) + "?sslmode=verify-full";

                Properties dualCredentials = credentials(postgres, dualTrust);
                try (var connection = DriverManager.getConnection(secureUrl, dualCredentials);
                     var statement = connection.createStatement();
                     var result = statement.executeQuery("select ssl from pg_stat_ssl where pid = pg_backend_pid()")) {
                    assertThat(result.next()).isTrue();
                    assertThat(result.getBoolean("ssl")).isTrue();
                }

                Properties retiredCredentials = credentials(postgres, retiredOnly);
                assertThatThrownBy(() -> connect(secureUrl, retiredCredentials))
                        .isInstanceOf(SQLException.class)
                        .hasMessageContaining("SSL");
            }
        } finally {
            retired.delete();
            current.delete();
            deleteQuietly(dualTrust);
            deleteQuietly(retiredOnly);
        }
    }

    private static PostgreSQLContainer sslPostgres(Path certificate, Path privateKey) throws Exception {
        return new PostgreSQLContainer("postgres:18.6")
                .withCopyToContainer(Transferable.of(Files.readAllBytes(certificate)), "/tmp/fixture.crt")
                .withCopyToContainer(Transferable.of(Files.readAllBytes(privateKey), 0600), "/tmp/fixture.key")
                .withCopyToContainer(Transferable.of("""
                        local all all trust
                        hostssl all all all scram-sha-256
                        hostnossl all all all reject
                        """), "/tmp/fixture-hba.conf")
                .withCommand("bash", "-ec", """
                        install -o postgres -g postgres -m 0600 /tmp/fixture.key /tmp/server.key
                        exec docker-entrypoint.sh postgres -c ssl=on \
                          -c ssl_cert_file=/tmp/fixture.crt -c ssl_key_file=/tmp/server.key \
                          -c hba_file=/tmp/fixture-hba.conf
                        """);
    }

    private static void generateCaSignedExpiredLocalhostCertificate(
            Path caCertificate,
            Path caPrivateKey,
            Path serverCertificate,
            Path serverPrivateKey
    ) throws Exception {
        // OpenSSL 3.0.13 (B-OPENSSL-TLS) lacks `x509 -not_before/-not_after`.
        // Use `openssl ca -startdate/-enddate` for the expired-leaf cell.
        Path workDir = serverCertificate.getParent();
        Path caDir = Files.createDirectories(workDir.resolve("demoCA"));
        Files.createDirectories(caDir.resolve("newcerts"));
        Files.writeString(caDir.resolve("index.txt"), "", StandardCharsets.US_ASCII);
        Files.writeString(caDir.resolve("serial"), "1000\n", StandardCharsets.US_ASCII);

        Path config = workDir.resolve("openssl-ca.cnf");
        Files.writeString(config, """
                [ ca ]
                default_ca = CA_default
                [ CA_default ]
                dir = %s
                database = $dir/index.txt
                new_certs_dir = $dir/newcerts
                serial = $dir/serial
                default_md = sha256
                policy = policy_any
                email_in_dn = no
                copy_extensions = copy
                [ policy_any ]
                commonName = supplied
                [ v3_server ]
                basicConstraints = CA:FALSE
                keyUsage = digitalSignature,keyEncipherment
                extendedKeyUsage = serverAuth
                subjectAltName = DNS:localhost
                """.formatted(caDir.toAbsolutePath()), StandardCharsets.US_ASCII);

        runOpenssl(
                "req", "-x509", "-newkey", "rsa:2048", "-nodes",
                "-keyout", caPrivateKey.toAbsolutePath().toString(),
                "-out", caCertificate.toAbsolutePath().toString(),
                "-subj", "/CN=VoltGridTestCA",
                "-days", "3650"
        );

        Path csr = serverCertificate.resolveSibling("server.csr");
        runOpenssl(
                "req", "-newkey", "rsa:2048", "-nodes",
                "-keyout", serverPrivateKey.toAbsolutePath().toString(),
                "-out", csr.toAbsolutePath().toString(),
                "-subj", "/CN=localhost",
                "-addext", "subjectAltName=DNS:localhost"
        );

        runOpenssl(
                "ca", "-batch",
                "-config", config.toAbsolutePath().toString(),
                "-cert", caCertificate.toAbsolutePath().toString(),
                "-keyfile", caPrivateKey.toAbsolutePath().toString(),
                "-in", csr.toAbsolutePath().toString(),
                "-out", serverCertificate.toAbsolutePath().toString(),
                "-startdate", "20200101000000Z",
                "-enddate", "20200102000000Z",
                "-extensions", "v3_server"
        );

        assertThat(caCertificate).exists();
        assertThat(serverCertificate).exists();
        assertThat(serverPrivateKey).exists();
    }

    private static void runOpenssl(String... arguments) throws Exception {
        List<String> command = new ArrayList<>();
        command.add("openssl");
        command.addAll(List.of(arguments));
        Process process = new ProcessBuilder(command)
                .redirectErrorStream(true)
                .start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        boolean finished = process.waitFor(30, TimeUnit.SECONDS);
        assertThat(finished).as("openssl timed out").isTrue();
        assertThat(process.exitValue())
                .as("openssl failed: %s", output)
                .isZero();
    }

    private static String jdbcUrl(PostgreSQLContainer postgres) {
        return "jdbc:postgresql://localhost:" + postgres.getMappedPort(5432) + "/" + postgres.getDatabaseName();
    }

    private static Properties credentials(PostgreSQLContainer postgres, Path trustCertificate) {
        Properties credentials = new Properties();
        credentials.setProperty("user", postgres.getUsername());
        credentials.setProperty("password", postgres.getPassword());
        credentials.setProperty("sslrootcert", trustCertificate.toAbsolutePath().toString());
        return credentials;
    }

    private static void connect(String url, Properties credentials) throws SQLException {
        try (Connection connection = DriverManager.getConnection(url, credentials)) {
            assertThat(connection.isValid(1)).isTrue();
        }
    }

    private static void deleteQuietly(Path path) {
        if (path == null) {
            return;
        }
        try {
            Files.deleteIfExists(path);
        } catch (Exception ignored) {
            // fixture cleanup best-effort
        }
    }

    private static void deleteRecursively(Path directory) throws Exception {
        if (directory == null || !Files.exists(directory)) {
            return;
        }
        try (var paths = Files.walk(directory)) {
            paths.sorted((left, right) -> right.compareTo(left)).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (Exception ignored) {
                    // fixture cleanup best-effort
                }
            });
        }
    }
}
