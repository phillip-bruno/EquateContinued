package com.wolfcola.equatecontinued.unit.updater;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.Date;
import java.util.HashMap;

/**
 * This class parses JSON stream from Coinpaprika of crypto
 * currencies and outputs a HashMap of symbols with their current exchange rate
 */
public class CoinpaprikaParser extends CurrencyURLParser {
    private static final String COINPAPRIKA_API_URL =
            "https://api.coinpaprika.com/v1/tickers";

    public CoinpaprikaParser() {
        super(COINPAPRIKA_API_URL);
    }

    @Override
    HashMap<String, Entry> extractEntries(String body) throws JSONException {
        JSONArray jArray = new JSONArray(body);
        HashMap<String, Entry> result = new HashMap<>();
        HashMap<String, Integer> bestRanks = new HashMap<>();

        for (int i = 0; i < jArray.length(); i++) {
            Object obj = jArray.get(i);

            if (obj instanceof JSONObject jObj) {
                String symbol = jObj.getString("symbol");

                //different coins can have the same symbol, keep the best ranked one
                //(a rank of 0 means that the coin has no rank)
                int rank = jObj.optInt("rank", 0);
                if (rank <= 0)
                    rank = Integer.MAX_VALUE;
                Integer bestRank = bestRanks.get(symbol);
                if (bestRank != null && bestRank <= rank)
                    continue;

                JSONObject jObjUSD = jObj.getJSONObject("quotes").getJSONObject("USD");

                // invert the price, want currencies in 1/$'s
                double price = 1.0 / jObjUSD.getDouble("price");
                if (!isValidRate(price))
                    continue;

                Date date = parseDate("yyyy-MM-dd'T'HH:mm:ssX", jObj.getString("last_updated"));

                Entry entry = new Entry(price, symbol, date);
                result.put(symbol, entry);
                bestRanks.put(symbol, rank);
            }
        }
        return result;
    }
}
