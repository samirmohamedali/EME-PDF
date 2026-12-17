package com.drawings.viewer;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.*;
import java.io.InputStream;

public class MainActivity extends Activity {
  private static final String BASE = "https://app.local/";
  private ValueCallback<Uri[]> pending;

  @Override protected void onCreate(Bundle state) {
    super.onCreate(state);
    final Uri opened = getIntent().getData();
    WebView web = new WebView(this);
    web.getSettings().setJavaScriptEnabled(true);
    web.setWebViewClient(new WebViewClient() {
      @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest req) {
        String url = req.getUrl().toString();
        if (!url.startsWith(BASE)) return null;
        String name = url.substring(BASE.length());
        try {
          if (name.equals("open.pdf") && opened != null) {
            InputStream in = getContentResolver().openInputStream(opened);
            return new WebResourceResponse("application/pdf", null, in);
          }
          String type = name.endsWith(".js") ? "text/javascript" : "text/html";
          return new WebResourceResponse(type, "UTF-8", getAssets().open(name));
        } catch (Exception e) { return null; }
      }
      @Override public void onPageFinished(WebView v, String url) {
        if (opened == null) return;
        v.evaluateJavascript("say('جاري فتح الملف…');fetch('open.pdf').then(r=>r.arrayBuffer())"
          + ".then(b=>pdfjsLib.getDocument({data:b}).promise).then(d=>{doc=d;return show(1)})"
          + ".catch(()=>say('تعذّر فتح الملف'))", null);
      }
    });
    web.setWebChromeClient(new WebChromeClient() {
      @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams params) {
        if (pending != null) pending.onReceiveValue(null);
        pending = cb;
        Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
        pick.addCategory(Intent.CATEGORY_OPENABLE);
        pick.setType("application/pdf");
        startActivityForResult(pick, 1);
        return true;
      }
    });
    setContentView(web);
    web.loadUrl(BASE + "index.html");
  }

  @Override protected void onActivityResult(int request, int result, Intent data) {
    if (pending == null) return;
    pending.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(result, data));
    pending = null;
  }
}
