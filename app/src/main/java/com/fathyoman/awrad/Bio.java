package com.fathyoman.awrad;

import android.app.Activity;
import android.content.Context;
import android.hardware.biometrics.BiometricManager;
import android.hardware.biometrics.BiometricPrompt;
import android.os.Build;
import android.os.CancellationSignal;
import android.widget.Toast;

/**
 * Fingerprint / face unlock for the password gates (admin session, dev edition).
 * The password stays the fallback. A gate is "armed" for biometrics only after the
 * password was typed correctly once on this install (Fathy 42646457).
 * Needs Android 10+ (BiometricManager); older phones just use the password.
 */
final class Bio {
    private Bio() {
    }

    static boolean armed(Context c, String key) {
        return c.getSharedPreferences("awrad_bio", 0).getBoolean(key, false);
    }

    static void arm(Context c, String key) {
        c.getSharedPreferences("awrad_bio", 0).edit().putBoolean(key, true).apply();
    }

    /** BiometricManager status, or -1 when the phone is too old to ask. */
    static int status(Context c) {
        if (Build.VERSION.SDK_INT < 29) {
            return -1;
        }
        try {
            BiometricManager bm = c.getSystemService(BiometricManager.class);
            return bm == null ? -1 : bm.canAuthenticate();
        } catch (Throwable e) {
            return -1;
        }
    }

    static boolean usable(Context c) {
        return status(c) == 0; // BIOMETRIC_SUCCESS
    }

    /** Tells the user (once per open) why the fingerprint is not offered. */
    static void explainIfMissing(Context c) {
        if (status(c) == 11) { // BIOMETRIC_ERROR_NONE_ENROLLED
            Toast.makeText(c, "مفيش بصمة أو وش مسجّل على الجهاز. سجّله من إعدادات الأمان في أندرويد وبعدين تقدر تدخل بيه",
                    Toast.LENGTH_LONG).show();
        }
    }

    /**
     * Biometric first when armed and available; otherwise (or on cancel/failure) falls
     * through to the password box.
     */
    static void gate(final Activity a, final String key, String title, final Runnable ok, final Runnable password) {
        if (!armed(a, key) || !usable(a)) {
            if (armed(a, key)) {
                explainIfMissing(a);
            }
            password.run();
            return;
        }
        try {
            final java.util.concurrent.Executor ex = a.getMainExecutor();
            BiometricPrompt p = new BiometricPrompt.Builder(a)
                    .setTitle(title)
                    .setDescription("استخدم البصمة أو الوش للدخول")
                    .setNegativeButton("كلمة السر", ex, new android.content.DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(android.content.DialogInterface d, int w) {
                            password.run();
                        }
                    })
                    .build();
            p.authenticate(new CancellationSignal(), ex, new BiometricPrompt.AuthenticationCallback() {
                @Override
                public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult r) {
                    ok.run();
                }

                @Override
                public void onAuthenticationError(int code, CharSequence msg) {
                    // 10 = user cancelled, 13 = negative button (already routed)
                    if (code != 13 && code != 10) {
                        password.run();
                    }
                }
            });
        } catch (Throwable e) {
            password.run();
        }
    }
}
