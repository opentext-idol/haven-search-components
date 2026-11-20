/*
 * Copyright 2015 Open Text.
 *
 * Licensed under the MIT License (the "License"); you may not use this file
 * except in compliance with the License.
 *
 * The only warranties for products and services of Open Text and its affiliates
 * and licensors ("Open Text") are as may be set forth in the express warranty
 * statements accompanying such products and services. Nothing herein should be
 * construed as constituting an additional warranty. Open Text shall not be
 * liable for technical or editorial errors or omissions contained herein. The
 * information contained herein is subject to change without notice.
 */

package com.hp.autonomy.searchcomponents.core.search;

import com.hp.autonomy.searchcomponents.core.AbstractBaseIT;
import com.hp.autonomy.searchcomponents.core.test.TestUtils;
import com.hp.autonomy.types.requests.idol.actions.query.QuerySummaryElement;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.ObjectFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.AutoConfigureJson;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.util.List;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;

@SuppressWarnings("SpringJavaAutowiredMembersInspection")
@ExtendWith(SpringExtension.class)
@AutoConfigureJson
public abstract class AbstractRelatedConceptsServiceIT<
        R extends RelatedConceptsRequest<Q>,
        T extends QuerySummaryElement,
        Q extends QueryRestrictions<?>,
        D extends SearchResult,
        E extends Exception
> extends AbstractBaseIT<Q, D, E> {
    @Autowired
    private RelatedConceptsService<R, T, Q, E> relatedConceptsService;

    @Autowired
    private ObjectFactory<RelatedConceptsRequestBuilder<R, Q, ?>> relatedConceptsRequestBuilderFactory;

    @Autowired
    protected TestUtils<Q> testUtils;

    @Test
    public void findRelatedConcepts() throws E {
        final R request = relatedConceptsRequestBuilderFactory.getObject()
                .queryRestrictions(testUtils.buildQueryRestrictions())
                .querySummaryLength(50)
                .build();
        final List<T> results = relatedConceptsService.findRelatedConcepts(request);
        assertThat(results, is(not(empty())));
    }
}
