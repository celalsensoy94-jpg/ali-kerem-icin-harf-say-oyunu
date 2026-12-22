package com.alikerem.harfsayi;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Shows the game page from the app's assets and lends it the phone's text-to-speech. */
public class MainActivity extends Activity implements TextToSpeech.OnInitListener {
    private static final Locale TR = new Locale("tr", "TR");
    /** Back button: close the open sheet or go back to the home screen; false leaves the app. */
    private static final String BACK_JS = "(function(){function on(i){var e=document.getElementById(i);return e&&!e.hidden}"
            + "if(on('parent')){document.getElementById('pDone').click();return true}"
            + "if(on('cele')){document.getElementById('cHome').click();return true}"
            + "var g=document.getElementById('game');if(g&&g.classList.contains('on')){document.getElementById('homeBtn').click();return true}"
            + "return false})()";

    private WebView web;
    private TextToSpeech tts;
    private volatile boolean ttsReady;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        web = new WebView(this);
        web.setBackgroundColor(0);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(true);
        s.setTextZoom(100);
        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                if (url.startsWith("file:")) return false;
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                } catch (Exception ignored) {
                }
                return true;
            }
        });
        web.addJavascriptInterface(new Speech(), "AndroidTTS");
        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");
        tts = new TextToSpeech(this, this);
    }

    @Override
    public void onInit(int status) {
        if (status != TextToSpeech.SUCCESS || tts == null) return;
        try {
            tts.setLanguage(TR);
        } catch (Exception ignored) {
        }
        ttsReady = true;
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (web != null) web.evaluateJavascript("window.ntReady&&window.ntReady()", null);
            }
        });
    }

    @Override
    public void onBackPressed() {
        web.evaluateJavascript(BACK_JS, new ValueCallback<String>() {
            @Override
            public void onReceiveValue(String handled) {
                if (!"true".equals(handled)) leave();
            }
        });
    }

    private void leave() {
        super.onBackPressed();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (tts != null) tts.stop();
        web.onPause();
        web.pauseTimers();
    }

    @Override
    protected void onResume() {
        super.onResume();
        web.resumeTimers();
        web.onResume();
    }

    @Override
    protected void onDestroy() {
        if (tts != null) {
            tts.shutdown();
            tts = null;
        }
        if (web != null) {
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }

    /** Called by the page as window.AndroidTTS; runs on a WebView background thread. */
    public class Speech {
        @JavascriptInterface
        public String voices() {
            JSONArray out = new JSONArray();
            TextToSpeech t = tts;
            if (!ttsReady || t == null) return out.toString();
            try {
                Set<Voice> all = t.getVoices();
                Voice def = t.getVoice();
                final String defName = def != null ? def.getName() : "";
                List<Voice> tr = new ArrayList<Voice>();
                if (all != null) {
                    for (Voice v : all) {
                        Locale l = v.getLocale();
                        Set<String> f = v.getFeatures();
                        boolean missing = f != null && f.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED);
                        if (l != null && "tr".equals(l.getLanguage()) && !missing) tr.add(v);
                    }
                }
                Collections.sort(tr, new Comparator<Voice>() {
                    @Override
                    public int compare(Voice a, Voice b) {
                        int ra = rank(a, defName), rb = rank(b, defName);
                        return ra != rb ? ra - rb : a.getName().compareTo(b.getName());
                    }
                });
                int n = 0;
                for (Voice v : tr) {
                    JSONObject o = new JSONObject();
                    boolean net = v.isNetworkConnectionRequired();
                    o.put("name", v.getName());
                    o.put("lang", "tr-TR");
                    o.put("localService", !net);
                    o.put("label", "Ses " + (++n) + (net ? " (internet gerekir)" : ""));
                    out.put(o);
                }
            } catch (Exception ignored) {
            }
            return out.toString();
        }

        @JavascriptInterface
        public void speak(String text, float rate, String voiceName, boolean queue) {
            TextToSpeech t = tts;
            if (!ttsReady || t == null || text == null) return;
            try {
                boolean set = false;
                if (voiceName != null && voiceName.length() > 0) {
                    Set<Voice> all = t.getVoices();
                    if (all != null) {
                        for (Voice v : all) {
                            if (v.getName().equals(voiceName)) {
                                set = t.setVoice(v) == TextToSpeech.SUCCESS;
                                break;
                            }
                        }
                    }
                }
                if (!set) t.setLanguage(TR);
                t.setSpeechRate(rate > 0 ? rate : 1f);
                t.setPitch(1f);
                t.speak(text, queue ? TextToSpeech.QUEUE_ADD : TextToSpeech.QUEUE_FLUSH, null, "u" + System.nanoTime());
            } catch (Exception ignored) {
            }
        }

        @JavascriptInterface
        public void stop() {
            TextToSpeech t = tts;
            try {
                if (t != null) t.stop();
            } catch (Exception ignored) {
            }
        }
    }

    private static int rank(Voice v, String defName) {
        if (v.getName().equals(defName)) return 0;
        return v.isNetworkConnectionRequired() ? 2 : 1;
    }
}
