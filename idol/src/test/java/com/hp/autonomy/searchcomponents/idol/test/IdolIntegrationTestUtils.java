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

package com.hp.autonomy.searchcomponents.idol.test;

import com.autonomy.aci.client.services.AciErrorException;
import com.hp.autonomy.searchcomponents.core.test.IntegrationTestUtils;
import com.hp.autonomy.searchcomponents.idol.client.IdolContentIndexClient;
import com.hp.autonomy.searchcomponents.idol.search.IdolQueryRestrictions;
import com.hp.autonomy.searchcomponents.idol.search.IdolSearchResult;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.InputStream;

@Component
@AllArgsConstructor
public class IdolIntegrationTestUtils extends IntegrationTestUtils<IdolQueryRestrictions, IdolSearchResult, AciErrorException> {
    public static final int INDEX_TIMEOUT_MS = 10_000;

    private final IdolTestUtils testUtils;
    private final IdolContentIndexClient idolContentIndexClient;

    public void indexIdx(final String resourceName) throws Exception {
        try (final InputStream idxStream = getClass().getResourceAsStream(resourceName)) {
            idolContentIndexClient.waitForIndexJob(
                    idolContentIndexClient.addIdxDocs(idxStream, testUtils.getDbName()),
                    INDEX_TIMEOUT_MS);
        }
        idolContentIndexClient.sync(INDEX_TIMEOUT_MS);
    }

    @Override
    public void cleanup() throws Exception {
        super.cleanup();
        idolContentIndexClient.initialise(INDEX_TIMEOUT_MS);
    }

}
