package com.voltgrid.authorization;

import com.voltgrid.authorization.api.grpc.GrpcAuthorizationService;
import com.voltgrid.authorization.api.grpc.ServiceAuthenticationInterceptor;
import com.voltgrid.authorization.application.AuthorizationDecisionService;
import com.voltgrid.authorization.application.TokenAuthorizationDecision;
import com.voltgrid.contracts.authorization.v1.AuthorizationDecision;
import com.voltgrid.contracts.authorization.v1.AuthorizationServiceGrpc;
import com.voltgrid.contracts.authorization.v1.AuthorizeRequest;
import io.grpc.ManagedChannel;
import io.grpc.Metadata;
import io.grpc.Server;
import io.grpc.ServerInterceptors;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.netty.GrpcSslContexts;
import io.grpc.netty.NettyChannelBuilder;
import io.grpc.netty.NettyServerBuilder;
import io.grpc.stub.MetadataUtils;
import io.netty.handler.ssl.SslContext;
import io.netty.handler.ssl.util.SelfSignedCertificate;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * gRPC certificate expiry and dual-trust rotation cells for VG-203 residual acceptance (Refs #5).
 * Expired self-signed trust anchors are intentionally not used as the negative cell: PKIX does not
 * date-check trust anchors, so expiry uses a valid CA plus an expired CA-signed leaf.
 */
class GrpcTlsCertificateLifecycleIntegrationTests {

    private static final String SERVICE_KEY = "test-station-service-identity-key-32-chars-long!";

    @Test
    void rejectsExpiredServerCertificateOnTheWire() throws Exception {
        Path workDir = Files.createTempDirectory("voltgrid-grpc-expired-");
        Path caCert = workDir.resolve("ca.crt");
        Path caKey = workDir.resolve("ca.key");
        Path serverCertPem = workDir.resolve("server.crt");
        Path serverKeyPem = workDir.resolve("server.key");
        Server server = null;
        try {
            generateCaSignedExpiredLocalhostCertificate(caCert, caKey, serverCertPem, serverKeyPem);

            SslContext serverSsl = GrpcSslContexts.forServer(serverCertPem.toFile(), serverKeyPem.toFile()).build();
            server = startTlsServer(serverSsl);
            int port = server.getPort();

            SslContext clientSsl = GrpcSslContexts.forClient()
                    .trustManager(caCert.toFile())
                    .build();

            assertThatThrownBy(() -> authorizeOverTls(port, clientSsl, "TOKEN-EXPIRED-LEAF"))
                    .isInstanceOf(StatusRuntimeException.class)
                    .satisfies(ex -> {
                        var status = ((StatusRuntimeException) ex).getStatus();
                        assertThat(status.getCode()).isEqualTo(Status.Code.UNAVAILABLE);
                    });
        } finally {
            shutdownQuietly(server);
            deleteRecursively(workDir);
        }
    }

    @Test
    void acceptsRotatedLeafWhenTrustBundleContainsOldAndNewCertificates() throws Exception {
        SelfSignedCertificate retired = new SelfSignedCertificate("localhost");
        SelfSignedCertificate current = new SelfSignedCertificate("localhost");
        Path dualTrust = null;
        Path retiredOnly = null;
        Server server = null;
        try {
            dualTrust = Files.createTempFile("voltgrid-grpc-dual-trust-", ".pem");
            Files.writeString(
                    dualTrust,
                    Files.readString(retired.certificate().toPath())
                            + Files.readString(current.certificate().toPath()),
                    StandardCharsets.US_ASCII
            );
            retiredOnly = Files.createTempFile("voltgrid-grpc-retired-trust-", ".pem");
            Files.writeString(retiredOnly, Files.readString(retired.certificate().toPath()), StandardCharsets.US_ASCII);

            SslContext serverSsl = GrpcSslContexts.forServer(current.certificate(), current.privateKey()).build();
            server = startTlsServer(serverSsl);
            int port = server.getPort();

            SslContext dualClientSsl = GrpcSslContexts.forClient()
                    .trustManager(dualTrust.toFile())
                    .build();
            var accepted = authorizeOverTls(port, dualClientSsl, "TOKEN-DUAL-TRUST");
            assertThat(accepted.getDecision()).isEqualTo(AuthorizationDecision.AUTHORIZATION_DECISION_ACCEPTED);

            SslContext retiredOnlySsl = GrpcSslContexts.forClient()
                    .trustManager(retiredOnly.toFile())
                    .build();
            assertThatThrownBy(() -> authorizeOverTls(port, retiredOnlySsl, "TOKEN-RETIRED-ONLY"))
                    .isInstanceOf(StatusRuntimeException.class)
                    .satisfies(ex -> {
                        var status = ((StatusRuntimeException) ex).getStatus();
                        assertThat(status.getCode()).isEqualTo(Status.Code.UNAVAILABLE);
                    });
        } finally {
            shutdownQuietly(server);
            retired.delete();
            current.delete();
            deleteQuietly(dualTrust);
            deleteQuietly(retiredOnly);
        }
    }

    @Test
    void plaintextClientCannotFallbackAgainstTlsServer() throws Exception {
        SelfSignedCertificate current = new SelfSignedCertificate("localhost");
        Server server = null;
        try {
            SslContext serverSsl = GrpcSslContexts.forServer(current.certificate(), current.privateKey()).build();
            server = startTlsServer(serverSsl);
            int port = server.getPort();

            ManagedChannel channel = NettyChannelBuilder.forAddress("localhost", port)
                    .usePlaintext()
                    .build();
            try {
                var stub = AuthorizationServiceGrpc.newBlockingStub(channel)
                        .withInterceptors(MetadataUtils.newAttachHeadersInterceptor(serviceMetadata()));
                assertThatThrownBy(() -> stub.authorize(
                        AuthorizeRequest.newBuilder()
                                .setStationId("CS001")
                                .setIdToken("TOKEN-PLAINTEXT-FALLBACK")
                                .build()
                )).isInstanceOf(StatusRuntimeException.class)
                        .satisfies(ex -> {
                            var status = ((StatusRuntimeException) ex).getStatus();
                            assertThat(status.getCode()).isIn(Status.Code.UNAVAILABLE, Status.Code.INTERNAL);
                        });
            } finally {
                channel.shutdownNow().awaitTermination(3, TimeUnit.SECONDS);
            }
        } finally {
            shutdownQuietly(server);
            current.delete();
        }
    }

    private static Server startTlsServer(SslContext serverSsl) throws Exception {
        var decisionService = mock(AuthorizationDecisionService.class);
        when(decisionService.authorize(anyString(), anyString(), org.mockito.ArgumentMatchers.any()))
                .thenReturn(TokenAuthorizationDecision.ALLOWED);
        var lifecycleService = mock(com.voltgrid.authorization.application.token.AuthorizationTokenLifecycleService.class);
        var grpcService = new GrpcAuthorizationService(
                decisionService,
                lifecycleService,
                org.mockito.Mockito.mock(com.voltgrid.authorization.application.pnc.PlugAndChargeReadinessService.class),
                org.mockito.Mockito.mock(com.voltgrid.authorization.application.pnc.PlugAndChargeStore.class)
        );
        var authInterceptor = new ServiceAuthenticationInterceptor(true, SERVICE_KEY);

        return NettyServerBuilder.forPort(0)
                .sslContext(serverSsl)
                .addService(ServerInterceptors.intercept(grpcService, authInterceptor))
                .build()
                .start();
    }

    private static com.voltgrid.contracts.authorization.v1.AuthorizeResponse authorizeOverTls(
            int port,
            SslContext clientSsl,
            String token
    ) throws Exception {
        ManagedChannel channel = NettyChannelBuilder.forAddress("localhost", port)
                .sslContext(clientSsl)
                .overrideAuthority("localhost")
                .build();
        try {
            var stub = AuthorizationServiceGrpc.newBlockingStub(channel)
                    .withInterceptors(MetadataUtils.newAttachHeadersInterceptor(serviceMetadata()));
            return stub.authorize(
                    AuthorizeRequest.newBuilder()
                            .setStationId("CS001")
                            .setIdToken(token)
                            .build()
            );
        } finally {
            channel.shutdownNow().awaitTermination(3, TimeUnit.SECONDS);
        }
    }

    private static Metadata serviceMetadata() {
        var metadata = new Metadata();
        metadata.put(ServiceAuthenticationInterceptor.SERVICE_ID_HEADER, "station-service");
        metadata.put(ServiceAuthenticationInterceptor.SERVICE_KEY_HEADER, SERVICE_KEY);
        return metadata;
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

    private static void shutdownQuietly(Server server) throws Exception {
        if (server != null) {
            server.shutdownNow().awaitTermination(5, TimeUnit.SECONDS);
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
