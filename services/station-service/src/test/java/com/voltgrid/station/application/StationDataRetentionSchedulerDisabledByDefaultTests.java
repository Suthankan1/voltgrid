package com.voltgrid.station.application;

import com.voltgrid.station.support.PostgresTestConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Tag;
import org.springframework.beans.factory.NoSuchBeanDefinitionException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(
        properties = {
                "voltgrid.kafka.outbox.relay-enabled=false",
                "voltgrid.security.require-auth=false"
        }
)
@Import(PostgresTestConfiguration.class)
@Tag("integration")
class StationDataRetentionSchedulerDisabledByDefaultTests {

    @Autowired
    private ApplicationContext applicationContext;

    @Test
    void schedulerBeanAbsentWhenRetentionDisabled() {
        assertThatThrownBy(() -> applicationContext.getBean(StationDataRetentionScheduler.class))
                .isInstanceOf(NoSuchBeanDefinitionException.class);
    }
}
