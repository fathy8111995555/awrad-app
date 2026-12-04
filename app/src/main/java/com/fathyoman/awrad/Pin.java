package com.fathyoman.awrad;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import java.security.MessageDigest;

/**
 * Fathy 42876171: numeric PIN gate for admin mode, replacing the biometric gate.
 * First use asks to set a PIN (entered twice); it is stored only as a salted
 * PBKDF2 hash (random salt, 5-miss delay) on this device. The PIN is never shown and never leaves the phone.
 * Bio.java stays for the dev-edition gate.
 */
final class Pin {
    private Pin() {
    }

    private static final String PREF = "awrad_pin";
    private static final String KEY = "pin_hash_v1";
    private static final String SALT = "awrad.pin.v1:";

    static boolean has(Context c) {
        return c.getSharedPreferences(PREF, 0).contains(KEY);
    }

    private static final String LOCK_FAILS = "fails_v1";
    private static final String LOCK_UNTIL = "lock_until_v1";
    private static final int PBKDF2_ROUNDS = 100000;

    /** Milliseconds left on the wrong-PIN delay, or 0 when a PIN can be tried now. */
    static long lockedMs(Context c) {
        long left = c.getSharedPreferences(PREF, 0).getLong(LOCK_UNTIL, 0L) - System.currentTimeMillis();
        return left > 0 ? left : 0;
    }

    static boolean check(Context c, String pin) {
        android.content.SharedPreferences sp = c.getSharedPreferences(PREF, 0);
        if (lockedMs(c) > 0) {
            return false;
        }
        String stored = sp.getString(KEY, "");
        boolean ok;
        if (stored.startsWith("v2:")) {
            String[] p = stored.split(":");
            ok = p.length == 3 && p[2].equals(pbkdf2(pin, p[1]));
        } else {
            // old SHA-256 hash from a previous version: accept it once, then upgrade it
            String h = hash(pin);
            ok = h != null && h.equals(stored);
            if (ok) {
                set(c, pin);
            }
        }
        if (ok) {
            sp.edit().putInt(LOCK_FAILS, 0).putLong(LOCK_UNTIL, 0L).apply();
        } else {
            int fails = sp.getInt(LOCK_FAILS, 0) + 1;
            long wait = 0;
            if (fails >= 5) {
                // 30 s after the 5th miss, doubling each time, capped at 30 minutes
                wait = Math.min(30000L << Math.min(fails - 5, 6), 1800000L);
            }
            sp.edit().putInt(LOCK_FAILS, fails).putLong(LOCK_UNTIL, wait > 0 ? System.currentTimeMillis() + wait : 0L).apply();
        }
        return ok;
    }

    private static void lockedToast(Context c) {
        long s = (lockedMs(c) + 999) / 1000;
        Toast.makeText(c, "محاولات كتير غلط. استنى " + s + " ثانية وجرّب تاني", Toast.LENGTH_LONG).show();
    }

    static void set(Context c, String pin) {
        byte[] salt = new byte[16];
        new java.security.SecureRandom().nextBytes(salt);
        StringBuilder sb = new StringBuilder();
        for (byte x : salt) {
            sb.append(Character.forDigit((x >> 4) & 15, 16)).append(Character.forDigit(x & 15, 16));
        }
        String h = pbkdf2(pin, sb.toString());
        if (h != null) {
            c.getSharedPreferences(PREF, 0).edit().putString(KEY, "v2:" + sb + ":" + h)
                    .putInt(LOCK_FAILS, 0).putLong(LOCK_UNTIL, 0L).apply();
        }
    }

    private static String pbkdf2(String pin, String saltHex) {
        try {
            byte[] salt = new byte[saltHex.length() / 2];
            for (int i = 0; i < salt.length; i++) {
                salt[i] = (byte) Integer.parseInt(saltHex.substring(2 * i, 2 * i + 2), 16);
            }
            javax.crypto.SecretKeyFactory f = javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1");
            byte[] d = f.generateSecret(new javax.crypto.spec.PBEKeySpec(pin.toCharArray(), salt, PBKDF2_ROUNDS, 256)).getEncoded();
            StringBuilder sb = new StringBuilder(d.length * 2);
            for (byte x : d) {
                sb.append(Character.forDigit((x >> 4) & 15, 16)).append(Character.forDigit(x & 15, 16));
            }
            return sb.toString();
        } catch (Exception e) {
            return null;
        }
    }

