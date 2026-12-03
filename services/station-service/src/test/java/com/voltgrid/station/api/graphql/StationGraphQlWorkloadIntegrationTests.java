package com.voltgrid.station.api.graphql;

import com.voltgrid.station.support.PostgresTestConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.graphql.test.autoconfigure.tester.AutoConfigureHttpGraphQlTester;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.graphql.test.tester.HttpGraphQlTester;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

@SpringBootTest(
        webEnvironment = RANDOM_PORT,
        properties = {
                "voltgrid.kafka.outbox.relay-enabled=false",
                "voltgrid.security.require-auth=false"
        }
)
@AutoConfigureHttpGraphQlTester
@Import(PostgresTestConfiguration.class)
class StationGraphQlWorkloadIntegrationTests {

    @Autowired
    private HttpGraphQlTester graphQlTester;

    @Test
    void rejectsOverBudgetAliasesAcrossFragments() {
        String selections = IntStream.range(0, 21)
                .mapToObj(i -> "s" + i + ": station(id: \"missing\", organizationId: \"org_voltgrid_default\") { id }")
                .collect(Collectors.joining("\n"));

        graphQlTester.document("query { ...Stations } fragment Stations on Query { " + selections + " }")
                .execute()
                .errors()
                .expect(error -> error.getMessage().contains("maximum GraphQL alias count exceeded"))
                .verify();
    }

    @Test
    void rejectsCombinedPageWorkUsingCoercedVariables() {
        String selection = "(organizationId: \"org_voltgrid_default\", page: 0, size: $size) { id }";
        graphQlTester.document("query($size: Int!) { " + """
                a: stations%s
                b: stations%s
                c: stations%s
                d: stations%s
                e: stations%s
                f: stations%s
                g: stations%s
                h: stations%s
                }""".formatted(selection, selection, selection, selection, selection, selection, selection, selection))
                .variable("size", 100)
                .execute()
                .errors()
                .expect(error -> error.getMessage().contains("maximum query complexity exceeded"))
                .verify();
    }

    @Test
    void allowsMaximumSizePageWithOrdinaryAliases() {
        graphQlTester.document("""
                query {
                  page: stations(organizationId: "org_voltgrid_default", page: 0, size: 100) { id name }
                  one: station(id: "missing", organizationId: "org_voltgrid_default") { id }
                }
                """)
                .execute()
                .errors()
                .verify();
    }

    @Test
    void countsDiscoveryPageSizeFromInputVariables() {
        String query = """
                query($input: DiscoverSitesInput!) {
                  discoverSites(input: $input) {
                    content {
                      siteId organizationId name latitude longitude accessibilityStatus availability listAccessible mapProviderMode
                      connectors { stationId evseId connectorId status freshness powerType connectorStandard ratedPowerKw }
                    }
                    page size totalElements totalPages hasNext mapProviderMode
                  }
                }
                """;
        Map<String, Object> input = new HashMap<>(Map.of(
                "organizationId", "org_voltgrid_default",
                "southLat", 6.82, "westLng", 79.78, "northLat", 6.98, "eastLng", 79.95,
                "size", 20));
        graphQlTester.document(query)
                .variable("input", input)
                .execute()
                .path("discoverSites.size").entity(Integer.class).isEqualTo(20);

        input.put("size", 100);
        graphQlTester.document(query)
                .variable("input", input)
                .execute()
                .errors()
                .expect(error -> error.getMessage().contains("maximum query complexity exceeded"))
                .verify();
    }
}
