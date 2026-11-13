/*
 * Copyright 2015-2017 Open Text.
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

package com.hp.autonomy.searchcomponents.idol.test;

import com.hp.autonomy.searchcomponents.core.search.GetContentRequest;
import com.hp.autonomy.searchcomponents.core.test.TestUtils;
import com.hp.autonomy.searchcomponents.idol.search.IdolGetContentRequestBuilder;
import com.hp.autonomy.searchcomponents.idol.search.IdolGetContentRequestIndexBuilder;
import com.hp.autonomy.searchcomponents.idol.search.IdolQueryRestrictions;
import com.hp.autonomy.searchcomponents.idol.search.IdolQueryRestrictionsBuilder;
import org.springframework.beans.factory.ObjectFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.Collections;

@SuppressWarnings("WeakerAccess")
@Component
public class IdolTestUtils implements TestUtils<IdolQueryRestrictions> {
    public static final String TEST_DATABASE_PROPERTY = "test.database";
    public static final String DEFAULT_TEST_DATABASE = "Default";

    @Autowired
    private ObjectFactory<IdolQueryRestrictionsBuilder> queryRestrictionsBuilderFactory;
    @Autowired
    private ObjectFactory<IdolGetContentRequestBuilder> getContentRequestBuilderFactory;
    @Autowired
    private ObjectFactory<IdolGetContentRequestIndexBuilder> getContentRequestIndexBuilderFactory;
    @Autowired
    private Environment environment;

    public String getDbName() {
        return environment.getProperty(TEST_DATABASE_PROPERTY, DEFAULT_TEST_DATABASE);
    }

    @Override
    public IdolQueryRestrictions buildQueryRestrictions() {
        return queryRestrictionsBuilderFactory.getObject()
            .queryText("*")
            .fieldText("")
            .database(getDbName())
            .minDate(null)
            .maxDate(null)
            .minScore(0)
            .languageType(null)
            .anyLanguage(true)
            .stateMatchIds(Collections.emptyList())
            .stateDontMatchIds(Collections.emptyList())
            .build();
    }

    @Override
    public <RC extends GetContentRequest<?>> RC buildGetContentRequest(final String reference) {
        @SuppressWarnings("unchecked") final RC getContentRequest = (RC)getContentRequestBuilderFactory.getObject()
            .indexAndReferences(getContentRequestIndexBuilderFactory.getObject()
                                    .index(environment.getProperty(TEST_DATABASE_PROPERTY, DEFAULT_TEST_DATABASE))
                                    .reference(reference)
                                    .build())
            .build();
        return getContentRequest;
    }
}
