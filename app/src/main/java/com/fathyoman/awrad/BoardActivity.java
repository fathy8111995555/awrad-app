package com.fathyoman.awrad;

import android.app.Activity;
import android.os.Bundle;

/** لوحة اليوم full-screen shell around BoardView. The same content lives in
 *  the home screen's right-edge drawer; this screen stays for deep links
 *  (settings, simple-home mode). */
public class BoardActivity extends Activity {

    private BoardView board;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        /* النسخ الاحتياطي التلقائي (كل 24 ساعة) أُوقف بطلب المستخدم؛ النسخ اليدوي فقط */
        try {
            board = new BoardView(this);
            setContentView(board);
            Reminders.maybeShowSummary(this);
        } catch (Throwable e) {
            Data.saveCrash(e);
            setContentView(Ui.text(this, "تعذر فتح الصفحة", 18f, Ui.GOLD));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (board != null) {
            board.refresh();
        }
    }
}
