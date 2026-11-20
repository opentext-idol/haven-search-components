/*
 * Copyright 2015-2017 Open Text.
 *
 * Licensed under the MIT License (the "License"); you may not use this file
 * except in compliance with the License.
 *
 * The only warranties for products and services of Open Text and its affiliates
 * and licensors ("Open Text") are as may be set forth in the express warranty
 * statements accompanying such products and services. Nothing herein should be
 * construed as constituting an additional warranty. Open Text shall not be
 * liable for technical or editorial errors or omissions contained herein. The
 * information contained herein is subject to change without notice.
 */

package com.hp.autonomy.searchcomponents.idol.parametricvalues;

import com.autonomy.aci.client.services.AciErrorException;
import com.hp.autonomy.searchcomponents.core.parametricvalues.ParametricValuesService;
import com.hp.autonomy.searchcomponents.idol.search.IdolQueryRestrictions;

import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;

/**
 * Idol extension to {@link ParametricValuesService}
 */
public interface IdolParametricValuesService extends ParametricValuesService<IdolParametricRequest, IdolQueryRestrictions, AciErrorException> {
    DateTimeFormatter DATE_FORMAT = DateTimeFormatter
            .ofPattern("HH:mm:ss dd/MM/u", Locale.ENGLISH).withZone(ZoneOffset.UTC);
    String BC_SUFFIX = " BC";

    /**
     * Parse a date in an IDOL GetQueryTagValues response.
     *
     * @param value Response date
     * @return Parsed date
     */
    static ZonedDateTime parseDate(final String value) throws DateTimeParseException {
        // Dates in GQTV responses use astronomical year numbering:
        //   1 AD     "0001" in ISO-8601      "1" in GQTV
        //   1 BC     "0000" in ISO-8601      "0" in GQTV
        //   2 BC     "-0001" in ISO-8601     "1 BC" in GQTV
        if (value.endsWith(BC_SUFFIX)) {
            final ZonedDateTime date = ZonedDateTime.parse(
                    value.substring(0, value.length() - BC_SUFFIX.length()), DATE_FORMAT);
            return date.withYear(-date.getYear());
        } else {
            return ZonedDateTime.parse(value, DATE_FORMAT);
        }
    }

}
