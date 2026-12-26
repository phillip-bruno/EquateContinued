package com.wolfcola.equatecontinued.unit.updater;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;

/**
 * This class parses JSON feed from
 * http://www.floatrates.com/daily/usd.json
 */
public class FloatRateParser extends CurrencyURLParser {
    private static final String FLOAT_RATE_API_URL =
            "https://www.floatrates.com/daily/usd.json";

    public FloatRateParser() {
        super(FLOAT_RATE_API_URL);
    }

    /**
     * Takes the complete JSON object of currency data and extracts each currency
     * field, price and date, and puts them into a HashMap of Entries to return
     *
     * @param body is the complete JSON object of currency data
     * @return a HashMap of Entries
     * @throws JSONException if JSON object's key doesn't return valid data
     */
    @Override
    HashMap<String, Entry> extractEntries(String body) throws JSONException {
        JSONObject rawJson = new JSONObject(body);
        HashMap<String, Entry> entries = new HashMap<>();

        for (Iterator<String> it = rawJson.keys(); it.hasNext(); ) {
            String key = it.next();
            JSONObject currency = rawJson.getJSONObject(key);
            String name = currency.getString("code");
            double rate = currency.getDouble("rate");
            if (!isValidRate(rate))
                continue;
            Date date = parseDate("EEE, dd LLL yyyy HH:mm:ss z", currency.getString("date"));

            Entry entry = new Entry(rate, name, date);
            entries.put(name, entry);
        }
        return entries;
    }
}
