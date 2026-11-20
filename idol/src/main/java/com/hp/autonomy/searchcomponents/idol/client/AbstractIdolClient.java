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
import com.autonomy.aci.client.services.impl.AciServiceImpl;
import com.autonomy.aci.client.services.impl.ErrorProcessor;
import com.autonomy.aci.client.transport.AciServerDetails;
import com.autonomy.aci.client.transport.EncryptionCodec;
import com.autonomy.aci.client.transport.impl.AciHttpClientImpl;
import com.opentext.idol.types.marshalling.ProcessorFactory;
import com.opentext.idol.types.marshalling.ProcessorFactoryImpl;
import com.opentext.idol.types.marshalling.marshallers.jaxb2.Jaxb2MarshallerFactory;
import jakarta.xml.bind.JAXBContext;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.apache.hc.client5.http.classic.HttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.client5.http.ssl.SSLConnectionSocketFactoryBuilder;
import org.apache.hc.core5.http.ssl.TLS;
import org.apache.hc.core5.ssl.SSLContexts;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.MapperFeature;
import tools.jackson.dataformat.xml.XmlMapper;

import java.util.Map;

import static org.eclipse.persistence.platform.xml.XMLPlatformFactory.XML_PLATFORM_PROPERTY;

/**
 * Abstract base class for IDOL clients, which builds the AciService and ProcessorFactory.
 */
@AllArgsConstructor(access = AccessLevel.PROTECTED)
public abstract class AbstractIdolClient {
    public static final ErrorProcessor errorProcessor = new ErrorProcessor();

    protected static final HttpClient httpClient = HttpClients.custom()
            .setConnectionManager(PoolingHttpClientConnectionManagerBuilder.create()
                    .setSSLSocketFactory(SSLConnectionSocketFactoryBuilder.create()
                            .setSslContext(SSLContexts.createSystemDefault())
                            .setTlsVersions(TLS.V_1_3)
                            .build())
                    .build())
            .useSystemProperties()
            .build();
    protected static final ProcessorFactory processorFactory =
            // use the EclipseLink JAXB provider because the default GlassFish creates a new transformer factory every
            // time unmarshal is called, causing huge performance issues
            new ProcessorFactoryImpl(new Jaxb2MarshallerFactory(Map.of(
                    JAXBContext.JAXB_CONTEXT_FACTORY, "org.eclipse.persistence.jaxb.JAXBContextFactory"
            )));
    @Getter protected final AciService aciService;

    protected static final XmlMapper xmlMapper = XmlMapper.builder()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
            .configure(MapperFeature.ACCEPT_CASE_INSENSITIVE_PROPERTIES, true)
            .build();

    static {
        System.setProperty(XML_PLATFORM_PROPERTY, "com.hp.autonomy.searchcomponents.idol.jaxb2.OptimisedJAXPPlatform");
    }

    protected static AciService buildAciService(
            final AciServerDetails.TransportProtocol protocol,
            final String host,
            final int port,
            final String path,
            final EncryptionCodec encryptionCodec
    ) {
        final AciHttpClientImpl aciClient = new AciHttpClientImpl(httpClient);
        aciClient.setUsePostMethod(true);
        final AciServerDetails serverDetails = new AciServerDetails(protocol, host, port, path == null ? "/" : path);
        serverDetails.setEncryptionCodec(encryptionCodec);
        return new AciServiceImpl(aciClient, serverDetails);
    }

}
