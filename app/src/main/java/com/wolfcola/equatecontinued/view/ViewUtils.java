package com.wolfcola.equatecontinued.view;

import android.content.Context;
import android.text.Html;
import android.text.Spanned;
import android.view.Gravity;
import android.widget.Toast;

import com.wolfcola.equatecontinued.R;

public class ViewUtils {
    public static void toastLongCentered(String text, Context c) {
        final Toast toast = Toast.makeText(c, text, Toast.LENGTH_LONG);
        toast.setGravity(Gravity.CENTER, 0, 0);
        toast.show();
    }

    static void toastCentered(String text, Context c) {
        final Toast toast = Toast.makeText(c, text, Toast.LENGTH_SHORT);
        toast.setGravity(Gravity.CENTER, 0, 0);
        toast.show();
    }

    public static void toastLong(String text, Context c) {
        final Toast toast = Toast.makeText(c, text, Toast.LENGTH_LONG);
        toast.show();
    }

    public static void toastLong(int id, Context c) {
        final Toast toast = Toast.makeText(c, c.getText(id), Toast.LENGTH_LONG);
        toast.show();
    }

    public static void toast(String text, Context c) {
        final Toast toast = Toast.makeText(c, text, Toast.LENGTH_SHORT);
        toast.show();
    }

    public static Spanned fromHtml(String html) {
        return Html.fromHtml(html, Html.FROM_HTML_MODE_LEGACY);
    }

    /**
     * @param context provided to access Resources
     * @return the timeout for a long click in milliseconds
     */
    static int getLongClickTimeout(Context context) {
        return context.getResources().getInteger(R.integer.long_click_timeout);
    }
}
