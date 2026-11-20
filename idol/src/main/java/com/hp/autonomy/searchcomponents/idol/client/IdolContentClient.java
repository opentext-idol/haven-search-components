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

import com.autonomy.aci.client.services.AciService;
import com.autonomy.aci.client.services.AciServiceException;
import com.autonomy.aci.client.services.Processor;
import com.autonomy.aci.client.transport.AciServerDetails;
import com.autonomy.aci.client.transport.ActionParameter;
import com.autonomy.aci.client.transport.EncryptionCodec;
import com.autonomy.aci.client.util.ActionParameters;
import com.autonomy.aci.client.util.IdolEncoding;
import com.ctc.wstx.api.ReaderConfig;
import com.ctc.wstx.dom.WstxDOMWrappingReader;
import com.hp.autonomy.aci.content.fieldtext.FieldText;
import com.hp.autonomy.types.requests.idol.actions.query.QueryActions;
import com.hp.autonomy.types.requests.idol.actions.query.params.GetContentParams;
import com.hp.autonomy.types.requests.idol.actions.query.params.PrintParam;
import com.hp.autonomy.types.requests.idol.actions.query.params.QueryParams;
import com.hp.autonomy.types.requests.idol.actions.tags.TagActions;
import com.hp.autonomy.types.requests.idol.actions.tags.params.GetQueryTagValuesParams;
import com.opentext.idol.types.responses.*;
import com.opentext.idol.types.responses.content.Summary;
import lombok.Builder;
import org.w3c.dom.Node;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.MapperFeature;
import tools.jackson.dataformat.xml.XmlMapper;

import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import javax.xml.transform.dom.DOMSource;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.BiFunction;
import java.util.stream.Collectors;

/**
 * Interact with IDOL Content.
 */
public class IdolContentClient extends AbstractIdolClient {
    /**
     * AciService without SecurityInfoSource wrapper.
     */
    protected final AciService rawAciService;
    private static final Processor<QueryResponseData> queryResponseProcessor =
            processorFactory.getResponseDataProcessor(QueryResponseData.class);
    private static final Processor<GetQueryTagValuesResponseData> gqtvResponseProcessor =
            processorFactory.getResponseDataProcessor(GetQueryTagValuesResponseData.class);


    private static final XmlMapper xmlMapper = XmlMapper.builder()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
            .configure(MapperFeature.ACCEPT_CASE_INSENSITIVE_PROPERTIES, true)
            .build();

    /**
     * @param secInfoSource Send SecurityInfo from this source to all requests
     * @param protocol Backend protocol
     * @param host Backend hostname
     * @param port Backend ACI port
     * @param path Backend request path
     * @param encryptionCodec Send encrypted requests
     */
    public IdolContentClient(
            final SecurityInfoSource secInfoSource,
            final AciServerDetails.TransportProtocol protocol,
            final String host,
            final int port,
            final String path,
            final EncryptionCodec encryptionCodec
    ) {
        this(secInfoSource, buildAciService(protocol, host, port, path, encryptionCodec));
    }

    // for tests
    public IdolContentClient(final SecurityInfoSource secInfoSource,
                             final AciService aciService) {
        super(secInfoSource == null ? aciService : new SecuredAciService(aciService, secInfoSource));
        rawAciService = aciService;
    }

    /**
     * @param secInfoSource Send SecurityInfo from this source to all requests
     * @return Copy of this client that sends SecurityInfo from the provided source to all requests
     */
    public IdolContentClient withSecurityInfoSource(final SecurityInfoSource secInfoSource) {
        return new IdolContentClient(secInfoSource, rawAciService);
    }

    /**
     * Get summary text from the given documents and return the main concepts.
     *
     * @param docRefs IDOL document references to extract concepts from
     * @param dbName IDOL database name
     * @param maxDocs Concepts are only produced from result documents, which are limited by this
     *                parameter
     * @param maxPhrases Only extract and return this many concepts
     * @return Extracted concepts
     * @throws AciServiceException
     */
    public List<QsElement> getConcepts(
        final Collection<String> docRefs,
        final String dbName,
        final int maxDocs,
        final int maxPhrases
    ) throws AciServiceException {
        final ActionParameters params = new ActionParameters(QueryActions.Query.name());
        params.add(QueryParams.Text.name(), "*");
        params.add(QueryParams.DatabaseMatch.name(), dbName);
        params.add(QueryParams.MatchReference.name(), encodeMultiValue(docRefs));
        params.add(QueryParams.QuerySummary.name(), "true");
        params.add(QueryParams.QuerySummaryLength.name(), Integer.toString(maxPhrases));
        params.add(QueryParams.MaxResults.name(), Integer.toString(maxDocs));
        params.add(QueryParams.Print.name(), PrintParam.NoResults.name());

        final Qs qs = aciService.executeAction(params, queryResponseProcessor).getQs();
        return qs == null ? List.of() : qs.getElement().stream()
            .filter(elem -> elem.getCluster() >= 0)
            .collect(Collectors.toList());
    }

