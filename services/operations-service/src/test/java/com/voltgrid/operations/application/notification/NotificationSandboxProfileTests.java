package com.voltgrid.operations.application.notification;

import com.voltgrid.operations.application.complaint.NoOpComplaintMessagingPort;
import com.voltgrid.operations.application.ticket.NoOpOperationalTicketNotificationPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

class NotificationSandboxProfileTests {

    private final ApplicationContextRunner context = new ApplicationContextRunner()
            .withUserConfiguration(LocalCaptureNotificationAdapter.class,
                    NoOpOperationalTicketNotificationPort.class, NoOpComplaintMessagingPort.class);

    @ParameterizedTest
    @ValueSource(strings = {"default", "prod,notification-sandbox", "production,notification-sandbox"})
    void sandboxAdaptersAreAbsentOutsideTheSandbox(String profiles) {
        context.withPropertyValues("spring.profiles.active=" + profiles).run(application -> {
            assertThat(application).doesNotHaveBean(LocalCaptureNotificationAdapter.class)
                    .doesNotHaveBean(NoOpOperationalTicketNotificationPort.class)
                    .doesNotHaveBean(NoOpComplaintMessagingPort.class);
        });
    }

    @Test
    void sandboxAdaptersRequireExplicitOptIn() {
        context.withPropertyValues("spring.profiles.active=notification-sandbox").run(application -> {
            assertThat(application).hasSingleBean(LocalCaptureNotificationAdapter.class)
                    .hasSingleBean(NoOpOperationalTicketNotificationPort.class)
                    .hasSingleBean(NoOpComplaintMessagingPort.class);
        });
    }
}
