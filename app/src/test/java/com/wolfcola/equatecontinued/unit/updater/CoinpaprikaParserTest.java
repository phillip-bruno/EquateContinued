package com.wolfcola.equatecontinued.unit.updater;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;

public class CoinpaprikaParserTest {

    private static String ticker(String symbol, int rank, double price) {
        return "{\"symbol\":\"" + symbol + "\",\"rank\":" + rank
                + ",\"last_updated\":\"2026-01-02T03:04:05Z\",\"quotes\":{\"USD\":{\"price\":" + price + "}}}";
    }

    private static HashMap<String, CurrencyURLParser.Entry> parse(String... tickers) throws Exception {
        String json = "[" + String.join(",", tickers) + "]";
        return new CoinpaprikaParser().parse(
                new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    public void sharedSymbolUsesBestRankedCoin() throws Exception {
        String siacoin = ticker("SC", 300, 0.5);
        String sharkCat = ticker("SC", 1500, 0.25);

        assertEquals(2, parse(siacoin, sharkCat).get("SC").price(), 0);
        assertEquals(2, parse(sharkCat, siacoin).get("SC").price(), 0);
    }

    @Test
    public void coinWithoutRankDoesNotReplaceRankedCoin() throws Exception {
        String ranked = ticker("SC", 300, 0.5);
        String unranked = ticker("SC", 0, 0.25);

        assertEquals(2, parse(ranked, unranked).get("SC").price(), 0);
        assertEquals(2, parse(unranked, ranked).get("SC").price(), 0);
        assertEquals(4, parse(unranked).get("SC").price(), 0);
    }

    @Test
    public void coinWithoutPriceIsSkipped() throws Exception {
        assertFalse(parse(ticker("SC", 300, 0)).containsKey("SC"));
        //a worse ranked coin with a price is better than no price
        assertEquals(4, parse(ticker("SC", 300, 0), ticker("SC", 1500, 0.25)).get("SC").price(), 0);
    }

    @Test
    public void unknownDateFormatUsesTheCurrentDate() throws Exception {
        String ticker = ticker("SC", 300, 0.5).replace("2026-01-02T03:04:05Z", "yesterday");

        assertNotNull(parse(ticker).get("SC").date());
    }
}
