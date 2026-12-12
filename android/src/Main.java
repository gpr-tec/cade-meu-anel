package br.app.madu.ciclo;

import android.app.*;
import android.os.*;
import android.content.*;
import android.net.Uri;
import android.provider.Settings;
import android.webkit.*;
import android.view.*;
import java.io.*;
import java.nio.charset.StandardCharsets;

public final class Main extends Activity {
    private WebView web;
    private android.widget.FrameLayout frame;
    private boolean ready;
    private final Runnable back = () -> web.evaluateJavascript("window.goBack && goBack()", result -> {
        if (!"true".equals(result)) finish();
    });

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        web = new WebView(this);
        frame = new android.widget.FrameLayout(this);
        frame.setBackgroundColor(0xfffbfdf8);
        frame.addView(web);
        web.setBackgroundColor(0xfffbfdf8);
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            frame.setOnApplyWindowInsetsListener((v, insets) -> {
                android.graphics.Insets i = insets.getInsets(WindowInsets.Type.systemBars()
                        | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                v.setPadding(i.left,i.top,i.right,i.bottom);
                return WindowInsets.CONSUMED;
            });
            getWindow().getInsetsController().setSystemBarsAppearance(24,24);
        }
        if (Build.VERSION.SDK_INT >= 33)
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(0, back::run);
        setContentView(frame);
        Alerts.channel(this);
        WebSettings settings = web.getSettings();
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setBlockNetworkLoads(true);
        settings.setJavaScriptEnabled(true);
        web.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r){return true;}
            @Override public void onPageFinished(WebView v,String url){ready=true;refresh();}
        });
        web.setWebChromeClient(new WebChromeClient());
        web.addJavascriptInterface(new Bridge(),"Device");
        try (InputStream input = getAssets().open("index.html")) {
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] bytes = new byte[8192];
            int count;
            while ((count=input.read(bytes))!=-1) buffer.write(bytes,0,count);
            web.loadDataWithBaseURL("https://madu.invalid/",new String(buffer.toByteArray(),StandardCharsets.UTF_8),
                    "text/html","UTF-8",null);
        } catch(IOException e){throw new IllegalStateException(e);}
    }

    public final class Bridge {
        @JavascriptInterface public String load(){return Alerts.store(Main.this).getString("data","");}
        @JavascriptInterface public boolean save(String text){return Alerts.save(Main.this,text);}
        @JavascriptInterface public boolean enabled(){return Alerts.enabled(Main.this);}
        @JavascriptInterface public boolean precise(){return Alerts.precise(Main.this);}
        @JavascriptInterface public boolean healthy(){return Alerts.store(Main.this).getBoolean("healthy",true);}
        @JavascriptInterface public void daily(boolean dark){
            runOnUiThread(()->{
                int color=dark?0xff103d31:0xfffafaf1;
                if(Build.VERSION.SDK_INT>=30){
                    android.graphics.drawable.GradientDrawable bars=new android.graphics.drawable.GradientDrawable(
                        android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,new int[]{color,0xfffafaf1});
                    frame.setBackground(bars);
                    getWindow().getInsetsController().setSystemBarsAppearance(
                        dark?0:WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS,
                        WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS);
                } else {
                    getWindow().setStatusBarColor(color);
                    getWindow().getDecorView().setSystemUiVisibility(dark?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
                }
            });
        }
        @JavascriptInterface public boolean motion(){return android.animation.ValueAnimator.areAnimatorsEnabled();}
        @JavascriptInterface public void pinWidget(){
            runOnUiThread(()->{
                android.appwidget.AppWidgetManager manager=android.appwidget.AppWidgetManager.getInstance(Main.this);
                if(manager.isRequestPinAppWidgetSupported() && manager.requestPinAppWidget(
                    new ComponentName(Main.this,CycleWidget.class),null,null))return;
                android.widget.Toast.makeText(Main.this,"Na tela inicial, toque e segure um espaço livre e escolha Widgets.",android.widget.Toast.LENGTH_LONG).show();
            });
        }
        @JavascriptInterface public void permission(){
            runOnUiThread(()->{
                if(Build.VERSION.SDK_INT>=33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0
                        && !Alerts.store(Main.this).getBoolean("asked",false)){
                    Alerts.store(Main.this).edit().putBoolean("asked",true).apply();
                    requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);
                } else openSettings(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()));
            });
        }
        @JavascriptInterface public void leaflet(int page){
            runOnUiThread(()->{
                try {startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(
                    "https://www.organon.com/brazil/wp-content/uploads/sites/33/2023/06/nuvaring_bula_paciente.pdf#page="+Math.min(15,Math.max(12,page)))));}
                catch(ActivityNotFoundException ex){android.widget.Toast.makeText(Main.this,
                    "Consulte a bula do NuvaRing no site da Organon Brasil.",android.widget.Toast.LENGTH_LONG).show();}
            });
        }
        @JavascriptInterface public void precision(){
            if(Build.VERSION.SDK_INT>=31) runOnUiThread(()->openSettings(new Intent(
                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+getPackageName()))));
        }
    }
    private void openSettings(Intent i){
        try {startActivity(i);} catch(ActivityNotFoundException e){
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));
        }
    }
    private void refresh(){
        Alerts.reconcile(this);
        if(ready) web.evaluateJavascript("window.refreshDevice && refreshDevice()",null);
    }
    @Override protected void onNewIntent(Intent intent){
        super.onNewIntent(intent);
        if(ready) web.evaluateJavascript("window.openReminder && openReminder("+("br.app.madu.ciclo.TODAY".equals(intent.getAction()))+")",null);
    }
    @Override protected void onResume(){super.onResume();refresh();}
    @Override public void onRequestPermissionsResult(int code,String[] p,int[] results){refresh();}
    @Override public void onBackPressed(){back.run();}
    @Override public void onDestroy(){web.destroy();super.onDestroy();}
}
