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
package com.hp.autonomy.searchcomponents.idol.configuration;

import java.io.IOException;
import java.util.Map;

/**
 * Write configuration in IDOL format.
 */
public interface IdolConfigWriter {

    /**
     * Write a section heading.
     *
     * @param name Heading name
     * @throws IOException
     */
    void writeHeading(final String name) throws IOException;

    /**
     * Write a property.
     *
     * @param name Property name
     * @param value Property value
     * @throws IOException
     */
    void writeValue(final String name, final String value) throws IOException;

    /**
     * Write multiple properties.
     *
     * @param values Map from property name to property value
     * @throws IOException
     */
    default void writeValues(final Map<String, Object> values) throws IOException {
        for (final Map.Entry<String, Object> entry : values.entrySet()) {
            writeValue(entry.getKey(), String.valueOf(entry.getValue()));
        }
    }

    /**
     * Write an entire section with numbered subsections.  The parent section heading is excluded.
     *
     * @param subsections Subsections definition
     * @throws IOException
     */
    default void writeSubsections(final IdolConfigSubsectionsWriter subsections) throws IOException {
        subsections.write(this);
    }

}
