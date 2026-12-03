package com.fathyoman.awrad;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashSet;
import java.util.Set;

/**
 * Cards the admin deleted from the Awliya list. Stored on the device (SharedPreferences), so a content pack,
 * an app update or a researcher batch that ships the same card again cannot bring it back: the page and the
 * gems list both skip these ids. Restoring removes the id again.
 */
final class AwlDeleted {
    private static final String PREFS = "awrad_awl_deleted";
    private static final String KEY = "ids";

    private AwlDeleted() {
    }

    private static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    static synchronized Set<String> ids(Context c) {
        return new HashSet<>(sp(c).getStringSet(KEY, new HashSet<String>()));
    }

    static boolean valid(String id) {
        return id != null && id.length() > 0 && id.length() < 120 && id.matches("[A-Za-z0-9_.\\-]+");
    }

    static String json(Context c) {
        StringBuilder b = new StringBuilder("[");
        boolean first = true;
        for (String i : ids(c)) {
            if (!first) {
                b.append(',');
            }
            first = false;
            b.append('"').append(i).append('"');
        }
        return b.append(']').toString();
    }

    static synchronized boolean add(Context c, String id) {
        if (!valid(id)) {
            return false;
        }
        Set<String> s = ids(c);
        s.add(id);
        boolean ok = sp(c).edit().putStringSet(KEY, s).commit();
        AwGems.awliya = null;
        return ok;
    }

    static synchronized boolean remove(Context c, String id) {
        Set<String> s = ids(c);
        s.remove(id);
        boolean ok = sp(c).edit().putStringSet(KEY, s).commit();
        AwGems.awliya = null;
        return ok;
    }

    static synchronized boolean clear(Context c) {
        boolean ok = sp(c).edit().putStringSet(KEY, new HashSet<String>()).commit();
        AwGems.awliya = null;
        return ok;
    }
}