    /**
     * With optional highlighted search terms, get text summaries for a list of document references.
     * @param docRefs to get text summaries for
     * @param dbName IDOL database name
     * @param searchTerms to match within text summary results
     * @return summaries containing the document references, summary texts and tagUUID labels for finding matched terms
     */
    public List<Summary> getSummaries(final Collection<String> docRefs,
                                      final String dbName,
                                      final List<String> searchTerms) {
        final ActionParameters params = new ActionParameters(QueryActions.Query.name());
        params.add(QueryParams.MatchReference.name(), encodeMultiValue(docRefs));
        params.add(QueryParams.DatabaseMatch.name(), dbName);
        params.add(QueryParams.Highlight.name(), "summaryterms");
        params.add(QueryParams.Summary.name(), "context");
        params.add(QueryParams.MaxResults.name(), Integer.toString(docRefs.size()));

        final String tagUUID = UUID.randomUUID().toString();
        params.add(QueryParams.StartTag.name(), tagUUID);
        params.add(QueryParams.EndTag.name(), tagUUID);
        params.add(QueryParams.Text.name(),
                searchTerms.isEmpty() ? "*" : encodeQueryText(String.join(" ", searchTerms)));

        return aciService.executeAction(params, queryResponseProcessor)
                .getHits().stream()
                .filter(hit -> hit.getSummary() != null && !hit.getSummary().isEmpty())
                .map(hit -> new Summary(hit.getReference(), hit.getSummary(), tagUUID)).toList();
    }

    /**
     * Send a query action to IDOL.
     *
     * @param params ACI parameters
     * @return Query hits
     * @throws AciServiceException
     */
    public List<Hit> query(final Set<? extends ActionParameter<?>> params) throws AciServiceException {
        return aciService.executeAction(params, queryResponseProcessor).getHits();
    }

    /**
     * Send a query action to IDOL.
     *
     * @param params ACI parameters
     * @return response data
     * @throws AciServiceException
     */
    public QueryResponseData rawQuery(final Set<? extends ActionParameter<?>> params) throws AciServiceException {
        return aciService.executeAction(params, queryResponseProcessor);
    }

    /**
     * @param docRefs References of documents to get
     * @param dbName Database name to get documents from
     * @return IDOL documents, including only references, that exist and are visible
     * @throws AciServiceException
     */
    public List<Hit> getDocs(
            final Collection<String> docRefs,
            final String dbName
    ) throws AciServiceException {
        final ActionParameters params = new ActionParameters(QueryActions.Query.name());
        params.add(QueryParams.Text.name(), "*");
        params.add(QueryParams.DatabaseMatch.name(), dbName);
        params.add(QueryParams.MatchReference.name(), encodeMultiValue(docRefs));
        params.add(QueryParams.MaxResults.name(), Integer.toString(docRefs.size()));
        params.add(QueryParams.Print.name(), PrintParam.Reference.name());

        return query(params);
    }

    /**
     * Get contents of documents.  Missing documents are missing from the result.
     *
     * @param docRefs References of documents to get
     * @param fieldNames Fields to get values for
     * @param dbName Database name to get documents from
     * @param responseProcessor How to handle response
     * @return Processed response
     * @param <T> Processed response type
     */
    public <T> T getContent(
            final Collection<String> docRefs,
            final Collection<String> fieldNames,
            final String dbName,
            final Processor<T> responseProcessor
    ) {
        final ActionParameters params = new ActionParameters(QueryActions.GetContent.name());
        params.add(GetContentParams.DatabaseMatch.name(), dbName);
        params.add(GetContentParams.Reference.name(), encodeMultiValue(docRefs));
        params.add(GetContentParams.Print.name(), PrintParam.Fields);
        params.add(GetContentParams.PrintFields.name(), String.join(",", fieldNames));
        return aciService.executeAction(params, responseProcessor);
    }

