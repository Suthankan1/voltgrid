package com.voltgrid.station.infrastructure.grpc;

import com.voltgrid.contracts.authorization.v1.AssignTokenRequest;
import com.voltgrid.contracts.authorization.v1.AuthorizationDecision;
import com.voltgrid.contracts.authorization.v1.AuthorizationReason;
import com.voltgrid.contracts.authorization.v1.AuthorizationServiceGrpc;
import com.voltgrid.contracts.authorization.v1.AuthorizeRequest;
import com.voltgrid.contracts.authorization.v1.IssueTokenRequest;
import com.voltgrid.contracts.authorization.v1.ListTokensRequest;
import com.voltgrid.contracts.authorization.v1.RevokeTokenRequest;
import com.voltgrid.station.application.AuthorizationClient;
import com.voltgrid.station.application.AuthorizationOutcome;
import com.voltgrid.station.application.AuthorizationReasonCode;
import com.voltgrid.station.application.AuthorizationResult;
import com.voltgrid.station.application.AuthorizationTokenSummary;
import com.voltgrid.station.application.IssuedAuthorizationTokenView;
import com.voltgrid.contracts.authorization.v1.ActivatePlugAndChargeProductionRequest;
import com.voltgrid.contracts.authorization.v1.GetPlugAndChargeCertificateRequest;
import com.voltgrid.contracts.authorization.v1.GetPlugAndChargeStatusRequest;
import com.voltgrid.contracts.authorization.v1.ListPlugAndChargeCertificatesRequest;
import com.voltgrid.contracts.authorization.v1.PlugAndChargeCertificateMessage;
import com.voltgrid.contracts.authorization.v1.RegisterSandboxPlugAndChargeCertificateRequest;
import com.voltgrid.contracts.authorization.v1.RotateSandboxPlugAndChargeCertificateRequest;
import com.voltgrid.station.application.PlugAndChargeActivationDisabledException;
import com.voltgrid.station.application.PlugAndChargeCertificateView;
import com.voltgrid.station.application.PlugAndChargeStatusView;
import java.util.Optional;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Component
public class GrpcAuthorizationClient
        implements AuthorizationClient {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(
                    GrpcAuthorizationClient.class
            );

    private final AuthorizationServiceGrpc.AuthorizationServiceBlockingStub stub;
    private final Duration deadline;

    public GrpcAuthorizationClient(
            AuthorizationServiceGrpc.AuthorizationServiceBlockingStub stub,
            @Value("${voltgrid.authorization.grpc-deadline:1s}")
            Duration deadline
    ) {
        this.stub = stub;
        this.deadline = deadline;
    }

    @Override
    public AuthorizationResult authorize(
            String stationId,
            String idToken
    ) {
        var request =
                AuthorizeRequest.newBuilder()
                        .setStationId(stationId)
                        .setIdToken(idToken)
                        .build();

        try {
            var response =
                    stub.withDeadlineAfter(
                                    deadline.toMillis(),
                                    TimeUnit.MILLISECONDS
                            )
                            .authorize(request);

            return new AuthorizationResult(
                    mapDecision(
                            response.getDecision()
                    ),
                    mapReason(
                            response.getReason()
                    )
            );

        } catch (StatusRuntimeException exception) {
            LOGGER.warn(
                    "Authorization gRPC call failed closed: stationId={}, status={}",
                    stationId,
                    exception.getStatus().getCode()
            );

            return handleGrpcFailure(exception);
        }
    }

    @Override
    public IssuedAuthorizationTokenView issueToken(
            String organizationId,
            String idToken,
            String actorId,
            String displayLabel,
            String expiresAt
    ) {
        var builder = IssueTokenRequest.newBuilder()
                .setOrganizationId(nullToEmpty(organizationId))
                .setIdToken(nullToEmpty(idToken))
                .setActorId(nullToEmpty(actorId))
                .setDisplayLabel(nullToEmpty(displayLabel));
        if (expiresAt != null && !expiresAt.isBlank()) {
            builder.setExpiresAt(expiresAt.trim());
        }
        try {
            var response = stub.withDeadlineAfter(deadline.toMillis(), TimeUnit.MILLISECONDS)
                    .issueToken(builder.build());
            return new IssuedAuthorizationTokenView(
                    response.getTokenId(),
                    response.getOrganizationId(),
                    response.getTokenSuffix(),
                    response.getKeyVersion()
            );
        } catch (StatusRuntimeException exception) {
            throw mapLifecycleFailure("issueToken", exception);
        }
    }

    @Override
    public AuthorizationTokenSummary assignToken(
            String tokenId,
            String organizationId,
            String actorId,
            String assignedUserId,
            String assignedVehicleId
    ) {
        var request = AssignTokenRequest.newBuilder()
                .setTokenId(nullToEmpty(tokenId))
                .setOrganizationId(nullToEmpty(organizationId))
                .setActorId(nullToEmpty(actorId))
                .setAssignedUserId(nullToEmpty(assignedUserId))
                .setAssignedVehicleId(nullToEmpty(assignedVehicleId))
                .build();
        try {
            var response = stub.withDeadlineAfter(deadline.toMillis(), TimeUnit.MILLISECONDS)
                    .assignToken(request);
            return new AuthorizationTokenSummary(
                    response.getTokenId(),
                    response.getOrganizationId(),
                    "",
                    "ACTIVE",
                    "",
                    response.getAssignedUserId(),
                    response.getAssignedVehicleId(),
                    "",
                    "",
                    ""
            );
        } catch (StatusRuntimeException exception) {
            throw mapLifecycleFailure("assignToken", exception);
        }
    }

    @Override
    public boolean revokeToken(
            String tokenId,
            String organizationId,
            String actorId
    ) {
        var request = RevokeTokenRequest.newBuilder()
                .setTokenId(nullToEmpty(tokenId))
                .setOrganizationId(nullToEmpty(organizationId))
                .setActorId(nullToEmpty(actorId))
                .build();
        try {
            var response = stub.withDeadlineAfter(deadline.toMillis(), TimeUnit.MILLISECONDS)
                    .revokeToken(request);
            return response.getRevoked();
        } catch (StatusRuntimeException exception) {
            throw mapLifecycleFailure("revokeToken", exception);
        }
    }

    @Override
    public List<AuthorizationTokenSummary> listTokens(String organizationId) {
        var request = ListTokensRequest.newBuilder()
                .setOrganizationId(nullToEmpty(organizationId))
                .build();
        try {
            var response = stub.withDeadlineAfter(deadline.toMillis(), TimeUnit.MILLISECONDS)
                    .listTokens(request);
            return response.getTokensList().stream()
                    .map(token -> new AuthorizationTokenSummary(
                            token.getTokenId(),
                            token.getOrganizationId(),
                            token.getTokenSuffix(),
                            token.getStatus(),
                            token.getDisplayLabel(),
                            token.getAssignedUserId(),
                            token.getAssignedVehicleId(),
                            token.getExpiresAt(),
                            token.getRevokedAt(),
                            token.getCreatedAt()
                    ))
                    .toList();
        } catch (StatusRuntimeException exception) {
            throw mapLifecycleFailure("listTokens", exception);
        }
    }

    private RuntimeException mapLifecycleFailure(String operation, StatusRuntimeException exception) {
        LOGGER.warn(
                "Authorization lifecycle gRPC {} failed closed: status={}",
                operation,
                exception.getStatus().getCode()
        );
        Status.Code code = exception.getStatus().getCode();
        String description = exception.getStatus().getDescription();
        if (code == Status.Code.INVALID_ARGUMENT) {
            return new IllegalArgumentException(
                    description == null || description.isBlank() ? operation + " rejected" : description,
                    exception
            );
        }
        if (code == Status.Code.FAILED_PRECONDITION) {
            return new IllegalStateException(
                    description == null || description.isBlank() ? operation + " precondition failed" : description,
                    exception
            );
        }
        return new IllegalStateException("Authorization Service unavailable for " + operation, exception);
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }


    @Override
    public PlugAndChargeStatusView plugAndChargeStatus(String organizationId) {
        var request = GetPlugAndChargeStatusRequest.newBuilder()
                .setOrganizationId(nullToEmpty(organizationId))
                .build();
        try {
            var response = stub.withDeadlineAfter(deadline.toMillis(), TimeUnit.MILLISECONDS)
                    .getPlugAndChargeStatus(request);
            return new PlugAndChargeStatusView(
                    response.getActivationMode(),
                    response.getProductionActivationAllowed(),
                    response.getProductionCertificateIssuanceAllowed(),
                    response.getLiveSessionAuthorizationAllowed(),
                    response.getSandboxRegistrationAllowed()
            );
        } catch (StatusRuntimeException exception) {
            throw mapLifecycleFailure("getPlugAndChargeStatus", exception);
        }
    }

    @Override
    public List<PlugAndChargeCertificateView> listPlugAndChargeCertificates(String organizationId) {
        var request = ListPlugAndChargeCertificatesRequest.newBuilder()
                .setOrganizationId(nullToEmpty(organizationId))
                .build();
        try {
            var response = stub.withDeadlineAfter(deadline.toMillis(), TimeUnit.MILLISECONDS)
                    .listPlugAndChargeCertificates(request);
            return response.getCertificatesList().stream().map(GrpcAuthorizationClient::toPncView).toList();
        } catch (StatusRuntimeException exception) {
            throw mapLifecycleFailure("listPlugAndChargeCertificates", exception);
        }
    }

    @Override
    public Optional<PlugAndChargeCertificateView> getPlugAndChargeCertificate(
            String organizationId,
            String certificateId
    ) {
        var request = GetPlugAndChargeCertificateRequest.newBuilder()
                .setOrganizationId(nullToEmpty(organizationId))
                .setCertificateId(nullToEmpty(certificateId))
                .build();
        try {
            var response = stub.withDeadlineAfter(deadline.toMillis(), TimeUnit.MILLISECONDS)
                    .getPlugAndChargeCertificate(request);
            if (!response.getFound()) {
                return Optional.empty();
            }
            return Optional.of(toPncView(response.getCertificate()));
        } catch (StatusRuntimeException exception) {
            throw mapLifecycleFailure("getPlugAndChargeCertificate", exception);
        }
    }

    @Override
    public PlugAndChargeCertificateView registerSandboxPlugAndChargeCertificate(
            String organizationId,
            String kind,
            String subjectIdentity,
            String certificateMaterialForFingerprint,
            String issuerFingerprintSha256,
            String notBefore,
            String notAfter,
            boolean chainLinksToIssuer,
            boolean markedRevoked,
            String expectedSubjectIdentity
    ) {
        var request = RegisterSandboxPlugAndChargeCertificateRequest.newBuilder()
                .setOrganizationId(nullToEmpty(organizationId))
                .setKind(nullToEmpty(kind))
                .setSubjectIdentity(nullToEmpty(subjectIdentity))
                .setCertificateMaterialForFingerprint(nullToEmpty(certificateMaterialForFingerprint))
                .setIssuerFingerprintSha256(nullToEmpty(issuerFingerprintSha256))
                .setNotBefore(nullToEmpty(notBefore))
                .setNotAfter(nullToEmpty(notAfter))
                .setChainLinksToIssuer(chainLinksToIssuer)
                .setMarkedRevoked(markedRevoked)
                .setExpectedSubjectIdentity(nullToEmpty(expectedSubjectIdentity))
                .build();
        try {
            var response = stub.withDeadlineAfter(deadline.toMillis(), TimeUnit.MILLISECONDS)
                    .registerSandboxPlugAndChargeCertificate(request);
            return toPncView(response);
        } catch (StatusRuntimeException exception) {
            throw mapLifecycleFailure("registerSandboxPlugAndChargeCertificate", exception);
        }
    }

    @Override
    public PlugAndChargeCertificateView rotateSandboxPlugAndChargeCertificate(
            String organizationId,
            String certificateId,
            String newCertificateMaterialForFingerprint,
            String notBefore,
            String notAfter
    ) {
        var request = RotateSandboxPlugAndChargeCertificateRequest.newBuilder()
                .setOrganizationId(nullToEmpty(organizationId))
                .setCertificateId(nullToEmpty(certificateId))
                .setNewCertificateMaterialForFingerprint(nullToEmpty(newCertificateMaterialForFingerprint))
                .setNotBefore(nullToEmpty(notBefore))
                .setNotAfter(nullToEmpty(notAfter))
                .build();
        try {
            var response = stub.withDeadlineAfter(deadline.toMillis(), TimeUnit.MILLISECONDS)
                    .rotateSandboxPlugAndChargeCertificate(request);
            return toPncView(response);
        } catch (StatusRuntimeException exception) {
            throw mapLifecycleFailure("rotateSandboxPlugAndChargeCertificate", exception);
        }
    }

    @Override
    public void activatePlugAndChargeProduction(String organizationId, String certificateId) {
        var request = ActivatePlugAndChargeProductionRequest.newBuilder()
                .setOrganizationId(nullToEmpty(organizationId))
                .setCertificateId(nullToEmpty(certificateId))
                .build();
        try {
            stub.withDeadlineAfter(deadline.toMillis(), TimeUnit.MILLISECONDS)
                    .activatePlugAndChargeProduction(request);
        } catch (StatusRuntimeException exception) {
            if (exception.getStatus().getCode() == Status.Code.FAILED_PRECONDITION) {
                throw new PlugAndChargeActivationDisabledException(
                        exception.getStatus().getDescription() == null
                                ? "Plug & Charge activation is DISABLED"
                                : exception.getStatus().getDescription()
                );
            }
            throw mapLifecycleFailure("activatePlugAndChargeProduction", exception);
        }
    }

    private static PlugAndChargeCertificateView toPncView(PlugAndChargeCertificateMessage message) {
        return new PlugAndChargeCertificateView(
                message.getId(),
                message.getOrganizationId(),
                message.getKind(),
                message.getSubjectIdentity(),
                message.getFingerprintSha256(),
                message.getIssuerFingerprintSha256(),
                message.getNotBefore(),
                message.getNotAfter(),
                message.getStatus(),
                message.getChainValid(),
                message.getRevoked(),
                message.getProductionActivated(),
                message.getVerificationNote(),
                message.getVersion(),
                message.getCreatedAt(),
                message.getUpdatedAt()
        );
    }


    private AuthorizationResult handleGrpcFailure(
            StatusRuntimeException exception
    ) {
        var status = exception.getStatus();

        if (status.getCode()
                == Status.Code.DEADLINE_EXCEEDED
                || status.getCode()
                == Status.Code.UNAVAILABLE) {

            return failClosed();
        }

        return failClosed();
    }

    private AuthorizationResult failClosed() {
        return new AuthorizationResult(
                AuthorizationOutcome.REJECTED,
                AuthorizationReasonCode.UNSPECIFIED
        );
    }

    private AuthorizationOutcome mapDecision(
            AuthorizationDecision decision
    ) {
        return switch (decision) {
            case AUTHORIZATION_DECISION_ACCEPTED ->
                    AuthorizationOutcome.ACCEPTED;

            case AUTHORIZATION_DECISION_REJECTED,
                 AUTHORIZATION_DECISION_UNSPECIFIED,
                 UNRECOGNIZED ->
                    AuthorizationOutcome.REJECTED;
        };
    }

    private AuthorizationReasonCode mapReason(
            AuthorizationReason reason
    ) {
        return switch (reason) {
            case AUTHORIZATION_REASON_ALLOWED ->
                    AuthorizationReasonCode.ALLOWED;

            case AUTHORIZATION_REASON_UNKNOWN_TOKEN ->
                    AuthorizationReasonCode.UNKNOWN_TOKEN;

            case AUTHORIZATION_REASON_INACTIVE_TOKEN ->
                    AuthorizationReasonCode.INACTIVE_TOKEN;

            case AUTHORIZATION_REASON_STATION_NOT_ALLOWED ->
                    AuthorizationReasonCode.STATION_NOT_ALLOWED;

            case AUTHORIZATION_REASON_EXPIRED_TOKEN ->
                    AuthorizationReasonCode.EXPIRED_TOKEN;

            case AUTHORIZATION_REASON_UNSPECIFIED,
                 UNRECOGNIZED ->
                    AuthorizationReasonCode.UNSPECIFIED;
        };
    }
}