package ir.haghkharid.app;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public class MainActivity extends Activity {
    private WebView webView;
    static final String CHANNEL_ID = "hagh_kharid_reminders";
    static final String PREFS = "hagh_kharid_alarms";

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        createChannel();
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 71);
        }
        webView = new WebView(this);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(true);
        webView.addJavascriptInterface(new ReminderBridge(this), "AndroidBridge");
        webView.setWebViewClient(new WebViewClient());
        setContentView(webView);
        webView.loadUrl("file:///android_asset/index.html");
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "یادآوری‌های حق‌خرید", NotificationManager.IMPORTANCE_DEFAULT);
            channel.setDescription("یادآوری پایان گارانتی و مهلت مرجوعی");
            getSystemService(NotificationManager.class).createNotificationChannel(channel);
        }
    }

    static void scheduleReminder(Context context, String key, long time, String title, String body) {
        if (time <= System.currentTimeMillis()) return;
        Intent intent = new Intent(context, ReminderReceiver.class);
        intent.putExtra("key", key);
        intent.putExtra("title", title);
        intent.putExtra("body", body);
        int requestCode = key.hashCode() & 0x7fffffff;
        PendingIntent pending = PendingIntent.getBroadcast(context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));
        AlarmManager alarms = (AlarmManager) context.getSystemService(ALARM_SERVICE);
        if (alarms != null) alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pending);
    }

    static void cancelReminder(Context context, String key) {
        Intent intent = new Intent(context, ReminderReceiver.class);
        int requestCode = key.hashCode() & 0x7fffffff;
        PendingIntent pending = PendingIntent.getBroadcast(context, requestCode, intent,
            PendingIntent.FLAG_NO_CREATE | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));
        if (pending != null) {
            AlarmManager alarms = (AlarmManager) context.getSystemService(ALARM_SERVICE);
            if (alarms != null) alarms.cancel(pending);
            pending.cancel();
        }
        context.getSharedPreferences(PREFS, MODE_PRIVATE).edit().remove(key).apply();
    }

    public static class ReminderBridge {
        private final Context context;
        ReminderBridge(Context context) { this.context = context.getApplicationContext(); }

        @JavascriptInterface public void schedule(String key, long time, String title, String body) {
            if (key == null || title == null || body == null || time <= System.currentTimeMillis()) return;
            SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            prefs.edit().putString(key, time + "\n" + title + "\n" + body).apply();
            scheduleReminder(context, key, time, title, body);
        }

        @JavascriptInterface public void cancel(String key) {
            if (key != null) cancelReminder(context, key);
        }
    }

    @Override public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }
}