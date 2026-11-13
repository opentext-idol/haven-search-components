/*
 * Copyright 2021-2026 Open Text.
 *
 * The only warranties for products and services of Open Text and its
 * affiliates and licensors ("Open Text") are as may be set forth in the
 * express warranty statements accompanying such products and services.
 * Nothing herein should be construed as constituting an additional
 * warranty. Open Text shall not be liable for technical or editorial
 * errors or omissions contained herein. The information contained herein
 * is subject to change without notice.
 *
 * Except as specifically indicated otherwise, this document contains
 * confidential information and a valid license is required for possession,
 * use or copying. If this work is provided to the U.S. Government,
 * consistent with FAR 12.211 and 12.212, Commercial Computer Software,
 * Computer Software Documentation, and Technical Data for Commercial Items
 * are licensed to the U.S. Government under vendor's standard commercial
 * license.
 */
package com.hp.autonomy.searchcomponents.idol.client;

import com.autonomy.aci.client.util.ActionParameters;
import com.hp.autonomy.types.requests.idol.actions.query.QueryActions;
import com.hp.autonomy.types.requests.idol.actions.query.params.QueryParams;
import com.opentext.idol.types.responses.GetQueryTagValuesResponseData;
import com.opentext.idol.types.responses.Hit;
import com.opentext.idol.types.responses.QsElement;
import lombok.Value;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.w3c.dom.Node;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.mockito.ArgumentMatchers.eq;

public abstract class AbstractIdolContentClientTest extends AbstractIdolClientTest {
    protected IdolContentClient client;

    protected abstract IdolContentClient buildClient(final SecurityInfoSource secInfoSource);

    @BeforeEach
    public void setUpIdolClient() {
        client = buildClient(null);
    }

    @Nested
    public class GetConcepts {

        @Test
        public void testBasic() {
            mockResponse("Query", "concepts-basic.xml");
            final List<QsElement> concepts = client.getConcepts(List.of("ref1", "ref2"), "the db", 14, 123);

            Assertions.assertEquals(Map.of(
                "Action", "Query",
                "Text", "*",
                "DatabaseMatch", "the db",
                "MatchReference", "ref1+ref2",
                "QuerySummary", "true",
                "QuerySummaryLength", "123",
                "MaxResults", "14",
                "Print", "NoResults"
            ), verifyParams());

            Assertions.assertEquals(List.of(
                new TestConcept("Park", 3, 3, 0, 3),
                new TestConcept("looking at options that support", 2, 2, 1, 2),
                new TestConcept("digital offerings to your market", 2, 2, 0, 2),
                new TestConcept("website is currently unavailable", 1, 1, 0, 1),
                new TestConcept("Unfortunately", 1, 1, 1, 1)
            ), qsElementsToComparable(concepts));
        }

        @Test
        public void testNegativeCluster() {
            mockResponse("Query", "concepts-negative-cluster.xml");
            final List<QsElement> concepts = client.getConcepts(List.of("ref1", "ref2"), "the db", 14, 123);
            Assertions.assertEquals(List.of(
                new TestConcept("Park", 3, 3, 0, 3),
                new TestConcept("looking at options that support", 2, 2, 1, 2),
                new TestConcept("Unfortunately", 2, 2, 1, 2)
            ), qsElementsToComparable(concepts));
        }

        private List<TestConcept> qsElementsToComparable(final List<QsElement> qsElements) {
            return qsElements.stream()
                .map(e -> new TestConcept(
                    e.getText(),
                    e.getDocsWithPhrase(),
                    e.getOccurrences(),
                    e.getCluster(),
                    e.getDocsWithAllTerms()))
                .collect(Collectors.toList());
        }

        @Test
        public void testSecurityInfo() {
            mockResponse("Query", "concepts-basic.xml");
            final List<QsElement> concepts = buildClient(() -> "sec-info")
                    .getConcepts(List.of("ref1", "ref2"), "the db", 14, 123);

            Assertions.assertEquals(Map.of(
                    "Action", "Query",
                    "Text", "*",
                    "DatabaseMatch", "the db",
                    "SecurityInfo", "sec-info",
                    "MatchReference", "ref1+ref2",
                    "QuerySummary", "true",
                    "QuerySummaryLength", "123",
                    "MaxResults", "14",
                    "Print", "NoResults"
            ), verifyParams());
        }

        @Value
        private static class TestConcept {
            String text;
            int pdocs;
            int poccs;
            int cluster;
            int docs;
        }

    }

