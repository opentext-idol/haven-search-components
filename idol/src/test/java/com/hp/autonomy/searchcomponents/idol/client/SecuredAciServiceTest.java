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
import com.autonomy.aci.client.services.impl.ByteArrayProcessor;
import com.autonomy.aci.client.transport.AciServerDetails;
import com.autonomy.aci.client.util.ActionParameters;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.nio.charset.StandardCharsets;

import static org.mockito.ArgumentMatchers.any;

public class SecuredAciServiceTest {
    private AciService mockService;
    private SecurityInfoSource securityInfoSource;
    private SecuredAciService securedService;

    @BeforeEach
    public void setUp() throws Exception {
        mockService = Mockito.mock(AciService.class);
        Mockito.doReturn("mock response".getBytes(StandardCharsets.UTF_8))
                .when(mockService).executeAction(any(), any());
        Mockito.doReturn("mock response with server details".getBytes(StandardCharsets.UTF_8))
                .when(mockService).executeAction(any(), any(), any());
        securityInfoSource = Mockito.mock(SecurityInfoSource.class);
        Mockito.doReturn("sec info").when(securityInfoSource).get();
        securedService = new SecuredAciService(mockService, securityInfoSource);
    }

    @Test
    public void testExecuteAction() throws Exception {
        final ActionParameters params = new ActionParameters();
        params.add("param", "value");
        final Processor<byte[]> processor = new ByteArrayProcessor();
        final byte[] response = securedService.executeAction(params, processor);

        // check it doesn't modify the input
        Assertions.assertEquals(1, params.size());

        final ActionParameters expectedParams = new ActionParameters();
        expectedParams.add("param", "value");
        expectedParams.add("SecurityInfo", "sec info");
        Mockito.verify(mockService).executeAction(expectedParams, processor);

        Assertions.assertEquals("mock response", new String(response, StandardCharsets.UTF_8));
    }

    @Test
    public void testExecuteAction_withServerDetails() throws Exception {
        final ActionParameters params = new ActionParameters();
        params.add("param", "value");
        final AciServerDetails serverDetails = Mockito.mock(AciServerDetails.class);
        final Processor<byte[]> processor = new ByteArrayProcessor();
        final byte[] response = securedService.executeAction(serverDetails, params, processor);

        final ActionParameters expectedParams = new ActionParameters();
        expectedParams.add("param", "value");
        expectedParams.add("SecurityInfo", "sec info");
        Mockito.verify(mockService).executeAction(serverDetails, expectedParams, processor);

        Assertions.assertEquals("mock response with server details", new String(response, StandardCharsets.UTF_8));
    }

    @Test
    public void testExecuteAction_nullSecurityInfo() throws Exception {
        Mockito.doReturn(null).when(securityInfoSource).get();
        final ActionParameters params = new ActionParameters();
        params.add("param", "value");
        final Processor<byte[]> processor = new ByteArrayProcessor();
        final byte[] response = securedService.executeAction(params, processor);
        Mockito.verify(mockService).executeAction(params, processor);
    }

}
