package com.hp.autonomy.searchcomponents.core;

import com.hp.autonomy.searchcomponents.core.search.QueryRestrictions;
import com.hp.autonomy.searchcomponents.core.search.SearchResult;
import com.hp.autonomy.searchcomponents.core.test.IntegrationTestUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;

public abstract class AbstractBaseIT<Q extends QueryRestrictions<?>, D extends SearchResult, E extends Exception> {
    @Autowired protected IntegrationTestUtils<Q, D, E> integrationTestUtils;

    @BeforeEach
    public void setUpBase() throws Exception {
        integrationTestUtils.cleanup();
    }

    @AfterEach
    public void tearDownBase() throws Exception {
        integrationTestUtils.cleanup();
    }

}