    @Test
    public void testQuery() {
        mockResponse("Query", "query.xml");
        final ActionParameters params = new ActionParameters(QueryActions.Query.name());
        params.add(QueryParams.Text.name(), "test");
        final List<Hit> hits = client.query(params);

        Mockito.verify(aciService).executeAction(eq(params), Mockito.any());
        Assertions.assertEquals(3, hits.size());
        Assertions.assertEquals("3437549", hits.get(0).getReference());
        Assertions.assertEquals(92.97, hits.get(0).getWeight());
        Assertions.assertInstanceOf(Node.class, hits.get(0).getContent().getContent().get(0));
    }

    @Test
    public void testQuery_securityInfo() {
        mockResponse("Query", "query.xml");
        final ActionParameters params = new ActionParameters(QueryActions.Query.name());
        params.add(QueryParams.Text.name(), "test");
        final List<Hit> hits = buildClient(() -> "sec-info").query(params);

        Assertions.assertEquals(Map.of(
                "Action", "Query",
                "Text", "test",
                "SecurityInfo", "sec-info"
        ), verifyParams());
    }

    @Test
    public void testGetDocs() {
        mockResponse("Query", "query.xml");
        final List<Hit> hits = client.getDocs(List.of("ref1", "ref2", "ref3"), "vehicles");

        Assertions.assertEquals(Map.of(
                "Action", "Query",
                "Text", "*",
                "DatabaseMatch", "vehicles",
                "MatchReference", "ref1+ref2+ref3",
                "MaxResults", "3",
                "Print", "Reference"
        ), verifyParams());

        Assertions.assertEquals(3, hits.size());
        Assertions.assertEquals("3437549", hits.get(0).getReference());
    }

    @Test
    public void testGetDocs_securityInfo() {
        mockResponse("Query", "query.xml");
        buildClient(() -> "sec-info").getDocs(List.of("ref1", "ref2"), "vehicles");
        Assertions.assertEquals(Map.of(
                "Action", "Query",
                "Text", "*",
                "DatabaseMatch", "vehicles",
                "MatchReference", "ref1+ref2",
                "MaxResults", "2",
                "Print", "Reference",
                "SecurityInfo", "sec-info"
        ), verifyParams());
    }

    @Test
    public void testGetContent() {
        client.getContent(List.of("ref1", "ref2"), List.of("field1", "field2"), "vehicles", a -> null);
        Assertions.assertEquals(Map.of(
                "Action", "GetContent",
                "DatabaseMatch", "vehicles",
                "Reference", "ref1+ref2",
                "Print", "Fields",
                "PrintFields", "field1,field2"
        ), verifyParams());
    }

    @Test
    public void testGetContent_securityInfo() {
        buildClient(() -> "sec-info")
                .getContent(List.of("ref1", "ref2"), List.of("field1", "field2"), "vehicles", a -> null);
        Assertions.assertEquals(Map.of(
                "Action", "GetContent",
                "DatabaseMatch", "vehicles",
                "SecurityInfo", "sec-info",
                "Reference", "ref1+ref2",
                "Print", "Fields",
                "PrintFields", "field1,field2"
        ), verifyParams());
    }

    @Nested
    public class Aggregate {
        private static final Map<String, String> defaultParams = Map.of(
                "Action", "GetQueryTagValues",
                "Text", "*",
                "FieldName", "testfield",
                "TotalValues", "false",
                "Predict", "false"
        );

        @Test
        public void testNoOptions() {
            mockResponse("GetQueryTagValues", "gqtv.xml");
            final GetQueryTagValuesResponseData res =
                    client.aggregate(List.of("testfield", "FIELD2"), IdolContentClient.AggOpts.builder().build());

            final Map<String, String> expectedParams = new HashMap<>(defaultParams);
            expectedParams.putAll(Map.of(
                    "FieldName", "testfield,FIELD2",
                    "DocumentCount", "true"
            ));
            Assertions.assertEquals(expectedParams, verifyParams());

            Assertions.assertEquals(1, res.getNumberOfFields());
            Assertions.assertNotNull(res.getField());
            Assertions.assertEquals(1, res.getField().size());
        }

        @Test
        public void testDbName() {
            mockResponse("GetQueryTagValues", "gqtv.xml");
            final GetQueryTagValuesResponseData res =
                    client.aggregate(List.of("testfield"), IdolContentClient.AggOpts.builder()
                            .dbName("the db").build());

            final Map<String, String> expectedParams = new HashMap<>(defaultParams);
            expectedParams.putAll(Map.of(
                    "DatabaseMatch", "the db",
                    "DocumentCount", "true"
            ));
            Assertions.assertEquals(expectedParams, verifyParams());
        }

