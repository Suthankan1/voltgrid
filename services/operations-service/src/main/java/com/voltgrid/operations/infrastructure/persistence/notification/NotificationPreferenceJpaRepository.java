package com.voltgrid.operations.infrastructure.persistence.notification;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface NotificationPreferenceJpaRepository extends JpaRepository<NotificationPreferenceEntity, String> {

    Optional<NotificationPreferenceEntity> findByOrganizationIdAndRecipientSubjectIdAndChannelAndEventType(
            String organizationId,
            String recipientSubjectId,
            String channel,
            String eventType
    );
}
