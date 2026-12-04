package io.github.slickhozbit.aplus;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** Schedules the daily study reminder. Settings live in SharedPreferences so they survive reboots. */
final class Reminders {
    static final String PREFS = "aplus";
    static final String CHANNEL = "study";

    private Reminders() {}

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    static String today() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    static void save(Context c, int hour, int minute) {
        prefs(c).edit().putBoolean("on", true).putInt("h", hour).putInt("m", minute).apply();
        schedule(c);
    }

    static void cancel(Context c) {
        prefs(c).edit().putBoolean("on", false).apply();
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am != null) am.cancel(pending(c));
    }

    static String describe(Context c) {
        SharedPreferences p = prefs(c);
        if (!p.getBoolean("on", false)) return "";
        return String.format(Locale.US, "%02d:%02d", p.getInt("h", 19), p.getInt("m", 0));
    }

    /** Sets the next alarm. The receiver calls this again after each reminder. */
    static void schedule(Context c) {
        SharedPreferences p = prefs(c);
        if (!p.getBoolean("on", false)) return;
        Calendar next = Calendar.getInstance();
        next.set(Calendar.HOUR_OF_DAY, p.getInt("h", 19));
        next.set(Calendar.MINUTE, p.getInt("m", 0));
        next.set(Calendar.SECOND, 0);
        next.set(Calendar.MILLISECOND, 0);
        if (next.getTimeInMillis() <= System.currentTimeMillis() + 30_000) next.add(Calendar.DAY_OF_YEAR, 1);
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        // Inexact is fine for a study nudge and needs no special alarm permission.
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.getTimeInMillis(), pending(c));
    }

    static PendingIntent pending(Context c) {
        Intent i = new Intent(c, ReminderReceiver.class);
        return PendingIntent.getBroadcast(c, 1, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static void ensureChannel(Context c) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null && nm.getNotificationChannel(CHANNEL) == null) {
                NotificationChannel ch = new NotificationChannel(CHANNEL, "Study reminders", NotificationManager.IMPORTANCE_DEFAULT);
                ch.setDescription("A daily nudge to review your A+ cards");
                nm.createNotificationChannel(ch);
            }
        }
    }
}