        @Test
        public void testDocRefs() {
            mockResponse("GetQueryTagValues", "gqtv.xml");
            final GetQueryTagValuesResponseData res =
                    client.aggregate(List.of("testfield"), IdolContentClient.AggOpts.builder()
                            .docRefs(List.of("ref1", "ref2")).build());

            final Map<String, String> expectedParams = new HashMap<>(defaultParams);
            expectedParams.putAll(Map.of(
                    "MatchReference", "ref1+ref2",
                    "DocumentCount", "true"
            ));
            Assertions.assertEquals(expectedParams, verifyParams());
        }

        @Test
        public void testFieldText() {
            mockResponse("GetQueryTagValues", "gqtv.xml");
            final GetQueryTagValuesResponseData res =
                    client.aggregate(List.of("testfield"), IdolContentClient.AggOpts.builder()
                            .fieldText("MATCH{val}:field").build());

            final Map<String, String> expectedParams = new HashMap<>(defaultParams);
            expectedParams.putAll(Map.of(
                    "FieldText", "MATCH{val}:field",
                    "DocumentCount", "true"
            ));
            Assertions.assertEquals(expectedParams, verifyParams());
        }

        @Test
        public void testRanges() {
            mockResponse("GetQueryTagValues", "gqtv.xml");
            final GetQueryTagValuesResponseData res =
                    client.aggregate(List.of("testfield"), IdolContentClient.AggOpts.builder()
                            .ranges(List.of("FIXED{1,2}:testfield", "FIXED{3,4}:otherfield")).build());

            final Map<String, String> expectedParams = new HashMap<>(defaultParams);
            expectedParams.putAll(Map.of(
                    "Ranges", "FIXED{1,2}:testfield+FIXED{3,4}:otherfield",
                    "DocumentCount", "true"
            ));
            Assertions.assertEquals(expectedParams, verifyParams());
        }

        @Test
        public void testGroupBy() {
            mockResponse("GetQueryTagValues", "gqtv.xml");
            final GetQueryTagValuesResponseData res =
                    client.aggregate(List.of("lastField"), IdolContentClient.AggOpts.builder()
                            .groupByFieldNames(List.of("fieldA", "field2")).build());

            final Map<String, String> expectedParams = new HashMap<>(defaultParams);
            expectedParams.putAll(Map.of(
                    "FieldName", "fieldA,field2,lastField",
                    "FieldDependence", "true",
                    "FieldDependenceMultiLevel", "true",
                    "DocumentCount", "true"
            ));
            Assertions.assertEquals(expectedParams, verifyParams());
        }

        @Test
        public void testNumeric() {
            mockResponse("GetQueryTagValues", "gqtv.xml");
            final GetQueryTagValuesResponseData res =
                    client.aggregate(List.of("testfield"), IdolContentClient.AggOpts.builder()
                            .numeric(true).build());

            final Map<String, String> expectedParams = new HashMap<>(defaultParams);
            expectedParams.putAll(Map.of(
                    "ValueDetails", "true",
                    "ValuePercentiles", "100"
            ));
            Assertions.assertEquals(expectedParams, verifyParams());
        }

        @Test
        public void testMaxValues() {
            mockResponse("GetQueryTagValues", "gqtv.xml");
            final GetQueryTagValuesResponseData res =
                    client.aggregate(List.of("testfield"), IdolContentClient.AggOpts.builder()
                            .maxParametricValues(123).build());

            final Map<String, String> expectedParams = new HashMap<>(defaultParams);
            expectedParams.putAll(Map.of(
                    "MaxValues", "123",
                    "DocumentCount", "true"
            ));
            Assertions.assertEquals(expectedParams, verifyParams());
        }

        @Test
        public void testSecurityInfo() {
            mockResponse("GetQueryTagValues", "gqtv.xml");
            final GetQueryTagValuesResponseData res = buildClient(() -> "sec-info")
                    .aggregate(List.of("testfield"), IdolContentClient.AggOpts.builder().build());

            final Map<String, String> expectedParams = new HashMap<>(defaultParams);
            expectedParams.putAll(Map.of(
                    "SecurityInfo", "sec-info",
                    "DocumentCount", "true"
            ));
            Assertions.assertEquals(expectedParams, verifyParams());
        }

    }

    @Test
    public void testWithSecurityInfoSource() {
        mockResponse("Query", "query.xml");
        final ActionParameters params = new ActionParameters(QueryActions.Query.name());
        params.add(QueryParams.Text.name(), "test");
        client.withSecurityInfoSource(() -> "sec-info-new").query(params);

        Assertions.assertEquals(Map.of(
                "Action", "Query",
                "Text", "test",
                "SecurityInfo", "sec-info-new"
        ), verifyParams());
    }

}
