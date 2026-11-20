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
import com.autonomy.aci.client.transport.EncryptionCodec;
import com.autonomy.aci.client.transport.InputStreamActionParameter;
import com.autonomy.aci.client.util.ActionParameters;
import com.opentext.idol.types.responses.qms.ModelEncodeResponseData;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Interact with IDOL QMS.
 */
public class IdolQmsClient extends AbstractIdolClient {
    private static final Processor<ModelEncodeResponseData> modelEncodeProcessor =
            processorFactory.getResponseDataProcessor(ModelEncodeResponseData.class);

    /**
     * @param protocol Backend protocol
     * @param host Backend hostname
     * @param port Backend ACI port
     * @param path Backend request path
     * @param encryptionCodec Send encrypted requests
     */
    public IdolQmsClient(
            final AciServerDetails.TransportProtocol protocol,
            final String host,
            final int port,
            final String path,
            final EncryptionCodec encryptionCodec
    ) {
        this(buildAciService(protocol, host, port, path, encryptionCodec));
    }

    // for tests
    public IdolQmsClient(final AciService aciService) {
        super(aciService);
    }

    /**
     * Generate vector embeddings for a block of text.
     *
     * @param idolModelId Model configured in QMS
     * @param text Text to analyse
     * @return Vector embeddings, each a comma-separated list of numbers
     * @throws AciServiceException
     */
    public List<String> textToVector(final String idolModelId, final String text) throws AciServiceException {
        if (text.isEmpty()) {
            return List.of();
        }

        final ActionParameters params = new ActionParameters("ModelEncode");
        params.add("Model", idolModelId);
        final InputStream textStream = new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
        params.add(new InputStreamActionParameter("Text", textStream));
        return aciService.executeAction(params, modelEncodeProcessor).getEmbeddings().getVectors();
    }

}
