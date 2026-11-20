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
import com.autonomy.aci.client.services.Processor;
import com.autonomy.aci.client.transport.AciResponseInputStream;
import com.autonomy.aci.client.transport.ActionParameter;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

public class AbstractIdolClientTest {
    protected AciService aciService;

    @BeforeEach
    public void setUpClient() {
        aciService = Mockito.mock(AciService.class);
    }

    protected Map<String, Object> verifyParams() {
        final List<Map<String, Object>> allParams = verifyAllParams();
        Assertions.assertEquals(1, allParams.size());
        return allParams.get(0);
    }

    protected List<Map<String, Object>> verifyAllParams() {
        return verifyAllParams(aciService);
    }

    protected List<Map<String, Object>> verifyAllParams(AciService service) {
        final ArgumentCaptor<Set<? extends ActionParameter<?>>> paramsCaptor = ArgumentCaptor.forClass(Set.class);
        Mockito.verify(service, Mockito.atLeastOnce()).executeAction(paramsCaptor.capture(), Mockito.any());
        return paramsCaptor.getAllValues().stream().map(p -> paramsToComparable(p)).toList();
    }

    protected static Map<String, Object> paramsToComparable(final Set<? extends ActionParameter<?>> params) {
        return params.stream()
                .collect(Collectors.toMap(ActionParameter::getName, ActionParameter::getValue));
    }

    protected void mockResponse(final String action, final String resourceName) {
        mockResponses(aciService, Map.of(action, List.of(resourceName)));
    }

    protected void mockResponses(
            final AciService aciService,
            final Map<String, List<String>> resourceNamesByAction
    ) {
        final Map<String, AtomicInteger> callCounts = new ConcurrentHashMap<>();

        Mockito.doAnswer(inv -> {
            final String action = (String) paramsToComparable(inv.getArgument(0)).get("Action");
            final List<String> resourceNames = resourceNamesByAction.get(action);
            final int callCount = callCounts.computeIfAbsent(action, k -> new AtomicInteger()).getAndIncrement();
            final String resourceName = resourceNames.get(Math.min(resourceNames.size() - 1, callCount));
            final InputStream inputStream = getClass().getResourceAsStream("responses/" + resourceName);

            final AciResponseInputStream aciStream = new AciResponseInputStream(inputStream) {
                @Override public int getStatusCode() { return 0; }
                @Override public String getHeader(String name) { return null; }
                @Override public String getContentEncoding() { return null; }
                @Override public long getContentLength() { return 0; }
                @Override public String getContentType() { return null; }
            };

            return ((Processor<?>) inv.getArgument(1)).process(aciStream);
        }).when(aciService).executeAction(Mockito.any(), Mockito.any());
    }

}
