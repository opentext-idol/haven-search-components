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
package com.hp.autonomy.searchcomponents.idol.jaxb2;

import org.eclipse.persistence.internal.helper.XMLHelper;
import org.eclipse.persistence.platform.xml.XMLPlatformException;
import org.eclipse.persistence.platform.xml.jaxp.JAXPPlatform;
import org.w3c.dom.Document;

import javax.xml.parsers.DocumentBuilder;

/**
 * EclipseLink's {@link JAXPPlatform} creates a new document builder factory and document builder for each instance.
 * This implementation stores the document builder in a static field.
 */
public class OptimisedJAXPPlatform extends JAXPPlatform {
    private static final ThreadLocal<DocumentBuilder> documentBuilder = new ThreadLocal<>();

    // note: other methods use getDocumentBuilderFactory, but are more complex and don't cause performance issues with
    // our usage
    @Override
    public Document createDocument() throws XMLPlatformException {
        try {
            if (documentBuilder.get() == null) {
                documentBuilder.set(
                        XMLHelper.createDocumentBuilderFactory(isSecureProcessingDisabled()).newDocumentBuilder());
            }

            return documentBuilder.get().newDocument();
        } catch (final Exception e) {
            throw XMLPlatformException.xmlPlatformCouldNotCreateDocument(e);
        }
    }


}
