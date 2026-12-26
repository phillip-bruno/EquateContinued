package com.wolfcola.equatecontinued.unit.updater;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;

/**
 * Generic class used to carry common methods used to download a collection of
 * currencies or similar from a URL, parse the contents, and load them into a
 * form that can be used to update the various currency units.
 */
public abstract class CurrencyURLParser {
    private final String mURL;


    public CurrencyURLParser(String url) {
        mURL = url;
    }


    /**
     * Download a collection of currencies at a given URL and pass it on
     * to a child for parsing.
     *
     * @throws IOException if there are problems finding URL. Deal with this
     *                     downstream with proper error handling. Throws {@link CurrencyParseException}
     *                     if there is a problem with the parsing function.
     */
    public HashMap<String, Entry> downloadAndParse()
            throws IOException, CurrencyParseException {
        InputStream stream = null;

        try {
            stream = downloadUrl(mURL);
            return parse(stream);
        } finally {
            if (stream != null) {
                stream.close();
            }
        }
    }


    /**
     * Method that is implemented by children in different ways, used to parse
     * the stream that is downloaded from the URL.
     *
     * @return a HashMap with filled with up to date currencies, with the symbol
     * as the key and Entries as the values
     */
    abstract HashMap<String, Entry> parse(InputStream stream) throws CurrencyParseException;


    /**
     * Given a string representation of a URL, sets up a connection and gets
     * an input stream.
     */
    private InputStream downloadUrl(String urlString) throws IOException {
        URL url = new URL(urlString);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setReadTimeout(10000 /* milliseconds */);
        conn.setConnectTimeout(15000 /* milliseconds */);
        conn.setRequestMethod("GET");
        conn.setDoInput(true);
        // Starts the query
        conn.connect();
        return conn.getInputStream();
    }


    /**
     * The app cannot save a rate that is not finite, and cannot divide by zero
     */
    static boolean isValidRate(double rate) {
        return Double.isFinite(rate) && rate > 0;
    }

    /**
     * @param pattern of the date, with the time zone
     * @param rawDate date in a format such as "Thu, 23 May 2019 00:00:01 GMT"
     * @return the parsed date, or the current date if rawDate has a different format
     */
    static Date parseDate(String pattern, String rawDate) {
        try {
            return new SimpleDateFormat(pattern, Locale.US).parse(rawDate);
        } catch (ParseException e) {
            return new Date();
        }
    }


    /**
     * Generic exception used when there are parsing errors
     */
    static class CurrencyParseException extends Exception {
        public CurrencyParseException(String message) {
            super(message);
        }
    }

    record Entry(double price, String symbol, Date date) {
    }
}