    /**
     * Send a getquerytagvalues action.
     *
     * @param fieldNames Fields to get aggregates for; should not have more than one item if
     *                   {@link AggOpts#groupByFieldNames} is provided
     * @param options Aggregate options
     * @return IDOL response
     * @throws AciServiceException
     */
    public GetQueryTagValuesResponseData aggregate(
            final Collection<String> fieldNames,
            final AggOpts options
    ) throws AciServiceException {
        final ActionParameters params = new ActionParameters(TagActions.GetQueryTagValues.name());
        params.add(QueryParams.Text.name(), "*");
        if (options.dbName() != null) {
            params.add(QueryParams.DatabaseMatch.name(), options.dbName());
        }
        if (options.docRefs() != null) {
            params.add(QueryParams.MatchReference.name(), encodeMultiValue(options.docRefs()));
        }
        if (options.fieldText() != null) {
            params.add(QueryParams.FieldText.name(), options.fieldText());
        }
        if (options.ranges() != null) {
            params.add(GetQueryTagValuesParams.Ranges.name(), String.join("+", options.ranges()));
        }

        final List<String> allFieldNames = new ArrayList<>();
        if (options.groupByFieldNames() != null) {
            final String dependent = options.dependent() == null || options.dependent() ? "true" : "false";
            allFieldNames.addAll(options.groupByFieldNames());
            params.add(GetQueryTagValuesParams.FieldDependence.name(), dependent);
            params.add(GetQueryTagValuesParams.FieldDependenceMultiLevel.name(), dependent);
        }
        allFieldNames.addAll(fieldNames);
        params.add(GetQueryTagValuesParams.FieldName.name(), String.join(",", allFieldNames));

        if (options.numeric()) {
            params.add(GetQueryTagValuesParams.ValueDetails.name(), "true");
            // we don't care about percentiles, so compute as little as possible
            params.add(GetQueryTagValuesParams.ValuePercentiles.name(), "100");
        } else {
            params.add(GetQueryTagValuesParams.DocumentCount.name(), "true");
        }

        params.add(GetQueryTagValuesParams.TotalValues.name(), "false");
        params.add(GetQueryTagValuesParams.Predict.name(), "false");
        if (options.maxParametricValues() != null) {
            params.add(GetQueryTagValuesParams.MaxValues.name(), options.maxParametricValues());
        }

        return aciService.executeAction(params, gqtvResponseProcessor);
    }

    /**
     * Options for aggregating.
     *
     * @param dbName IDOL database name
     * @param docRefs IDOL document references to restrict the query to
     * @param fieldText Fieldtext to restrict input documents
     * @param ranges Range specifications for numeric fields
     * @param groupByFieldNames Field names to group results by
     * @param numeric If true, get numeric aggregate results
     * @param maxParametricValues Maximum number of values returned per parametric field per group
     */
    @Builder
    public record AggOpts(
            String dbName,
            Collection<String> docRefs,
            String fieldText,
            Collection<String> ranges,
            Collection<String> groupByFieldNames,
            boolean numeric,
            Integer maxParametricValues,
            Boolean dependent
    ) {}

    /**
     * @param values Values for a multi-valued ACI parameter
     * @return Values encoded for sending to IDOL
     */
    public static String encodeMultiValue(final Collection<String> values) {
        return values.stream()
            .map(value -> URLEncoder.encode(value, StandardCharsets.UTF_8))
            .collect(Collectors.joining("+"));
    }

    /**
     * @param text Plain query text supporting '*'
     * @return Text to send to IDOL as query text to match the provided plain text
     */
    public static String encodeQueryText(final String text) {
        return IdolEncoding.escapeOperator(IdolEncoding.normalizeForSearchText(text));
    }

    /**
     * Given a document returned from a query, parse its fields into a custom type using Jackson.  Class field names are
     * case-insensitive.
     *
     * @param hit Query result
     * @param type Custom type to map fields to
     * @return Parsed document fields
     * @param <T> Custom type to map fields to
     * @throws IllegalArgumentException When the fields can't be mapped to T
     */
    public <T> T parseDocFields(final Hit hit, final Class<T> type) throws IllegalArgumentException {
        final List<Object> nodes = hit.getContent().getContent();
        final List<Node> docNodes = new ArrayList<>();
        for (final Object node : nodes) {
            if (node instanceof Node) {
                docNodes.add((Node) node);
            }
        }
        if (docNodes.size() != 1) {
            throw new IllegalArgumentException("expected one document");
        }

        try {
            final XMLStreamReader reader = WstxDOMWrappingReader.createFrom(
                    new DOMSource(docNodes.get(0)), ReaderConfig.createFullDefaults());
            return xmlMapper.readValue(reader, type);
        } catch (final IOException | XMLStreamException e) {
            throw new IllegalArgumentException(e);
        }
    }

    /**
     * @param fieldTexts Possibly-null fieldtext objects
     * @return Possibly-null fieldtext object which restricts to documents matching all of the input fieldtext objects
     */
    public static FieldText andFieldText(final Iterable<FieldText> fieldTexts) {
        return combineFieldText((f1, f2) -> f1.AND(f2), fieldTexts);
    }

    /**
     * @param fieldTexts Possibly-null fieldtext objects
     * @return Possibly-null fieldtext object which restricts to documents matching at least one of the input fieldtext
     *         objects
     */
    public static FieldText orFieldText(final Iterable<FieldText> fieldTexts) {
        return combineFieldText((f1, f2) -> f1.OR(f2), fieldTexts);
    }

    /**
     * @param combiner Function to use to combine non-null fieldtext objects
     * @param fieldTexts Possibly-null fieldtext objects
     * @return Possibly-null fieldtext object which is the combination of the input fieldtext objects
     */
    private static FieldText combineFieldText(
            final BiFunction<FieldText, FieldText, FieldText> combiner,
            final Iterable<FieldText> fieldTexts
    ) {
        FieldText combined = null;
        for (final FieldText fieldText : fieldTexts) {
            if (fieldText != null) {
                if (combined == null) {
                    combined = fieldText;
                } else {
                    combined = combiner.apply(combined, fieldText);
                }
            }
        }
        return combined;
    }

}
