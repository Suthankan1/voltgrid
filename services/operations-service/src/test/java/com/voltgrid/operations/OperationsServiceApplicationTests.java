package com.voltgrid.operations;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Tag;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest
@Import(PostgresTestConfiguration.class)
@Tag("integration")
class OperationsServiceApplicationTests {

    @Test
    void contextLoads() {
    }
}