package com.voltgrid.station;

import com.github.dockerjava.api.model.ExposedPort;
import com.github.dockerjava.api.model.HostConfig;
import com.github.dockerjava.api.model.PortBinding;
import com.github.dockerjava.api.model.Ports;
import io.netty.handler.ssl.util.SelfSignedCertificate;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.common.KafkaException;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.images.builder.Transferable;
import org.testcontainers.utility.DockerImageName;

import java.io.OutputStream;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Kafka certificate expiry and dual-trust rotation cells for VG-203 residual acceptance (Refs #5).
 * Expired self-signed trust anchors are intentionally not used as the negative cell: PKIX does not
 * date-check trust anchors, so expiry uses a valid CA plus an expired CA-signed leaf.
 */
class KafkaTlsCertificateLifecycleIntegrationTests {

    private static final String KEYSTORE_PASSWORD = "voltgrid-kafka-fixture";
    private static final DockerImageName KAFKA_IMAGE = DockerImageName.parse("apache/kafka:4.2.1");

    @Test
    void rejectsExpiredServerCertificateOnTheWire() throws Exception {
        Path workDir = Files.createTempDirectory("voltgrid-kafka-expired-");
        Path caCert = workDir.resolve("ca.crt");
        Path caKey = workDir.resolve("ca.key");
        Path serverCert = workDir.resolve("server.crt");
        Path serverKey = workDir.resolve("server.key");
        Path keystorePath = null;
        Path truststorePath = null;
        try {
            generateCaSignedExpiredLocalhostCertificate(caCert, caKey, serverCert, serverKey);
            keystorePath = writePkcs12KeyStoreFromPem(serverCert, serverKey);
            truststorePath = writePkcs12TrustStoreFromPem(caCert);

            int hostPort = freePort();
            try (GenericContainer<?> kafka = newKafkaSslContainer(hostPort, keystorePath)) {
                kafka.start();
                String bootstrap = "localhost:" + hostPort;
                Path rejectedTruststore = truststorePath;
                assertThatThrownBy(() -> {
                    try (AdminClient client = AdminClient.create(sslAdminConfig(bootstrap, rejectedTruststore))) {
                        client.describeCluster().nodes().get(10, TimeUnit.SECONDS);
                    }
                }).isInstanceOfAny(ExecutionException.class, KafkaException.class, TimeoutException.class);
            }
        } finally {
            deleteQuietly(keystorePath);
            deleteQuietly(truststorePath);
            deleteRecursively(workDir);
        }
    }

    @Test
    void acceptsRotatedLeafWhenTrustStoreContainsOldAndNewCertificates() throws Exception {
        SelfSignedCertificate retired = new SelfSignedCertificate("localhost");
        SelfSignedCertificate current = new SelfSignedCertificate("localhost");
        Path keystorePath = null;
        Path dualTruststorePath = null;
        Path retiredOnlyTruststorePath = null;
        try {
            keystorePath = writePkcs12KeyStore(current);
            dualTruststorePath = writePkcs12TrustStore(retired, current);
            retiredOnlyTruststorePath = writePkcs12TrustStore(retired);

            int hostPort = freePort();
            try (GenericContainer<?> kafka = newKafkaSslContainer(hostPort, keystorePath)) {
                kafka.start();
                String bootstrap = "localhost:" + hostPort;

                try (AdminClient trusted = AdminClient.create(sslAdminConfig(bootstrap, dualTruststorePath))) {
                    assertThat(trusted.describeCluster().nodes().get(30, TimeUnit.SECONDS)).isNotEmpty();
                }

                Path rejectedTruststore = retiredOnlyTruststorePath;
                assertThatThrownBy(() -> {
                    try (AdminClient retiredOnly = AdminClient.create(sslAdminConfig(bootstrap, rejectedTruststore))) {
                        retiredOnly.describeCluster().nodes().get(10, TimeUnit.SECONDS);
                    }
                }).isInstanceOfAny(ExecutionException.class, KafkaException.class, TimeoutException.class);
            }
        } finally {
            retired.delete();
            current.delete();
            deleteQuietly(keystorePath);
            deleteQuietly(dualTruststorePath);
            deleteQuietly(retiredOnlyTruststorePath);
        }
    }

    private static GenericContainer<?> newKafkaSslContainer(int hostPort, Path keystorePath) throws Exception {
        byte[] keystoreBytes = Files.readAllBytes(keystorePath);
        return new GenericContainer<>(KAFKA_IMAGE)
                .withExposedPorts(9093)
                .withCreateContainerCmdModifier(cmd -> cmd.withHostConfig(
                        HostConfig.newHostConfig().withPortBindings(
                                new PortBinding(Ports.Binding.bindPort(hostPort), new ExposedPort(9093)))))
                .withCopyToContainer(Transferable.of(keystoreBytes), "/etc/kafka/secrets/kafka.keystore.p12")
                .withEnv("KAFKA_NODE_ID", "1")
                .withEnv("KAFKA_PROCESS_ROLES", "broker,controller")
                .withEnv("KAFKA_CONTROLLER_QUORUM_VOTERS", "1@localhost:29093")
                .withEnv("KAFKA_CONTROLLER_LISTENER_NAMES", "CONTROLLER")
                .withEnv("KAFKA_INTER_BROKER_LISTENER_NAME", "INTERNAL")
                .withEnv("KAFKA_LISTENER_SECURITY_PROTOCOL_MAP",
                        "CONTROLLER:PLAINTEXT,INTERNAL:PLAINTEXT,EXTERNAL:SSL")
                .withEnv("KAFKA_LISTENERS",
                        "CONTROLLER://0.0.0.0:29093,INTERNAL://0.0.0.0:29092,EXTERNAL://0.0.0.0:9093")
                .withEnv("KAFKA_ADVERTISED_LISTENERS",
                        "INTERNAL://localhost:29092,EXTERNAL://localhost:" + hostPort)
                .withEnv("KAFKA_SSL_KEYSTORE_LOCATION", "/etc/kafka/secrets/kafka.keystore.p12")
                .withEnv("KAFKA_SSL_KEYSTORE_PASSWORD", KEYSTORE_PASSWORD)
                .withEnv("KAFKA_SSL_KEY_PASSWORD", KEYSTORE_PASSWORD)
                .withEnv("KAFKA_SSL_KEYSTORE_TYPE", "PKCS12")
                .withEnv("KAFKA_SSL_CLIENT_AUTH", "none")
                .withEnv("KAFKA_SSL_ENDPOINT_IDENTIFICATION_ALGORITHM", "HTTPS")
                .withEnv("KAFKA_OFFSETS_TOPIC_REPLICATION_FACTOR", "1")
                .withEnv("KAFKA_TRANSACTION_STATE_LOG_REPLICATION_FACTOR", "1")
                .withEnv("KAFKA_TRANSACTION_STATE_LOG_MIN_ISR", "1")
                .withEnv("KAFKA_GROUP_INITIAL_REBALANCE_DELAY_MS", "0")
                .waitingFor(org.testcontainers.containers.wait.strategy.Wait
                        .forLogMessage(".*Kafka Server started.*\\n", 1)
                        .withStartupTimeout(Duration.ofMinutes(2)));
    }

    private static Properties sslAdminConfig(String bootstrap, Path truststorePath) {
        Properties properties = new Properties();
        properties.put(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrap);
        properties.put(AdminClientConfig.SECURITY_PROTOCOL_CONFIG, "SSL");
        properties.put("ssl.truststore.location", truststorePath.toAbsolutePath().toString());
        properties.put("ssl.truststore.password", KEYSTORE_PASSWORD);
        properties.put("ssl.truststore.type", "PKCS12");
        properties.put("ssl.endpoint.identification.algorithm", "HTTPS");
        properties.put(AdminClientConfig.REQUEST_TIMEOUT_MS_CONFIG, "10000");
        properties.put(AdminClientConfig.DEFAULT_API_TIMEOUT_MS_CONFIG, "15000");
        return properties;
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
                "-subj", "/CN=VoltGridKafkaTestCA",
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

    private static Path writePkcs12KeyStore(SelfSignedCertificate certificate) throws Exception {
        KeyStore keyStore = KeyStore.getInstance("PKCS12");
        keyStore.load(null, null);
        keyStore.setKeyEntry(
                "server",
                certificate.key(),
                KEYSTORE_PASSWORD.toCharArray(),
                new Certificate[]{certificate.cert()}
        );
        return storeKeyStore(keyStore, "voltgrid-kafka-keystore-");
    }

    private static Path writePkcs12TrustStore(SelfSignedCertificate... certificates) throws Exception {
        KeyStore trustStore = KeyStore.getInstance("PKCS12");
        trustStore.load(null, null);
        for (int index = 0; index < certificates.length; index++) {
            trustStore.setCertificateEntry("server-" + index, certificates[index].cert());
        }
        return storeKeyStore(trustStore, "voltgrid-kafka-truststore-");
    }

    private static Path writePkcs12KeyStoreFromPem(Path certificatePem, Path privateKeyPem) throws Exception {
        Certificate certificate = loadCertificate(certificatePem);
        PrivateKey privateKey = loadPrivateKey(privateKeyPem);
        KeyStore keyStore = KeyStore.getInstance("PKCS12");
        keyStore.load(null, null);
        keyStore.setKeyEntry(
                "server",
                privateKey,
                KEYSTORE_PASSWORD.toCharArray(),
                new Certificate[]{certificate}
        );
        return storeKeyStore(keyStore, "voltgrid-kafka-expired-keystore-");
    }

    private static Path writePkcs12TrustStoreFromPem(Path certificatePem) throws Exception {
        KeyStore trustStore = KeyStore.getInstance("PKCS12");
        trustStore.load(null, null);
        trustStore.setCertificateEntry("ca", loadCertificate(certificatePem));
        return storeKeyStore(trustStore, "voltgrid-kafka-ca-truststore-");
    }

    private static Path storeKeyStore(KeyStore keyStore, String prefix) throws Exception {
        Path path = Files.createTempFile(prefix, ".p12");
        try (OutputStream output = Files.newOutputStream(path)) {
            keyStore.store(output, KEYSTORE_PASSWORD.toCharArray());
        }
        return path;
    }

    private static Certificate loadCertificate(Path pem) throws Exception {
        try (var input = Files.newInputStream(pem)) {
            return CertificateFactory.getInstance("X.509").generateCertificate(input);
        }
    }

    private static PrivateKey loadPrivateKey(Path pem) throws Exception {
        String content = Files.readString(pem, StandardCharsets.US_ASCII)
                .replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replaceAll("\\s", "");
        byte[] decoded = Base64.getDecoder().decode(content);
        return KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(decoded));
    }

    private static int freePort() throws Exception {
        try (ServerSocket socket = new ServerSocket(0)) {
            socket.setReuseAddress(true);
            return socket.getLocalPort();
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
