package com.voltgrid.authorization.api.grpc;

import com.voltgrid.authorization.application.AuthorizationBackendUnavailableException;
import com.voltgrid.authorization.application.AuthorizationDecisionService;
import com.voltgrid.authorization.application.token.AuthorizationTokenLifecycleService;
import com.voltgrid.authorization.application.token.IssuedAuthorizationToken;
import com.voltgrid.contracts.authorization.v1.AssignTokenRequest;
import com.voltgrid.contracts.authorization.v1.AssignTokenResponse;
import com.voltgrid.contracts.authorization.v1.AuthorizationDecision;
import com.voltgrid.contracts.authorization.v1.AuthorizationReason;
import com.voltgrid.contracts.authorization.v1.AuthorizationServiceGrpc;
import com.voltgrid.contracts.authorization.v1.AuthorizeRequest;
import com.voltgrid.contracts.authorization.v1.AuthorizeResponse;
import com.voltgrid.contracts.authorization.v1.AuthorizationTokenSummary;
import com.voltgrid.contracts.authorization.v1.IssueTokenRequest;
import com.voltgrid.contracts.authorization.v1.IssueTokenResponse;
import com.voltgrid.contracts.authorization.v1.ListTokensRequest;
import com.voltgrid.contracts.authorization.v1.ListTokensResponse;
import com.voltgrid.contracts.authorization.v1.RevokeTokenRequest;
import com.voltgrid.contracts.authorization.v1.RevokeTokenResponse;
import com.voltgrid.authorization.infrastructure.persistence.AuthorizationTokenEntity;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
public class GrpcAuthorizationService
        extends AuthorizationServiceGrpc.AuthorizationServiceImplBase {

    private final AuthorizationDecisionService authorizationDecisionService;
    private final AuthorizationTokenLifecycleService lifecycleService;

    public GrpcAuthorizationService(
            AuthorizationDecisionService authorizationDecisionService,
            AuthorizationTokenLifecycleService lifecycleService
    ) {
        this.authorizationDecisionService = authorizationDecisionService;
        this.lifecycleService = lifecycleService;
    }

    @Override
    public void authorize(
            AuthorizeRequest request,
            StreamObserver<AuthorizeResponse> responseObserver
    ) {
        try {
            var response = buildAuthorizationResponse(request);
            responseObserver.onNext(response);
            responseObserver.onCompleted();
        } catch (AuthorizationBackendUnavailableException exception) {
            responseObserver.onError(
                    Status.UNAVAILABLE
                            .withDescription("Authorization backend unavailable")
                            .asRuntimeException()
            );
        }
    }

    @Override
    public void issueToken(
            IssueTokenRequest request,
            StreamObserver<IssueTokenResponse> responseObserver
    ) {
        try {
            Instant expiresAt = parseExpiresAt(request.getExpiresAt());
            IssuedAuthorizationToken issued = lifecycleService.issue(
                    request.getOrganizationId(),
                    request.getIdToken(),
                    request.getActorId(),
                    request.getDisplayLabel(),
                    expiresAt
            );
            responseObserver.onNext(IssueTokenResponse.newBuilder()
                    .setTokenId(issued.tokenId().toString())
                    .setOrganizationId(issued.organizationId())
                    .setTokenSuffix(issued.tokenSuffix() == null ? "" : issued.tokenSuffix())
                    .setKeyVersion(issued.keyVersion())
                    .build());
            responseObserver.onCompleted();
        } catch (IllegalArgumentException error) {
            responseObserver.onError(
                    Status.INVALID_ARGUMENT.withDescription(error.getMessage()).asRuntimeException()
            );
        }
    }

    @Override
    public void assignToken(
            AssignTokenRequest request,
            StreamObserver<AssignTokenResponse> responseObserver
    ) {
        try {
            var entity = lifecycleService.assign(
                    UUID.fromString(request.getTokenId()),
                    request.getOrganizationId(),
                    request.getActorId(),
                    request.getAssignedUserId(),
                    request.getAssignedVehicleId()
            );
            responseObserver.onNext(AssignTokenResponse.newBuilder()
                    .setTokenId(entity.getId().toString())
                    .setOrganizationId(entity.getOrganizationId())
                    .setAssignedUserId(entity.getAssignedUserId() == null ? "" : entity.getAssignedUserId())
                    .setAssignedVehicleId(entity.getAssignedVehicleId() == null ? "" : entity.getAssignedVehicleId())
                    .build());
            responseObserver.onCompleted();
        } catch (IllegalStateException error) {
            responseObserver.onError(
                    Status.FAILED_PRECONDITION.withDescription(error.getMessage()).asRuntimeException()
            );
        } catch (IllegalArgumentException error) {
            responseObserver.onError(
                    Status.INVALID_ARGUMENT.withDescription(error.getMessage()).asRuntimeException()
            );
        }
    }

    @Override
    public void revokeToken(
            RevokeTokenRequest request,
            StreamObserver<RevokeTokenResponse> responseObserver
    ) {
        try {
            var entity = lifecycleService.revoke(
                    UUID.fromString(request.getTokenId()),
                    request.getOrganizationId(),
                    request.getActorId()
            );
            responseObserver.onNext(RevokeTokenResponse.newBuilder()
                    .setTokenId(entity.getId().toString())
                    .setRevoked(true)
                    .build());
            responseObserver.onCompleted();
        } catch (IllegalArgumentException error) {
            responseObserver.onError(
                    Status.INVALID_ARGUMENT.withDescription(error.getMessage()).asRuntimeException()
            );
        }
    }

    @Override
    public void listTokens(
            ListTokensRequest request,
            StreamObserver<ListTokensResponse> responseObserver
    ) {
        try {
            var tokens = lifecycleService.listByOrganization(request.getOrganizationId());
            ListTokensResponse.Builder builder = ListTokensResponse.newBuilder();
            for (AuthorizationTokenEntity entity : tokens) {
                builder.addTokens(toSummary(entity));
            }
            responseObserver.onNext(builder.build());
            responseObserver.onCompleted();
        } catch (IllegalArgumentException error) {
            responseObserver.onError(
                    Status.INVALID_ARGUMENT.withDescription(error.getMessage()).asRuntimeException()
            );
        }
    }

    private static AuthorizationTokenSummary toSummary(AuthorizationTokenEntity entity) {
        return AuthorizationTokenSummary.newBuilder()
                .setTokenId(entity.getId().toString())
                .setOrganizationId(entity.getOrganizationId() == null ? "" : entity.getOrganizationId())
                .setTokenSuffix(entity.getTokenSuffix() == null ? "" : entity.getTokenSuffix())
                .setStatus(entity.getStatus() == null ? "" : entity.getStatus().name())
                .setDisplayLabel(entity.getDisplayLabel() == null ? "" : entity.getDisplayLabel())
                .setAssignedUserId(entity.getAssignedUserId() == null ? "" : entity.getAssignedUserId())
                .setAssignedVehicleId(entity.getAssignedVehicleId() == null ? "" : entity.getAssignedVehicleId())
                .setExpiresAt(entity.getExpiresAt() == null ? "" : entity.getExpiresAt().toString())
                .setRevokedAt(entity.getRevokedAt() == null ? "" : entity.getRevokedAt().toString())
                .setCreatedAt(entity.getCreatedAt() == null ? "" : entity.getCreatedAt().toString())
                .build();
    }

    private AuthorizeResponse buildAuthorizationResponse(
            AuthorizeRequest request
    ) {
        if (request.getIdToken().isBlank()) {
            return rejected(AuthorizationReason.AUTHORIZATION_REASON_UNKNOWN_TOKEN);
        }

        var organizationId = request.getOrganizationId().isBlank()
                ? null
                : request.getOrganizationId();

        var result = authorizationDecisionService.authorize(
                request.getStationId(),
                request.getIdToken(),
                organizationId
        );

        return switch (result) {
            case ALLOWED ->
                    AuthorizeResponse.newBuilder()
                            .setDecision(AuthorizationDecision.AUTHORIZATION_DECISION_ACCEPTED)
                            .setReason(AuthorizationReason.AUTHORIZATION_REASON_ALLOWED)
                            .build();
            case UNKNOWN_TOKEN ->
                    rejected(AuthorizationReason.AUTHORIZATION_REASON_UNKNOWN_TOKEN);
            case BLOCKED_TOKEN ->
                    rejected(AuthorizationReason.AUTHORIZATION_REASON_INACTIVE_TOKEN);
            case EXPIRED_TOKEN ->
                    rejected(AuthorizationReason.AUTHORIZATION_REASON_EXPIRED_TOKEN);
            case FOREIGN_ORGANIZATION ->
                    rejected(AuthorizationReason.AUTHORIZATION_REASON_STATION_NOT_ALLOWED);
        };
    }

    private AuthorizeResponse rejected(AuthorizationReason reason) {
        return AuthorizeResponse.newBuilder()
                .setDecision(AuthorizationDecision.AUTHORIZATION_DECISION_REJECTED)
                .setReason(reason)
                .build();
    }

    private static Instant parseExpiresAt(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return Instant.parse(value);
    }
}
