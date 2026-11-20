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

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

public class IdolConfigWriterImplTest {

    @Test
    public void testWriteHeading() throws Exception {
        final String cfg = withWriter(writer -> {
            writer.writeHeading("TestHeading");
        });
        Assertions.assertEquals("\n[TestHeading]\n", cfg);
    }

    @Test
    public void testWriteValue() throws Exception {
        final String cfg = withWriter(writer -> {
            writer.writeValue("PropName", "The value");
        });
        Assertions.assertEquals("PropName=The value\n", cfg);
    }

    @Test
    public void testWriteMultiple() throws Exception {
        final String cfg = withWriter(writer -> {
            writer.writeHeading("Server");
            writer.writeValue("Port", "123");
            writer.writeValue("IndexPort", "124");
        });
        Assertions.assertEquals("""
                
                [Server]
                Port=123
                IndexPort=124
                """, cfg);
    }

    @Test
    public void testWriteValues() throws Exception {
        final String cfg = withWriter(writer -> {
            final Map<String, Object> values = new LinkedHashMap<>();
            values.put("Host", "example.com");
            values.put("Port", 123);
            writer.writeValues(values);
        });
        Assertions.assertEquals("Host=example.com\nPort=123\n", cfg);
    }

    @Test
    public void testWriteSubsections() throws Exception {
        final String cfg = withWriter(writer -> {
            final IdolConfigSubsectionsWriter subsections = new IdolConfigSubsectionsWriter();
            subsections.writeHeading();
            subsections.writeValue("PropName", "The value");
            subsections.writeHeading();
            subsections.writeValue("Port", "123");
            writer.writeSubsections(subsections);
        });
        Assertions.assertEquals("""
                0=Section0
                1=Section1

                [Section0]
                PropName=The value

                [Section1]
                Port=123
                """, cfg);
    }

    private String withWriter(final FailableConsumer<IdolConfigWriter, IOException> fn) throws Exception {
        final ByteArrayOutputStream outStream = new ByteArrayOutputStream();
        try (final IdolConfigWriterImpl writer = new IdolConfigWriterImpl(outStream)) {
            fn.accept(writer);
        }
        return outStream.toString(StandardCharsets.UTF_8);
    }


    @FunctionalInterface
    public interface FailableConsumer<T, E extends Exception> {

        void accept(T value) throws E;

    }

}
