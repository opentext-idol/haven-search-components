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

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeParseException;

public class IdolParametricValuesServiceTest {

    @Test
    public void testModernDate() {
        final ZonedDateTime expected = ZonedDateTime.of(2020, 6, 5, 10, 20, 30, 0, ZoneOffset.UTC);
        Assertions.assertEquals(expected, IdolParametricValuesService.parseDate("10:20:30 05/06/2020"));
    }

    @Test
    public void testYearOneAd() {
        final ZonedDateTime expected = ZonedDateTime.of(1, 1, 1, 0, 0, 0, 0, ZoneOffset.UTC);
        Assertions.assertEquals(expected, IdolParametricValuesService.parseDate("00:00:00 01/01/1"));
    }

    @Test
    public void testYearZero() {
        final ZonedDateTime expected = ZonedDateTime.of(0, 1, 1, 0, 0, 0, 0, ZoneOffset.UTC);
        Assertions.assertEquals(expected, IdolParametricValuesService.parseDate("00:00:00 01/01/0"));
    }

    @Test
    public void testYearOneBc() {
        final ZonedDateTime expected = ZonedDateTime.of(-1, 1, 1, 0, 0, 0, 0, ZoneOffset.UTC);
        Assertions.assertEquals(expected, IdolParametricValuesService.parseDate("00:00:00 01/01/1 BC"));
    }

    @Test
    public void testLargeBcDate() {
        final ZonedDateTime expected = ZonedDateTime.of(-500, 12, 31, 23, 59, 59, 0, ZoneOffset.UTC);
        Assertions.assertEquals(expected, IdolParametricValuesService.parseDate("23:59:59 31/12/500 BC"));
    }

    @Test
    public void testInvalidValue() {
        Assertions.assertThrows(DateTimeParseException.class,
                () -> IdolParametricValuesService.parseDate("not a date"));
    }

}
