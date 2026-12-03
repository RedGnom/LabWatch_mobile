package com.example.labwatch.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

// Многоступенчатый разбор received_at (TimeFormatUtil.parseToTime)
public class TimeFormatUtilTest {

    @Test
    public void parsesIsoWithMillisecondsAndOffset() {
        // Формат реального сервера и мока: миллисекунды + таймзона
        assertEquals("20:52:37", TimeFormatUtil.parseToTime("2026-11-22T20:52:37.613+05:00"));
    }

    @Test
    public void parsesPlainIso() {
        assertEquals("09:05:03", TimeFormatUtil.parseToTime("2026-11-22T09:05:03"));
    }

    @Test
    public void parsesHttpDateFormat() {
        assertEquals("20:52:37", TimeFormatUtil.parseToTime("Sat, 22 Nov 2026 20:52:37 GMT"));
    }

    @Test
    public void garbageReturnsNull() {
        assertNull(TimeFormatUtil.parseToTime("не дата вовсе"));
        assertNull(TimeFormatUtil.parseToTime(""));
        assertNull(TimeFormatUtil.parseToTime(null));
    }

    @Test
    public void parseToDateTime_isoWithOffset() {
        // Журнал инцидентов показывает дату и время вместе
        assertEquals("22.11 20:52", TimeFormatUtil.parseToDateTime("2026-11-22T20:52:37.613+05:00"));
    }

    @Test
    public void parseToDateTime_garbageReturnsNull() {
        assertNull(TimeFormatUtil.parseToDateTime("мусор"));
        assertNull(TimeFormatUtil.parseToDateTime(null));
    }
}
