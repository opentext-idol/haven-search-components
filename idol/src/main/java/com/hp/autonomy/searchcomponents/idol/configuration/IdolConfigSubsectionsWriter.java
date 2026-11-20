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

import lombok.RequiredArgsConstructor;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Write an IDOL config section with numbered subsections.
 */
@RequiredArgsConstructor
public class IdolConfigSubsectionsWriter implements IdolConfigWriter {
    /**
     * All generated section headings are prefixed with this value.
     */
    private final String namePrefix;
    /**
     * The number to use for the next generated section heading.
     */
    private int nextSectionNum = 0;
    /**
     * The most recently written section heading, if any.
     */
    private String currentSectionName = null;
    /**
     * Written sections and properties, as a map from heading to a map from property name to property value.  Preserves
     * ordering of sections and properties.
     */
    private final LinkedHashMap<String, LinkedHashMap<String, String>> data = new LinkedHashMap<>();

    /**
     * Use the default namePrefix, "Section".
     */
    public IdolConfigSubsectionsWriter() {
        this(null);
    }

    @Override
    public void writeHeading(final String name) throws IOException {
        if (data.containsKey(name)) {
            throw new IllegalArgumentException("Heading already exists: " + name);
        }

        currentSectionName = name;
        data.put(name, new LinkedHashMap<>());
    }

    /**
     * Write a subsection heading with a generated name.
     *
     * @return Generated heading name
     * @throws IOException
     */
    public String writeHeading() throws IOException {
        final String name = (namePrefix == null ? "Section" : namePrefix) + nextSectionNum;
        writeHeading(name);
        nextSectionNum++;
        return name;
    }

    @Override
    public void writeValue(final String name, final String value) throws IOException {
        if (currentSectionName == null) {
            throw new IllegalArgumentException("Cannot write a value before writing a heading");
        }

        data.get(currentSectionName).put(name, value);
    }

    /**
     * Take the sections that have been written to this instance, and write them to the given IDOL config writer as a
     * single section with subsections.
     *
     * @param writer
     * @throws IOException
     */
    public void write(final IdolConfigWriter writer) throws IOException {
        int i = 0;
        for (final String name : data.keySet()) {
            writer.writeValue(String.valueOf(i), name);
            i++;
        }

        for (final Map.Entry<String, LinkedHashMap<String, String>> section : data.entrySet()) {
            writer.writeHeading(section.getKey());
            for (final Map.Entry<String, String> value : section.getValue().entrySet()) {
                writer.writeValue(value.getKey(), value.getValue());
            }
        }
    }

}