    /** Legacy format (v1), kept only to read old stored PINs. */
    private static String hash(String pin) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest((SALT + pin).getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder(d.length * 2);
            for (byte b : d) {
                sb.append(Character.forDigit((b >> 4) & 15, 16));
                sb.append(Character.forDigit(b & 15, 16));
            }
            return sb.toString();
        } catch (Exception e) {
            return null;
        }
    }

    private static EditText pinField(Activity a, String hint) {
        EditText e = new EditText(a);
        e.setHint(hint);
        e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        e.setGravity(Gravity.CENTER);
        return e;
    }

    private static boolean valid(String p) {
        int n = p.length();
        if (n < 4 || n > 8) {
            return false;
        }
        for (int i = 0; i < n; i++) {
            if (!Character.isDigit(p.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    /** Every admin gate calls this: set a PIN on first use, otherwise ask for it. */
    static void gate(final Activity a, final Runnable ok) {
        if (!has(a)) {
            setPinDialog(a, "اضبط الرقم السري للإدارة (من 4 لـ 8 أرقام)", ok);
            return;
        }
        final EditText input = pinField(a, "الرقم السري");
        new ImgBuilder(a)
                .setTitle("الإدارة")
                .setView(input)
                .setPositiveButton("دخول", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        if (lockedMs(a) > 0) {
                            lockedToast(a);
                        } else if (check(a, input.getText().toString().trim())) {
                            ok.run();
                        } else if (lockedMs(a) > 0) {
                            lockedToast(a);
                        } else {
                            Toast.makeText(a, "الرقم السري غير صحيح", Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private static LinearLayout box(Activity a, EditText... fields) {
        LinearLayout v = new LinearLayout(a);
        v.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(a, 18);
        v.setPadding(pad, pad / 2, pad, 0);
        for (EditText f : fields) {
            v.addView(f);
        }
        return v;
    }

    private static void setPinDialog(final Activity a, String title, final Runnable ok) {
        final EditText p1 = pinField(a, "الرقم السري الجديد");
        final EditText p2 = pinField(a, "تأكيد الرقم السري");
        final AlertDialog dlg = new ImgBuilder(a)
                .setTitle(title)
                .setView(box(a, p1, p2))
                .setPositiveButton("حفظ", null)
                .setNegativeButton("إلغاء", null)
                .create();
        dlg.show();
        dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String p1v = p1.getText().toString().trim();
                String p2v = p2.getText().toString().trim();
                if (!valid(p1v)) {
                    Toast.makeText(a, "الرقم السري من 4 لـ 8 أرقام", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (!p1v.equals(p2v)) {
                    Toast.makeText(a, "الرقمان غير متطابقين", Toast.LENGTH_SHORT).show();
                    return;
                }
                set(a, p1v);
                dlg.dismiss();
                if (ok != null) {
                    ok.run();
                }
            }
        });
    }

    /** Change the PIN from inside admin mode: verify the old one first. */
    static void changeDialog(final Activity a) {
        if (!has(a)) {
            setPinDialog(a, "اضبط الرقم السري للإدارة (من 4 لـ 8 أرقام)", new Runnable() {
                @Override
                public void run() {
                    Toast.makeText(a, "تم حفظ الرقم السري", Toast.LENGTH_SHORT).show();
                }
            });
            return;
        }
        final EditText oldP = pinField(a, "الرقم السري الحالي");
        final EditText p1 = pinField(a, "الرقم السري الجديد");
        final EditText p2 = pinField(a, "تأكيد الرقم الجديد");
        final AlertDialog dlg = new ImgBuilder(a)
                .setTitle("تغيير الرقم السري")
                .setView(box(a, oldP, p1, p2))
                .setPositiveButton("حفظ", null)
                .setNegativeButton("إلغاء", null)
                .create();
        dlg.show();
        dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (lockedMs(a) > 0) {
                    lockedToast(a);
                    return;
                }
                if (!check(a, oldP.getText().toString().trim())) {
                    Toast.makeText(a, "الرقم الحالي غير صحيح", Toast.LENGTH_SHORT).show();
                    return;
                }
                String p1v = p1.getText().toString().trim();
                String p2v = p2.getText().toString().trim();
                if (!valid(p1v)) {
                    Toast.makeText(a, "الرقم السري من 4 لـ 8 أرقام", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (!p1v.equals(p2v)) {
                    Toast.makeText(a, "الرقمان غير متطابقين", Toast.LENGTH_SHORT).show();
                    return;
                }
                set(a, p1v);
                dlg.dismiss();
                Toast.makeText(a, "تم تغيير الرقم السري", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
