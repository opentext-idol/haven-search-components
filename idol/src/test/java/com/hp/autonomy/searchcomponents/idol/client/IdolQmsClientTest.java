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

import com.autonomy.aci.client.transport.AciParameter;
import com.autonomy.aci.client.util.ActionParameters;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.io.InputStream;
import java.util.List;
import java.util.Set;

public class IdolQmsClientTest extends AbstractIdolClientTest {
    protected IdolQmsClient client;

    @BeforeEach
    public void setUp() {
        client = new IdolQmsClient(aciService);
    }

    @Test
    public void testTextToVector() throws Exception {
        mockResponse("ModelEncode", "modelencode.xml");
        final List<String> vectors = client.textToVector("test-model-id", "input text");

        final ArgumentCaptor<Set<AciParameter>> paramsCaptor = ArgumentCaptor.forClass(Set.class);
        Mockito.verify(aciService).executeAction(paramsCaptor.capture(), Mockito.any());
        final ActionParameters params = new ActionParameters(paramsCaptor.getValue());
        Assertions.assertEquals(3, params. size());
        Assertions.assertEquals("ModelEncode", params.get("action"));
        Assertions.assertEquals("test-model-id", params.get("model"));

        final Object textParam = params.get("text");
        final List<InputStream> textStreams = Assertions.assertInstanceOf(List.class, textParam);
        Assertions.assertEquals(1, textStreams.size());
        final InputStream textStream = Assertions.assertInstanceOf(InputStream.class, textStreams.get(0));
        Assertions.assertEquals("input text", new String(textStream.readAllBytes()));

        Assertions.assertEquals(List.of(
                "0.01209,-0.01221",
                "-0.00982,-0.01924"
        ), vectors);
    }

    @Test
    public void testTextToVector_emptyString() throws Exception {
        Assertions.assertEquals(List.of(), client.textToVector("test-model-id", ""));
    }

}
