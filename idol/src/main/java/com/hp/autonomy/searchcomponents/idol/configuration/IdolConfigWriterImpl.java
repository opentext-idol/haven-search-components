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

import lombok.AllArgsConstructor;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * IDOL config writer implementation that writes to a stream.  This implementation does not perform validation or
 * escaping of input values.
 */
@AllArgsConstructor
public class IdolConfigWriterImpl implements IdolConfigWriter, AutoCloseable {
    /**
     * Stream to write to.
     */
    private final OutputStream stream;

    /**
     * Write a token (heading, property name or property value).
     *
     * @param value
     * @throws IOException
     */
    private void write(final String value) throws IOException {
        stream.write(value.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public void writeHeading(final String name) throws IOException {
        write("\n[");
        write(name);
        write("]\n");
    }

    @Override
    public void writeValue(final String name, final String value) throws IOException {
        write(name);
        write("=");
        write(value);
        write("\n");
    }

    @Override
    public void close() throws IOException {
        stream.close();
    }

}
