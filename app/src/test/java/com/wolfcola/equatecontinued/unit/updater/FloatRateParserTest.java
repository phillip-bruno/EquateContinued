package com.wolfcola.equatecontinued.unit.updater;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import org.junit.After;
import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HashMap;
import java.util.TimeZone;

public class FloatRateParserTest {
    private final TimeZone mOriginalZone = TimeZone.getDefault();

    @After
    public void tearDown() {
        TimeZone.setDefault(mOriginalZone);
    }

    private static HashMap<String, CurrencyURLParser.Entry> parse(String rate) throws Exception {
        String json = "{\"eur\":{\"code\":\"EUR\",\"rate\":" + rate
                + ",\"date\":\"Fri, 25 Dec 2026 14:55:04 GMT\"},"
                + "\"chf\":{\"code\":\"CHF\",\"rate\":2,\"date\":\"no date\"}}";
        return new FloatRateParser().parse(
                new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    public void dateUsesTheZoneOfTheFeed() throws Exception {
        TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"));

        assertEquals(Instant.parse("2026-12-25T14:55:04Z"),
                parse("0.9").get("EUR").date().toInstant());
    }

    @Test
    public void zeroRateIsSkipped() throws Exception {
        HashMap<String, CurrencyURLParser.Entry> rates = parse("0");

        assertFalse(rates.containsKey("EUR"));
        assertEquals(2, rates.get("CHF").price(), 0);
    }
}
