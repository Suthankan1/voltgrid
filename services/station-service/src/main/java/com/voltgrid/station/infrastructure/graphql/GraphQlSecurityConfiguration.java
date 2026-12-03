package com.voltgrid.station.infrastructure.graphql;

import com.voltgrid.station.application.PageBounds;
import graphql.ExecutionResult;
import graphql.analysis.FieldComplexityEnvironment;
import graphql.analysis.MaxQueryComplexityInstrumentation;
import graphql.analysis.MaxQueryDepthInstrumentation;
import graphql.execution.AbortExecutionException;
import graphql.execution.instrumentation.Instrumentation;
import graphql.execution.instrumentation.InstrumentationContext;
import graphql.execution.instrumentation.InstrumentationState;
import graphql.execution.instrumentation.parameters.InstrumentationExecuteOperationParameters;
import graphql.language.Field;
import graphql.language.Node;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;

import java.util.ArrayDeque;
import java.util.Map;
import java.util.Set;

/**
 * Station GraphQL workload limits aligned with Operations Service:
 * depth, alias count, and page-aware complexity.
 */
@Configuration(proxyBeanMethods = false)
public class GraphQlSecurityConfiguration {

    public static final int MAX_QUERY_DEPTH = 15;
    public static final int MAX_ALIASES = 20;
    public static final int MAX_QUERY_COMPLEXITY = 1_500;
    public static final int MAX_PAGE_SIZE = PageBounds.MAX_PAGE_SIZE;
    public static final int MAX_UNPAGINATED_LIMIT = PageBounds.MAX_UNPAGINATED_LIMIT;

    private static final Set<String> PAGED_LIST_FIELDS = Set.of(
            "stations",
            "transactions",
            "stationTransactions",
            "networkTransactions",
            "transactionMeterSamples",
            "organizationMembers",
            "sites",
            "organizations",
            "administrativeAuditEvents",
            "driverChargingHistory",
            "discoverSites"
    );

    @Bean
    @Order(0)
    public Instrumentation maxQueryDepthInstrumentation() {
        return new MaxQueryDepthInstrumentation(MAX_QUERY_DEPTH);
    }

    @Bean
    @Order(1)
    public Instrumentation queryWorkloadInstrumentation() {
        return new MaxQueryComplexityInstrumentation(MAX_QUERY_COMPLEXITY,
                GraphQlSecurityConfiguration::fieldCost) {
            @Override
            public InstrumentationContext<ExecutionResult> beginExecuteOperation(
                    InstrumentationExecuteOperationParameters parameters, InstrumentationState state) {
                enforceAliasLimit(parameters.getExecutionContext().getDocument());
                return super.beginExecuteOperation(parameters, state);
            }
        };
    }

    private static void enforceAliasLimit(Node<?> document) {
        var pending = new ArrayDeque<Node<?>>();
        pending.add(document);
        int aliases = 0;
        while (!pending.isEmpty()) {
            Node<?> node = pending.removeLast();
            if (node instanceof Field field && field.getAlias() != null && ++aliases > MAX_ALIASES) {
                throw new AbortExecutionException("maximum GraphQL alias count exceeded (" + MAX_ALIASES + ")");
            }
            node.getChildren().forEach(pending::addLast);
        }
    }

    private static int fieldCost(FieldComplexityEnvironment field, int childComplexity) {
        String name = field.getFieldDefinition().getName();
        if (!PAGED_LIST_FIELDS.contains(name)) {
            return 1 + childComplexity;
        }

        Integer requestedSize = (Integer) field.getArguments().get("size");
        if ("discoverSites".equals(name) && field.getArguments().get("input") instanceof Map<?, ?> input
                && input.get("size") instanceof Integer size) {
            requestedSize = size;
        }
        int pageSize = requestedSize == null
                ? MAX_UNPAGINATED_LIMIT
                : Math.clamp(requestedSize, 1, MAX_PAGE_SIZE);
        return 1 + pageSize * (1 + Math.min(MAX_QUERY_COMPLEXITY, childComplexity));
    }
}
