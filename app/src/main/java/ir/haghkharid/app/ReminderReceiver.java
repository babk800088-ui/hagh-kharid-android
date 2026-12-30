package ir.haghkharid.app;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import java.util.Map;

public class ReminderReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        String key = intent.getStringExtra("key");
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            restoreAlarms(context);
            return;
        }
        String title = intent.getStringExtra("title");
        String body = intent.getStringExtra("body");
        Intent open = new Intent(context, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent content = PendingIntent.getActivity(context, 0, open,
            PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(context, MainActivity.CHANNEL_ID)
            : new Notification.Builder(context);
        Notification notification = builder.setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title == null ? "یادآوری حق‌خرید" : title)
            .setContentText(body == null ? "یک مهلت خرید را بررسی کنید." : body)
            .setContentIntent(content).setAutoCancel(true).build();
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) manager.notify(key == null ? (int) System.currentTimeMillis() : key.hashCode(), notification);
        if (key != null) context.getSharedPreferences(MainActivity.PREFS, Context.MODE_PRIVATE).edit().remove(key).apply();
    }

    private void restoreAlarms(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(MainActivity.PREFS, Context.MODE_PRIVATE);
        Map<String, ?> all = prefs.getAll();
        long now = System.currentTimeMillis();
        for (Map.Entry<String, ?> entry : all.entrySet()) {
            if (!(entry.getValue() instanceof String)) continue;
            String[] parts = ((String) entry.getValue()).split("\\n", 3);
            if (parts.length != 3) continue;
            try {
                long time = Long.parseLong(parts[0]);
                if (time > now) MainActivity.scheduleReminder(context, entry.getKey(), time, parts[1], parts[2]);
                else prefs.edit().remove(entry.getKey()).apply();
            } catch (NumberFormatException ignored) {
                prefs.edit().remove(entry.getKey()).apply();
            }
        }
    }
}