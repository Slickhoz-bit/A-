package io.github.slickhozbit.aplus;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/** Shows the daily reminder unless the user already studied today, then schedules tomorrow's. */
public class ReminderReceiver extends BroadcastReceiver {
    @Override
    @SuppressWarnings("deprecation")
    public void onReceive(Context c, Intent intent) {
        try {
            String studied = Reminders.prefs(c).getString("studied", "");
            if (!Reminders.today().equals(studied)) {
                Reminders.ensureChannel(c);
                Intent open = new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                PendingIntent pi = PendingIntent.getActivity(c, 2, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                Notification.Builder b = Build.VERSION.SDK_INT >= 26
                        ? new Notification.Builder(c, Reminders.CHANNEL)
                        : new Notification.Builder(c);
                b.setSmallIcon(R.drawable.ic_stat)
                        .setContentTitle("Time for A+ review")
                        .setContentText("Your cards are waiting. A few minutes keeps the streak going.")
                        .setContentIntent(pi)
                        .setAutoCancel(true);
                NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
                if (nm != null) nm.notify(1, b.build());
            }
        } catch (Exception ignored) {
        } finally {
            Reminders.schedule(c);
        }
    }
}
