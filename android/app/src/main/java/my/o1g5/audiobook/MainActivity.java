package my.o1g5.audiobook;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.util.Locale;

/** Wraps the web prototype (assets/index.html) in a full-screen WebView.
 *  Android WebView has no speechSynthesis, so books are read aloud with
 *  Android's own TextToSpeech through the "AndroidTTS" bridge (see tts-shim.js). */
public class MainActivity extends Activity {
    private WebView web;
    private TextToSpeech tts;
    private boolean ttsReady = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(Color.parseColor("#EDF2F6"));
        web = new WebView(this);
        setContentView(web);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(true);
        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient());

        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                tts.setLanguage(Locale.UK);
                ttsReady = true;
            }
        });
        tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            @Override public void onStart(String id) { send(id, "start", 0); }
            @Override public void onDone(String id) { send(id, "end", 0); }
            @Override public void onError(String id) { send(id, "error", 0); }
            @Override public void onRangeStart(String id, int start, int end, int frame) { send(id, "boundary", start); }
        });

        web.addJavascriptInterface(new Bridge(), "AndroidTTS");
        if (savedInstanceState != null) {
            web.restoreState(savedInstanceState);
        } else {
            web.loadUrl("file:///android_asset/index.html");
        }
    }

    private void send(final String id, final String type, final int charIndex) {
        runOnUiThread(() -> web.evaluateJavascript(
                "window.__ttsEvent && window.__ttsEvent('" + id + "','" + type + "'," + charIndex + ")", null));
    }

    private class Bridge {
        @JavascriptInterface
        public void speak(String text, float rate, float volume, String id) {
            if (!ttsReady) { send(id, "error", 0); return; }
            tts.setSpeechRate(rate);
            Bundle params = new Bundle();
            params.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume);
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, params, id);
        }

        @JavascriptInterface
        public void cancel() { if (tts != null) tts.stop(); }

        @JavascriptInterface
        public boolean ready() { return ttsReady; }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        web.saveState(outState);
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack(); else super.onBackPressed();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (tts != null) tts.stop();
    }

    @Override
    protected void onDestroy() {
        if (tts != null) tts.shutdown();
        super.onDestroy();
    }
}
