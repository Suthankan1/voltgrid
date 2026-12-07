package com.voltgrid.station;

import com.github.dockerjava.api.model.ExposedPort;
import com.github.dockerjava.api.model.HostConfig;
import com.github.dockerjava.api.model.PortBinding;
import com.github.dockerjava.api.model.Ports;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.KafkaException;
import org.apache.kafka.common.acl.AccessControlEntry;
import org.apache.kafka.common.acl.AclBinding;
import org.apache.kafka.common.acl.AclOperation;
import org.apache.kafka.common.acl.AclPermissionType;
import org.apache.kafka.common.errors.TopicAuthorizationException;
import org.apache.kafka.common.resource.PatternType;
import org.apache.kafka.common.resource.ResourcePattern;
import org.apache.kafka.common.resource.ResourceType;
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
import java.util.Collection;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Kafka TLS authentication matrix for ENG-203-05 / VG-203 (Refs #597 / #5):
 * mutual TLS client auth, unauthorized topic ACL denial, and broker outage recovery.
 */
class KafkaTlsAuthenticationMatrixIntegrationTests {

    private static final String KEYSTORE_PASSWORD = "voltgrid-kafka-fixture";
    private static final DockerImageName KAFKA_IMAGE = DockerImageName.parse("apache/kafka:4.2.1");
    private static final String TOPIC = "voltgrid.eng20305.authorized";

    @Test
    void requiresMutualTlsAndRejectsUnauthorizedTopicAccess() throws Exception {
        Path workDir = Files.createTempDirectory("voltgrid-kafka-mtls-");
        Path caCert = workDir.resolve("ca.crt");
        Path caKey = workDir.resolve("ca.key");
        Path serverCert = workDir.resolve("server.crt");
        Path serverKey = workDir.resolve("server.key");
        Path allowedCert = workDir.resolve("allowed.crt");
        Path allowedKey = workDir.resolve("allowed.key");
        Path deniedCert = workDir.resolve("denied.crt");
        Path deniedKey = workDir.resolve("denied.key");
        Path foreignCaCert = workDir.resolve("foreign-ca.crt");
        Path foreignCaKey = workDir.resolve("foreign-ca.key");
        Path foreignClientCert = workDir.resolve("foreign-client.crt");
        Path foreignClientKey = workDir.resolve("foreign-client.key");

        Path brokerKeystore = null;
        Path brokerTruststore = null;
        Path clientTruststore = null;
        Path allowedKeystore = null;
        Path deniedKeystore = null;
        Path foreignKeystore = null;
        try {
            generateCa(caCert, caKey, "VoltGridKafkaMtlsCA");
            generateLeaf(caCert, caKey, serverCert, serverKey, "localhost", "serverAuth", workDir, "server");
            generateLeaf(caCert, caKey, allowedCert, allowedKey, "allowed", "clientAuth", workDir, "allowed");
            generateLeaf(caCert, caKey, deniedCert, deniedKey, "denied", "clientAuth", workDir, "denied");
            generateCa(foreignCaCert, foreignCaKey, "VoltGridForeignCA");
            generateLeaf(
                    foreignCaCert,
                    foreignCaKey,
                    foreignClientCert,
                    foreignClientKey,
                    "foreign",
                    "clientAuth",
                    workDir,
                    "foreign"
            );

            brokerKeystore = writePkcs12KeyStoreFromPem(serverCert, serverKey);
            brokerTruststore = writePkcs12TrustStoreFromPem(caCert);
            clientTruststore = writePkcs12TrustStoreFromPem(caCert);
            allowedKeystore = writePkcs12KeyStoreFromPem(allowedCert, allowedKey);
            deniedKeystore = writePkcs12KeyStoreFromPem(deniedCert, deniedKey);
            foreignKeystore = writePkcs12KeyStoreFromPem(foreignClientCert, foreignClientKey);

            int hostPort = freePort();
            try (GenericContainer<?> kafka = newMutualTlsAclKafka(hostPort, brokerKeystore, brokerTruststore)) {
                kafka.start();
                String bootstrap = "localhost:" + hostPort;

                try (AdminClient allowed = AdminClient.create(mtlsAdminConfig(
                        bootstrap, clientTruststore, allowedKeystore))) {
                    assertThat(allowed.describeCluster().nodes().get(30, TimeUnit.SECONDS)).isNotEmpty();
                    allowed.createTopics(List.of(new NewTopic(TOPIC, 1, (short) 1))).all().get(30, TimeUnit.SECONDS);
                    grantTopicAcls(allowed, "User:CN=allowed", TOPIC);
                    // Let the denied principal complete mTLS and cluster describe, but not topic access.
                    grantClusterDescribeAcl(allowed, "User:CN=denied");
                    assertThat(allowed.describeTopics(List.of(TOPIC)).allTopicNames().get(30, TimeUnit.SECONDS))
                            .containsKey(TOPIC);
                }

                Path trust = clientTruststore;
                Path deniedStore = deniedKeystore;
                try (AdminClient denied = AdminClient.create(mtlsAdminConfig(bootstrap, trust, deniedStore))) {
                    assertThat(denied.describeCluster().nodes().get(30, TimeUnit.SECONDS))
                            .as("denied principal must authenticate over mTLS before ACL evaluation")
                            .isNotEmpty();
                    assertThatThrownBy(() ->
                            denied.describeTopics(List.of(TOPIC)).allTopicNames().get(15, TimeUnit.SECONDS))
                            .isInstanceOf(ExecutionException.class)
                            .hasCauseInstanceOf(TopicAuthorizationException.class);
                }

                Path foreignStore = foreignKeystore;
                assertThatThrownBy(() -> {
                    try (AdminClient foreign = AdminClient.create(mtlsAdminConfig(bootstrap, trust, foreignStore))) {
                        foreign.describeCluster().nodes().get(10, TimeUnit.SECONDS);
                    }
                }).isInstanceOfAny(ExecutionException.class, KafkaException.class, TimeoutException.class);

                Path allowedStore = allowedKeystore;
                assertThatThrownBy(() -> {
                    try (AdminClient missingClient = AdminClient.create(sslTrustOnlyConfig(bootstrap, trust))) {
                        missingClient.describeCluster().nodes().get(10, TimeUnit.SECONDS);
                    }
                }).isInstanceOfAny(ExecutionException.class, KafkaException.class, TimeoutException.class);

                // Keep allowed path green after ACL grant for evidence of recoverability of authz matrix.
                try (AdminClient allowed = AdminClient.create(mtlsAdminConfig(bootstrap, trust, allowedStore))) {
                    assertThat(allowed.describeTopics(List.of(TOPIC)).allTopicNames().get(30, TimeUnit.SECONDS))
                            .containsKey(TOPIC);
                }
            }
        } finally {
            deleteQuietly(brokerKeystore);
            deleteQuietly(brokerTruststore);
            deleteQuietly(clientTruststore);
            deleteQuietly(allowedKeystore);
            deleteQuietly(deniedKeystore);
            deleteQuietly(foreignKeystore);
            deleteRecursively(workDir);
        }
    }

    @Test
    void recoversTrustedSslAdminClientAfterBrokerOutage() throws Exception {
        Path workDir = Files.createTempDirectory("voltgrid-kafka-outage-");
        Path caCert = workDir.resolve("ca.crt");
        Path caKey = workDir.resolve("ca.key");
        Path serverCert = workDir.resolve("server.crt");
        Path serverKey = workDir.resolve("server.key");
        Path keystorePath = null;
        Path truststorePath = null;
        try {
            generateCa(caCert, caKey, "VoltGridKafkaOutageCA");
            generateLeaf(caCert, caKey, serverCert, serverKey, "localhost", "serverAuth", workDir, "server");
            keystorePath = writePkcs12KeyStoreFromPem(serverCert, serverKey);
            truststorePath = writePkcs12TrustStoreFromPem(caCert);

            int hostPort = freePort();
            try (GenericContainer<?> kafka = newServerTlsKafka(hostPort, keystorePath)) {
                kafka.start();
                String bootstrap = "localhost:" + hostPort;

                try (AdminClient client = AdminClient.create(sslTrustOnlyConfig(bootstrap, truststorePath))) {
                    assertThat(client.describeCluster().nodes().get(30, TimeUnit.SECONDS)).isNotEmpty();

                    kafka.getDockerClient().pauseContainerCmd(kafka.getContainerId()).exec();
                    try {
                        assertThatThrownBy(() ->
                                client.describeCluster().nodes().get(5, TimeUnit.SECONDS))
                                .isInstanceOfAny(
                                        ExecutionException.class,
                                        KafkaException.class,
                                        TimeoutException.class);
                    } finally {
                        kafka.getDockerClient().unpauseContainerCmd(kafka.getContainerId()).exec();
                    }

                    assertThat(client.describeCluster().nodes().get(45, TimeUnit.SECONDS))
                            .as("same SSL AdminClient must recover after broker unpause")
                            .isNotEmpty();
                }
            }
        } finally {
            deleteQuietly(keystorePath);
            deleteQuietly(truststorePath);
            deleteRecursively(workDir);
        }
    }

    private static void grantTopicAcls(AdminClient admin, String principal, String topic) throws Exception {
        Collection<AclBinding> bindings = List.of(
                topicAcl(topic, principal, AclOperation.DESCRIBE),
                topicAcl(topic, principal, AclOperation.READ),
                topicAcl(topic, principal, AclOperation.WRITE),
                topicAcl(topic, principal, AclOperation.CREATE)
        );
        admin.createAcls(bindings).all().get(30, TimeUnit.SECONDS);
    }

    private static void grantClusterDescribeAcl(AdminClient admin, String principal) throws Exception {
        AclBinding binding = new AclBinding(
                new ResourcePattern(ResourceType.CLUSTER, "kafka-cluster", PatternType.LITERAL),
                new AccessControlEntry(principal, "*", AclOperation.DESCRIBE, AclPermissionType.ALLOW)
        );
        admin.createAcls(List.of(binding)).all().get(30, TimeUnit.SECONDS);
    }

    private static AclBinding topicAcl(String topic, String principal, AclOperation operation) {
        return new AclBinding(
                new ResourcePattern(ResourceType.TOPIC, topic, PatternType.LITERAL),
                new AccessControlEntry(principal, "*", operation, AclPermissionType.ALLOW)
        );
    }

    private static GenericContainer<?> newMutualTlsAclKafka(
            int hostPort,
            Path keystorePath,
            Path truststorePath
    ) throws Exception {
        byte[] keystoreBytes = Files.readAllBytes(keystorePath);
        byte[] truststoreBytes = Files.readAllBytes(truststorePath);
        return new GenericContainer<>(KAFKA_IMAGE)
                .withExposedPorts(9093)
                .withCreateContainerCmdModifier(cmd -> cmd.withHostConfig(
                        HostConfig.newHostConfig().withPortBindings(
                                new PortBinding(Ports.Binding.bindPort(hostPort), new ExposedPort(9093)))))
                .withCopyToContainer(Transferable.of(keystoreBytes), "/etc/kafka/secrets/kafka.keystore.p12")
                .withCopyToContainer(Transferable.of(truststoreBytes), "/etc/kafka/secrets/kafka.truststore.p12")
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
                .withEnv("KAFKA_SSL_TRUSTSTORE_LOCATION", "/etc/kafka/secrets/kafka.truststore.p12")
                .withEnv("KAFKA_SSL_TRUSTSTORE_PASSWORD", KEYSTORE_PASSWORD)
                .withEnv("KAFKA_SSL_TRUSTSTORE_TYPE", "PKCS12")
                .withEnv("KAFKA_SSL_CLIENT_AUTH", "required")
                .withEnv("KAFKA_SSL_ENDPOINT_IDENTIFICATION_ALGORITHM", "HTTPS")
                .withEnv("KAFKA_AUTHORIZER_CLASS_NAME",
                        "org.apache.kafka.metadata.authorizer.StandardAuthorizer")
                .withEnv("KAFKA_ALLOW_EVERYONE_IF_NO_ACL_FOUND", "false")
                // Combined broker/controller uses plaintext CONTROLLER/INTERNAL listeners as
                // User:ANONYMOUS; keep that principal privileged so KRaft can register while
                // EXTERNAL SSL clients still require mTLS + ACL/super-user rights.
                .withEnv("KAFKA_SUPER_USERS", "User:CN=allowed;User:ANONYMOUS")
                .withEnv("KAFKA_OFFSETS_TOPIC_REPLICATION_FACTOR", "1")
                .withEnv("KAFKA_TRANSACTION_STATE_LOG_REPLICATION_FACTOR", "1")
                .withEnv("KAFKA_TRANSACTION_STATE_LOG_MIN_ISR", "1")
                .withEnv("KAFKA_GROUP_INITIAL_REBALANCE_DELAY_MS", "0")
                .waitingFor(org.testcontainers.containers.wait.strategy.Wait
                        .forLogMessage(".*Kafka Server started.*\\n", 1)
                        .withStartupTimeout(Duration.ofMinutes(2)));
    }

    private static GenericContainer<?> newServerTlsKafka(int hostPort, Path keystorePath) throws Exception {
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

    private static Properties mtlsAdminConfig(String bootstrap, Path truststorePath, Path keystorePath) {
        Properties properties = sslTrustOnlyConfig(bootstrap, truststorePath);
        properties.put("ssl.keystore.location", keystorePath.toAbsolutePath().toString());
        properties.put("ssl.keystore.password", KEYSTORE_PASSWORD);
        properties.put("ssl.keystore.type", "PKCS12");
        properties.put("ssl.key.password", KEYSTORE_PASSWORD);
        return properties;
    }

    private static Properties sslTrustOnlyConfig(String bootstrap, Path truststorePath) {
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

    private static void generateCa(Path caCertificate, Path caPrivateKey, String commonName) throws Exception {
        runOpenssl(
                "req", "-x509", "-newkey", "rsa:2048", "-nodes",
                "-keyout", caPrivateKey.toAbsolutePath().toString(),
                "-out", caCertificate.toAbsolutePath().toString(),
                "-subj", "/CN=" + commonName,
                "-days", "3650"
        );
    }

    private static void generateLeaf(
            Path caCertificate,
            Path caPrivateKey,
            Path leafCertificate,
            Path leafPrivateKey,
            String commonName,
            String extendedKeyUsage,
            Path workDir,
            String label
    ) throws Exception {
        Path caDir = Files.createDirectories(workDir.resolve("demoCA-" + label));
        Files.createDirectories(caDir.resolve("newcerts"));
        Files.writeString(caDir.resolve("index.txt"), "", StandardCharsets.US_ASCII);
        Files.writeString(caDir.resolve("serial"), "1000\n", StandardCharsets.US_ASCII);

        Path config = workDir.resolve("openssl-" + label + ".cnf");
        String san = "localhost".equals(commonName) ? "DNS:localhost" : "DNS:localhost,DNS:" + commonName;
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
                [ v3_leaf ]
                basicConstraints = CA:FALSE
                keyUsage = digitalSignature,keyEncipherment
                extendedKeyUsage = %s
                subjectAltName = %s
                """.formatted(caDir.toAbsolutePath(), extendedKeyUsage, san), StandardCharsets.US_ASCII);

        Path csr = leafCertificate.resolveSibling(label + ".csr");
        runOpenssl(
                "req", "-newkey", "rsa:2048", "-nodes",
                "-keyout", leafPrivateKey.toAbsolutePath().toString(),
                "-out", csr.toAbsolutePath().toString(),
                "-subj", "/CN=" + commonName,
                "-addext", "subjectAltName=" + san
        );

        runOpenssl(
                "ca", "-batch",
                "-config", config.toAbsolutePath().toString(),
                "-cert", caCertificate.toAbsolutePath().toString(),
                "-keyfile", caPrivateKey.toAbsolutePath().toString(),
                "-in", csr.toAbsolutePath().toString(),
                "-out", leafCertificate.toAbsolutePath().toString(),
                "-days", "365",
                "-extensions", "v3_leaf"
        );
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

    private static Path writePkcs12KeyStoreFromPem(Path certificatePem, Path privateKeyPem) throws Exception {
        Certificate certificate = loadCertificate(certificatePem);
        PrivateKey privateKey = loadPrivateKey(privateKeyPem);
        KeyStore keyStore = KeyStore.getInstance("PKCS12");
        keyStore.load(null, null);
        keyStore.setKeyEntry(
                "entry",
                privateKey,
                KEYSTORE_PASSWORD.toCharArray(),
                new Certificate[]{certificate}
        );
        return storeKeyStore(keyStore, "voltgrid-kafka-keystore-");
    }

    private static Path writePkcs12TrustStoreFromPem(Path certificatePem) throws Exception {
        KeyStore trustStore = KeyStore.getInstance("PKCS12");
        trustStore.load(null, null);
        trustStore.setCertificateEntry("ca", loadCertificate(certificatePem));
        return storeKeyStore(trustStore, "voltgrid-kafka-truststore-");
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
