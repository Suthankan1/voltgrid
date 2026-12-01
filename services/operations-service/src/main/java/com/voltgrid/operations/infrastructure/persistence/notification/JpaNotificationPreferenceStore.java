package com.voltgrid.operations.infrastructure.persistence.notification;

import com.voltgrid.operations.application.notification.NotificationPreferenceStore;
import com.voltgrid.operations.domain.notification.NotificationChannel;
import com.voltgrid.operations.domain.notification.NotificationEventType;
import com.voltgrid.operations.domain.notification.NotificationPreference;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Durable OPS-03 preference store on Flyway V9. Paid providers remain DISABLED.
 */
@Component
public class JpaNotificationPreferenceStore implements NotificationPreferenceStore {

    private final NotificationPreferenceJpaRepository repository;

    public JpaNotificationPreferenceStore(NotificationPreferenceJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<NotificationPreference> find(
            String organizationId,
            String recipientSubjectId,
            NotificationChannel channel,
            NotificationEventType eventType
    ) {
        return repository.findByOrganizationIdAndRecipientSubjectIdAndChannelAndEventType(
                organizationId,
                recipientSubjectId,
                channel.name(),
                eventType.name()
        ).map(JpaNotificationPreferenceStore::toDomain);
    }

    @Override
    @Transactional
    public void upsert(NotificationPreference preference) {
        Optional<NotificationPreferenceEntity> existing = repository
                .findByOrganizationIdAndRecipientSubjectIdAndChannelAndEventType(
                        preference.organizationId(),
                        preference.recipientSubjectId(),
                        preference.channel().name(),
                        preference.eventType().name()
                );
        if (existing.isPresent()) {
            NotificationPreferenceEntity entity = existing.get();
            entity.replaceState(preference.optedIn(), preference.locale(), preference.updatedAt());
            repository.saveAndFlush(entity);
            return;
        }
        repository.saveAndFlush(fromDomain(preference));
    }

    private static NotificationPreference toDomain(NotificationPreferenceEntity entity) {
        return new NotificationPreference(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getRecipientSubjectId(),
                NotificationChannel.valueOf(entity.getChannel()),
                NotificationEventType.valueOf(entity.getEventType()),
                entity.isOptedIn(),
                entity.getLocale(),
                entity.getUpdatedAt()
        );
    }

    private static NotificationPreferenceEntity fromDomain(NotificationPreference preference) {
        return new NotificationPreferenceEntity(
                preference.id(),
                preference.organizationId(),
                preference.recipientSubjectId(),
                preference.channel().name(),
                preference.eventType().name(),
                preference.optedIn(),
                preference.locale(),
                preference.updatedAt()
        );
    }
}
