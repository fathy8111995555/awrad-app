package com.fathyoman.awrad;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.webkit.JsPromptResult;
import android.webkit.JsResult;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.widget.EditText;

/**
 * alert()/confirm()/prompt() do nothing on a WebView with no WebChromeClient: confirm() returns
 * false silently, so a delete button either does nothing or deletes without asking. These screens
 * had no client at all. Installed here in one place; the tools WebView has its own client and is
 * left alone.
 */
final class WebDialogs {

    private WebDialogs() {
    }

    static void install(final Activity a, WebView w) {
        if (a == null || w == null) {
            return;
        }
        w.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onJsAlert(WebView v, String url, String msg, final JsResult r) {
                new AlertDialog.Builder(a).setMessage(msg)
                        .setPositiveButton("موافق", new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface d, int x) {
                                r.confirm();
                            }
                        })
                        .setOnCancelListener(new DialogInterface.OnCancelListener() {
                            public void onCancel(DialogInterface d) {
                                r.cancel();
                            }
                        }).show();
                return true;
            }

            @Override
            public boolean onJsConfirm(WebView v, String url, String msg, final JsResult r) {
                new AlertDialog.Builder(a).setMessage(msg)
                        .setPositiveButton("موافق", new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface d, int x) {
                                r.confirm();
                            }
                        })
                        .setNegativeButton("إلغاء", new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface d, int x) {
                                r.cancel();
                            }
                        })
                        .setOnCancelListener(new DialogInterface.OnCancelListener() {
                            public void onCancel(DialogInterface d) {
                                r.cancel();
                            }
                        }).show();
                return true;
            }

            @Override
            public boolean onJsPrompt(WebView v, String url, String msg, String def,
                    final JsPromptResult r) {
                final EditText in = new EditText(a);
                in.setText(def == null ? "" : def);
                new AlertDialog.Builder(a).setMessage(msg).setView(in)
                        .setPositiveButton("موافق", new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface d, int x) {
                                r.confirm(in.getText().toString());
                            }
                        })
                        .setNegativeButton("إلغاء", new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface d, int x) {
                                r.cancel();
                            }
                        })
                        .setOnCancelListener(new DialogInterface.OnCancelListener() {
                            public void onCancel(DialogInterface d) {
                                r.cancel();
                            }
                        }).show();
                return true;
            }
        });
    }
}
