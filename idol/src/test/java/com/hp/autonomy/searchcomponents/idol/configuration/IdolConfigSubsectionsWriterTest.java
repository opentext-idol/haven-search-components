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
import java.nio.charset.StandardCharsets;

public class IdolConfigSubsectionsWriterTest {

    @Test
    public void testWriteHeading() throws Exception {
        final IdolConfigSubsectionsWriter subsections = new IdolConfigSubsectionsWriter();
        subsections.writeHeading("Blue");
        subsections.writeHeading("Green");
        subsections.writeHeading("Orange");
        final String cfg = toCfg(subsections);

        Assertions.assertEquals("""
                0=Blue
                1=Green
                2=Orange

                [Blue]
                
                [Green]
                
                [Orange]
                """, cfg);
    }

    @Test
    public void testWriteHeading_duplicate() throws Exception {
        final IdolConfigSubsectionsWriter subsections = new IdolConfigSubsectionsWriter();
        subsections.writeHeading("Blue");
        subsections.writeHeading("Green");
        Assertions.assertThrows(IllegalArgumentException.class, () -> subsections.writeHeading("Blue"));
    }

    @Test
    public void testWriteHeading_generated() throws Exception {
        final IdolConfigSubsectionsWriter subsections = new IdolConfigSubsectionsWriter();
        subsections.writeHeading();
        subsections.writeHeading();
        subsections.writeHeading();
        final String cfg = toCfg(subsections);

        Assertions.assertEquals("""
                0=Section0
                1=Section1
                2=Section2

                [Section0]
                
                [Section1]
                
                [Section2]
                """, cfg);
    }

    @Test
    public void testWriteHeading_generated_customPrefix() throws Exception {
        final IdolConfigSubsectionsWriter subsections = new IdolConfigSubsectionsWriter("Custom");
        subsections.writeHeading();
        subsections.writeHeading();
        final String cfg = toCfg(subsections);

        Assertions.assertEquals("""
                0=Custom0
                1=Custom1

                [Custom0]
                
                [Custom1]
                """, cfg);
    }

    @Test
    public void testWriteValue() throws Exception {
        final IdolConfigSubsectionsWriter subsections = new IdolConfigSubsectionsWriter();
        subsections.writeHeading("Blue");
        subsections.writeValue("Host", "example.com");
        subsections.writeValue("Port", "123");
        subsections.writeHeading("Green");
        subsections.writeValue("Host", "example.com");
        subsections.writeValue("Port", "456");
        final String cfg = toCfg(subsections);

        Assertions.assertEquals("""
                0=Blue
                1=Green

                [Blue]
                Host=example.com
                Port=123
                
                [Green]
                Host=example.com
                Port=456
                """, cfg);
    }

    @Test
    public void testWriteValue_beforeHeading() throws Exception {
        final IdolConfigSubsectionsWriter subsections = new IdolConfigSubsectionsWriter();
        Assertions.assertThrows(IllegalArgumentException.class, () -> subsections.writeValue("Host", "example.com"));
    }

    private String toCfg(final IdolConfigSubsectionsWriter subsectionsWriter) throws Exception {
        final ByteArrayOutputStream outStream = new ByteArrayOutputStream();
        try (final IdolConfigWriterImpl writer = new IdolConfigWriterImpl(outStream)) {
            subsectionsWriter.write(writer);
        }
        return outStream.toString(StandardCharsets.UTF_8);
    }

}
