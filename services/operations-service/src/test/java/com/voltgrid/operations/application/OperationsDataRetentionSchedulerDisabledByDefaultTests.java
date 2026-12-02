package com.voltgrid.operations.application;

import com.voltgrid.operations.PostgresTestConfiguration;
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
                "spring.kafka.listener.auto-startup=false",
                "voltgrid.security.require-auth=false"
        }
)
@Import(PostgresTestConfiguration.class)
@Tag("integration")
class OperationsDataRetentionSchedulerDisabledByDefaultTests {

    @Autowired
    private ApplicationContext applicationContext;

    @Test
    void schedulerBeanAbsentWhenRetentionDisabled() {
        assertThatThrownBy(() -> applicationContext.getBean(OperationsDataRetentionScheduler.class))
                .isInstanceOf(NoSuchBeanDefinitionException.class);
    }
}
