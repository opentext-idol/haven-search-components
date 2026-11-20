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
import com.hp.autonomy.aci.content.fieldtext.EXISTS;
import com.hp.autonomy.aci.content.fieldtext.FieldText;
import com.hp.autonomy.aci.content.fieldtext.MATCH;
import com.hp.autonomy.aci.content.fieldtext.WILD;
import com.hp.autonomy.types.requests.idol.actions.query.QueryActions;
import com.opentext.idol.types.responses.DocContent;
import com.opentext.idol.types.responses.Hit;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mockito;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;

public class IdolContentClientTest extends AbstractIdolContentClientTest {

    @Override
    protected IdolContentClient buildClient(final SecurityInfoSource secInfoSource) {
        return new IdolContentClient(secInfoSource, aciService);
    }

    @Test
    public void testEncodeMultiValue() {
        Assertions.assertEquals("first+term+second%26term+third%2Cterm",
                IdolContentClient.encodeMultiValue(List.of("first term", "second&term", "third,term")));
    }

    @Test
    public void testEncodeMultiValue_empty() {
        Assertions.assertEquals("",
                IdolContentClient.encodeMultiValue(List.of()));
    }

    @Test
    public void testEncodeQueryText() {
        Assertions.assertEquals(" big or very large  tree",
                IdolContentClient.encodeQueryText("(big OR very:large) tree"));
    }

    @Test
    public void testEncodeQueryText_wildcard() {
        Assertions.assertEquals("test*",
                IdolContentClient.encodeQueryText("test*"));
    }

    @Test
    public void testEncodeQueryText_empty() {
        Assertions.assertEquals("",
                IdolContentClient.encodeQueryText(""));
    }

    @Nested
    public class ParseDocFields {
        private List<Hit> testHits;

        @BeforeEach
        public void setUp() {
            mockResponse("Query", "query.xml");
            testHits = client.query(new ActionParameters(QueryActions.Query.name()));
        }

        @Test
        public void testSuccess() {
            Assertions.assertEquals(
                    new TestFields("AU", "Oceania", -33.74784),
                    client.parseDocFields(testHits.get(0), TestFields.class));
        }

        @Test
        public void testMultipleDocs() {
            final Hit hit = testHits.get(0);
            final List<Object> singleContent = hit.getContent().getContent();
            final DocContent content = Mockito.mock(DocContent.class);
            Mockito.doReturn(Stream.of(singleContent.stream(), singleContent.stream()).toList())
                    .when(content).getContent();
            hit.setContent(content);

            Assertions.assertThrows(IllegalArgumentException.class,
                    () -> client.parseDocFields(hit, TestFields.class));
        }

        @Test
        public void testNoDocs() {
            final Hit hit = testHits.get(0);
            hit.setContent(new DocContent());

            Assertions.assertThrows(IllegalArgumentException.class,
                    () -> client.parseDocFields(hit, TestFields.class));
        }

        private record TestFields(String PLACE_COUNTRY_CODE, String place_continent, Double LAT) {}

    }

    @Nested
    public class CombineFieldText {
        private static final FieldText match = new MATCH("fieldA", "valA");
        private static final FieldText wild = new WILD("fieldB", "valB");
        private static final FieldText exists = new EXISTS("fieldC");

        private static Stream<Function<List<FieldText>, FieldText>> combiners() {
            return Stream.of(
                    IdolContentClient::andFieldText,
                    IdolContentClient::orFieldText
            );
        }

        @ParameterizedTest
        @MethodSource("combiners")
        public void testEmpty(final Function<List<FieldText>, FieldText> combiner) {
            Assertions.assertNull(combiner.apply(List.of()));
        }

        @ParameterizedTest
        @MethodSource("combiners")
        public void testAllNull(final Function<List<FieldText>, FieldText> combiner) {
            Assertions.assertNull(combiner.apply(Stream.<FieldText>of(null, null).toList()));
        }

        @ParameterizedTest
        @MethodSource("combiners")
        public void testSingle(final Function<List<FieldText>, FieldText> combiner) {
            Assertions.assertEquals(match, combiner.apply(List.of(match)));
        }

        @Test
        public void testAnd_multiple() {
            Assertions.assertEquals(
                    match.AND(wild).AND(exists),
                    IdolContentClient.andFieldText(List.of(match, wild, exists)));
        }

        @Test
        public void testOr_multiple() {
            Assertions.assertEquals(
                    match.OR(wild).OR(exists),
                    IdolContentClient.orFieldText(List.of(match, wild, exists)));
        }

        @Test
        public void testAnd_multipleWithNull() {
            Assertions.assertEquals(
                    match.AND(wild).AND(exists),
                    IdolContentClient.andFieldText(Stream.of(match, null, wild, null, exists).toList()));
        }

        @Test
        public void testOr_multipleWithNull() {
            Assertions.assertEquals(
                    match.OR(wild).OR(exists),
                    IdolContentClient.orFieldText(Stream.of(match, null, wild, null, exists).toList()));
        }

    }

}
