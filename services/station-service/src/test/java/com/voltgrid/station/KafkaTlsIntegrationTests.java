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
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.time.Duration;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Local Kafka TLS wire matrix for VG-203 residual transport acceptance (Refs #5).
 * Trusted SSL bootstrap succeeds; plaintext and untrusted CA clients fail.
 */
class KafkaTlsIntegrationTests {

    private static final String KEYSTORE_PASSWORD = "voltgrid-kafka-fixture";
    private static final DockerImageName KAFKA_IMAGE = DockerImageName.parse("apache/kafka:4.2.1");

    @Test
    void verifiesKafkaTlsAndRejectsInsecureClients() throws Exception {
        assertThat(ProductionSecurityConfiguration.isSecureKafkaProtocol("SSL")).isTrue();
        assertThat(ProductionSecurityConfiguration.isSecureKafkaProtocol("PLAINTEXT")).isFalse();

        SelfSignedCertificate serverCertificate = new SelfSignedCertificate("localhost");
        SelfSignedCertificate untrustedCertificate = new SelfSignedCertificate("localhost");
        Path keystorePath = null;
        Path truststorePath = null;
        Path untrustedTruststorePath = null;
        try {
            keystorePath = writePkcs12KeyStore(serverCertificate);
            truststorePath = writePkcs12TrustStore(serverCertificate);
            untrustedTruststorePath = writePkcs12TrustStore(untrustedCertificate);

            int hostPort = freePort();
            try (GenericContainer<?> kafka = newKafkaSslContainer(hostPort, keystorePath)) {
                kafka.start();

                String bootstrap = "localhost:" + hostPort;
                try (AdminClient trusted = AdminClient.create(sslAdminConfig(bootstrap, truststorePath))) {
                    assertThat(trusted.describeCluster().nodes().get(30, TimeUnit.SECONDS)).isNotEmpty();
                }

                assertThatThrownBy(() -> {
                    try (AdminClient plaintext = AdminClient.create(Map.of(
                            AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrap,
                            AdminClientConfig.SECURITY_PROTOCOL_CONFIG, "PLAINTEXT",
                            AdminClientConfig.REQUEST_TIMEOUT_MS_CONFIG, "3000",
                            AdminClientConfig.DEFAULT_API_TIMEOUT_MS_CONFIG, "3000"
                    ))) {
                        plaintext.describeCluster().nodes().get(5, TimeUnit.SECONDS);
                    }
                }).isInstanceOfAny(ExecutionException.class, KafkaException.class, TimeoutException.class);

                Path rejectedTruststore = untrustedTruststorePath;
                assertThatThrownBy(() -> {
                    try (AdminClient untrusted = AdminClient.create(sslAdminConfig(bootstrap, rejectedTruststore))) {
                        untrusted.describeCluster().nodes().get(10, TimeUnit.SECONDS);
                    }
                }).isInstanceOfAny(ExecutionException.class, KafkaException.class, TimeoutException.class);
            }
        } finally {
            serverCertificate.delete();
            untrustedCertificate.delete();
            deleteQuietly(keystorePath);
            deleteQuietly(truststorePath);
            deleteQuietly(untrustedTruststorePath);
        }
    }

    private static GenericContainer<?> newKafkaSslContainer(int hostPort, Path keystorePath) throws Exception {
        byte[] keystoreBytes = Files.readAllBytes(keystorePath);
        GenericContainer<?> kafka = new GenericContainer<>(KAFKA_IMAGE)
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
        return kafka;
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

    private static Path writePkcs12KeyStore(SelfSignedCertificate certificate) throws Exception {
        KeyStore keyStore = KeyStore.getInstance("PKCS12");
        keyStore.load(null, null);
        keyStore.setKeyEntry(
                "server",
                certificate.key(),
                KEYSTORE_PASSWORD.toCharArray(),
                new java.security.cert.Certificate[]{certificate.cert()}
        );
        Path path = Files.createTempFile("voltgrid-kafka-keystore-", ".p12");
        try (OutputStream output = Files.newOutputStream(path)) {
            keyStore.store(output, KEYSTORE_PASSWORD.toCharArray());
        }
        return path;
    }

    private static Path writePkcs12TrustStore(SelfSignedCertificate certificate) throws Exception {
        KeyStore trustStore = KeyStore.getInstance("PKCS12");
        trustStore.load(null, null);
        trustStore.setCertificateEntry("server", certificate.cert());
        Path path = Files.createTempFile("voltgrid-kafka-truststore-", ".p12");
        try (OutputStream output = Files.newOutputStream(path)) {
            trustStore.store(output, KEYSTORE_PASSWORD.toCharArray());
        }
        return path;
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
}
