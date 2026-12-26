package com.wolfcola.equatecontinued.view;

import android.content.Context;
import android.text.Html;
import android.text.Spanned;
import android.view.Gravity;
import android.view.View;
import android.widget.Toast;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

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
     * Keeps the contents of view clear of the status bar and the navigation bar
     */
    static void padForSystemBars(View view) {
        ViewCompat.setOnApplyWindowInsetsListener(view, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }

    /**
     * @param context provided to access Resources
     * @return the timeout for a long click in milliseconds
     */
    static int getLongClickTimeout(Context context) {
        return context.getResources().getInteger(R.integer.long_click_timeout);
    }
}
