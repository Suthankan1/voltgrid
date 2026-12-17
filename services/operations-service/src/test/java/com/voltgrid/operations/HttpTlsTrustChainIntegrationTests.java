package com.voltgrid.operations;

import com.sun.net.httpserver.HttpsConfigurator;
import com.sun.net.httpserver.HttpsServer;
import org.junit.jupiter.api.Test;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLHandshakeException;
import javax.net.ssl.TrustManagerFactory;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * HTTP/TLS trust-chain and dual-trust rotation wire matrix for ENG-203-02 / ENG-203-09
 * / VG-203 (Refs #593 / #601 / #5).
 *
 * <p>Covers trusted CA + matching hostname success plus wrong CA, wrong hostname,
 * expired leaf, plaintext rejection, and overlapping-trust rotation against an
 * HTTPS-only listener.
 */
class HttpTlsTrustChainIntegrationTests {

    @Test
    void verifiesHttpTlsTrustChainOnTheWire() throws Exception {
        Path workDir = Files.createTempDirectory("voltgrid-http-tls-");
        Path caCert = workDir.resolve("ca.crt");
        Path caKey = workDir.resolve("ca.key");
        Path serverCert = workDir.resolve("server.crt");
        Path serverKey = workDir.resolve("server.key");
        Path untrustedCaCert = workDir.resolve("untrusted-ca.crt");
        Path untrustedCaKey = workDir.resolve("untrusted-ca.key");
        Path expiredCert = workDir.resolve("expired.crt");
        Path expiredKey = workDir.resolve("expired.key");
        HttpsServer trustedServer = null;
        HttpsServer expiredServer = null;
        try {
            generateCa(caCert, caKey, "VoltGridHttpTlsCA");
            generateCaSignedLeaf(caCert, caKey, serverCert, serverKey, "localhost", "365");
            generateCa(untrustedCaCert, untrustedCaKey, "VoltGridHttpTlsUntrustedCA");
            generateCaSignedExpiredLeaf(caCert, caKey, expiredCert, expiredKey, "localhost");

            trustedServer = startHttpsServer(serverCert, serverKey);
            int trustedPort = trustedServer.getAddress().getPort();

            HttpResponse<String> trusted = get(
                    "https://localhost:" + trustedPort + "/health",
                    clientTrusting(caCert));
            assertThat(trusted.statusCode()).isEqualTo(200);
            assertThat(trusted.body()).isEqualTo("ok");

            assertThatThrownBy(() -> get(
                    "https://localhost:" + trustedPort + "/health",
                    clientTrusting(untrustedCaCert)))
                    .isInstanceOf(SSLHandshakeException.class);

            assertThatThrownBy(() -> get(
                    "https://127.0.0.1:" + trustedPort + "/health",
                    clientTrusting(caCert)))
                    .isInstanceOf(SSLHandshakeException.class)
                    .hasMessageContaining("No subject alternative names matching IP address 127.0.0.1");

            expiredServer = startHttpsServer(expiredCert, expiredKey);
            int expiredPort = expiredServer.getAddress().getPort();
            assertThatThrownBy(() -> get(
                    "https://localhost:" + expiredPort + "/health",
                    clientTrusting(caCert)))
                    .isInstanceOf(SSLHandshakeException.class);

            assertThatThrownBy(() -> get(
                    "http://localhost:" + trustedPort + "/health",
                    HttpClient.newHttpClient()))
                    .isInstanceOf(IOException.class);

            assertThat(ProductionSecurityConfiguration.isSecureKafkaProtocol("SSL")).isTrue();
            assertThatThrownBy(() -> new ProductionSecurityConfiguration(
                    true,
                    "https://idp.voltgrid.internal/realms/voltgrid",
                    "https://idp.voltgrid.internal/realms/voltgrid/protocol/openid-connect/certs",
                    "http://station.voltgrid.internal:8080",
                    "jdbc:postgresql://db.voltgrid.internal:5432/voltgrid_operations?sslmode=verify-full",
                    String.join("-", "prod", "fixture", "operations", "db", "credential"),
                    "SSL"
            )).isInstanceOf(IllegalStateException.class);
        } finally {
            stopQuietly(trustedServer);
            stopQuietly(expiredServer);
            deleteRecursively(workDir);
        }
    }

    @Test
    void acceptsRotatedLeafWhenTrustBundleContainsOldAndNewCas() throws Exception {
        Path workDir = Files.createTempDirectory("voltgrid-http-dual-trust-");
        Path retiredCaCert = workDir.resolve("retired-ca.crt");
        Path retiredCaKey = workDir.resolve("retired-ca.key");
        Path currentCaCert = workDir.resolve("current-ca.crt");
        Path currentCaKey = workDir.resolve("current-ca.key");
        Path currentLeafCert = workDir.resolve("current-leaf.crt");
        Path currentLeafKey = workDir.resolve("current-leaf.key");
        Path dualTrust = workDir.resolve("dual-trust.pem");
        Path retiredOnly = workDir.resolve("retired-only.pem");
        HttpsServer server = null;
        try {
            generateCa(retiredCaCert, retiredCaKey, "VoltGridHttpRetiredCA");
            generateCa(currentCaCert, currentCaKey, "VoltGridHttpCurrentCA");
            generateCaSignedLeaf(currentCaCert, currentCaKey, currentLeafCert, currentLeafKey, "localhost", "365");
            Files.writeString(
                    dualTrust,
                    Files.readString(retiredCaCert, StandardCharsets.US_ASCII)
                            + Files.readString(currentCaCert, StandardCharsets.US_ASCII),
                    StandardCharsets.US_ASCII
            );
            Files.writeString(
                    retiredOnly,
                    Files.readString(retiredCaCert, StandardCharsets.US_ASCII),
                    StandardCharsets.US_ASCII
            );

            server = startHttpsServer(currentLeafCert, currentLeafKey);
            int port = server.getAddress().getPort();

            HttpResponse<String> accepted = get(
                    "https://localhost:" + port + "/health",
                    clientTrusting(dualTrust));
            assertThat(accepted.statusCode()).isEqualTo(200);
            assertThat(accepted.body()).isEqualTo("ok");

            assertThatThrownBy(() -> get(
                    "https://localhost:" + port + "/health",
                    clientTrusting(retiredOnly)))
                    .isInstanceOf(SSLHandshakeException.class);
        } finally {
            stopQuietly(server);
            deleteRecursively(workDir);
        }
    }

    private static HttpResponse<String> get(String uri, HttpClient client) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(uri))
                .timeout(Duration.ofSeconds(5))
                .GET()
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private static HttpClient clientTrusting(Path trustPem) throws Exception {
        SSLContext sslContext = sslContextTrusting(trustPem);
        return HttpClient.newBuilder()
                .sslContext(sslContext)
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    private static HttpsServer startHttpsServer(Path certificatePem, Path privateKeyPem) throws Exception {
        SSLContext sslContext = sslContextServing(certificatePem, privateKeyPem);
        HttpsServer server = HttpsServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.setHttpsConfigurator(new HttpsConfigurator(sslContext));
        server.createContext("/health", exchange -> {
            byte[] body = "ok".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "text/plain; charset=utf-8");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream output = exchange.getResponseBody()) {
                output.write(body);
            }
        });
        server.setExecutor(Executors.newCachedThreadPool());
        server.start();
        return server;
    }

    private static SSLContext sslContextServing(Path certificatePem, Path privateKeyPem) throws Exception {
        X509Certificate certificate = readCertificate(certificatePem);
        PrivateKey privateKey = readPrivateKey(privateKeyPem);
        KeyStore keyStore = KeyStore.getInstance("PKCS12");
        keyStore.load(null, null);
        keyStore.setKeyEntry("server", privateKey, new char[0], new Certificate[] {certificate});

        KeyManagerFactory keyManagers = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        keyManagers.init(keyStore, new char[0]);

        SSLContext sslContext = SSLContext.getInstance("TLS");
        sslContext.init(keyManagers.getKeyManagers(), null, null);
        return sslContext;
    }

    private static SSLContext sslContextTrusting(Path trustPem) throws Exception {
        List<X509Certificate> certificates = readCertificates(trustPem);
        KeyStore trustStore = KeyStore.getInstance("PKCS12");
        trustStore.load(null, null);
        for (int i = 0; i < certificates.size(); i++) {
            trustStore.setCertificateEntry("ca-" + i, certificates.get(i));
        }

        TrustManagerFactory trustManagers = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        trustManagers.init(trustStore);

        SSLContext sslContext = SSLContext.getInstance("TLS");
        sslContext.init(null, trustManagers.getTrustManagers(), null);
        return sslContext;
    }

    private static X509Certificate readCertificate(Path pem) throws Exception {
        List<X509Certificate> certificates = readCertificates(pem);
        assertThat(certificates).isNotEmpty();
        return certificates.getFirst();
    }

    private static List<X509Certificate> readCertificates(Path pem) throws Exception {
        try (var input = Files.newInputStream(pem)) {
            List<X509Certificate> certificates = new ArrayList<>();
            for (Certificate certificate : CertificateFactory.getInstance("X.509").generateCertificates(input)) {
                certificates.add((X509Certificate) certificate);
            }
            return certificates;
        }
    }

    private static PrivateKey readPrivateKey(Path pem) throws Exception {
        String body = Files.readString(pem, StandardCharsets.US_ASCII)
                .replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replaceAll("\\s", "");
        byte[] decoded = Base64.getDecoder().decode(body);
        return KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(decoded));
    }

    private static void generateCa(Path certificate, Path privateKey, String commonName) throws Exception {
        runOpenssl(
                "req", "-x509", "-newkey", "rsa:2048", "-nodes",
                "-keyout", privateKey.toAbsolutePath().toString(),
                "-out", certificate.toAbsolutePath().toString(),
                "-subj", "/CN=" + commonName,
                "-days", "3650"
        );
    }

    private static void generateCaSignedLeaf(
            Path caCertificate,
            Path caPrivateKey,
            Path leafCertificate,
            Path leafPrivateKey,
            String host,
            String days
    ) throws Exception {
        Path csr = leafCertificate.resolveSibling(leafCertificate.getFileName() + ".csr");
        runOpenssl(
                "req", "-newkey", "rsa:2048", "-nodes",
                "-keyout", leafPrivateKey.toAbsolutePath().toString(),
                "-out", csr.toAbsolutePath().toString(),
                "-subj", "/CN=" + host,
                "-addext", "subjectAltName=DNS:" + host
        );
        runOpenssl(
                "x509", "-req",
                "-in", csr.toAbsolutePath().toString(),
                "-CA", caCertificate.toAbsolutePath().toString(),
                "-CAkey", caPrivateKey.toAbsolutePath().toString(),
                "-CAcreateserial",
                "-out", leafCertificate.toAbsolutePath().toString(),
                "-days", days,
                "-copy_extensions", "copy"
        );
    }

    private static void generateCaSignedExpiredLeaf(
            Path caCertificate,
            Path caPrivateKey,
            Path leafCertificate,
            Path leafPrivateKey,
            String host
    ) throws Exception {
        // OpenSSL 3.0.13 (documented cloud baseline) lacks `x509 -not_before/-not_after`.
        // Use `openssl ca -startdate/-enddate`, which is available on that toolchain.
        Path workDir = leafCertificate.getParent();
        Path caDir = Files.createDirectories(workDir.resolve("demoCA"));
        Files.createDirectories(caDir.resolve("newcerts"));
        Path index = caDir.resolve("index.txt");
        Path serial = caDir.resolve("serial");
        Files.writeString(index, "", StandardCharsets.US_ASCII);
        Files.writeString(serial, "1000\n", StandardCharsets.US_ASCII);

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
                subjectAltName = DNS:%s
                """.formatted(caDir.toAbsolutePath(), host), StandardCharsets.US_ASCII);

        Path csr = leafCertificate.resolveSibling(leafCertificate.getFileName() + ".csr");
        runOpenssl(
                "req", "-newkey", "rsa:2048", "-nodes",
                "-keyout", leafPrivateKey.toAbsolutePath().toString(),
                "-out", csr.toAbsolutePath().toString(),
                "-subj", "/CN=" + host,
                "-addext", "subjectAltName=DNS:" + host
        );
        runOpenssl(
                "ca", "-batch",
                "-config", config.toAbsolutePath().toString(),
                "-cert", caCertificate.toAbsolutePath().toString(),
                "-keyfile", caPrivateKey.toAbsolutePath().toString(),
                "-in", csr.toAbsolutePath().toString(),
                "-out", leafCertificate.toAbsolutePath().toString(),
                "-startdate", "20200101000000Z",
                "-enddate", "20200102000000Z",
                "-extensions", "v3_server"
        );
    }

    private static void runOpenssl(String... args) throws Exception {
        List<String> command = new ArrayList<>();
        command.add("openssl");
        command.addAll(List.of(args));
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

    private static void stopQuietly(HttpsServer server) {
        if (server != null) {
            server.stop(0);
        }
    }

    private static void deleteRecursively(Path root) throws IOException {
        if (root == null || !Files.exists(root)) {
            return;
        }
        try (var walk = Files.walk(root)) {
            walk.sorted((a, b) -> b.compareTo(a)).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {
                    // best-effort cleanup
                }
            });
        }
    }
}
