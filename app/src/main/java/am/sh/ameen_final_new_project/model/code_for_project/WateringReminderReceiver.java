package am.sh.ameen_final_new_project.model.code_for_project;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.Build;

import androidx.core.app.NotificationCompat;

import java.util.Calendar;
import java.util.Locale;

import am.sh.ameen_final_new_project.R;
import am.sh.ameen_final_new_project.viewPkg.MainActivity;

public class WateringReminderReceiver extends BroadcastReceiver {

    private static final String CHANNEL_ID = "plant_watering_channel";
    private static final String PREFS_NAME = "PlantCarePrefs";
    private static final String KEY_NOTIFICATIONS = "notifications_enabled";

    @Override
    public void onReceive(Context context, Intent intent) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);

        String plantName = intent.getStringExtra("plant_name");
        if (plantName == null || plantName.isEmpty()) plantName = "your plant";
        int reminderId = intent.getIntExtra("reminder_id", 1);
        int hour = intent.getIntExtra("hour", 9);
        int minute = intent.getIntExtra("minute", 0);
        int repeatDays = intent.getIntExtra("repeat_days", 1);

        // Immediately schedule the NEXT exact reminder so it never drifts or arrives late
        Calendar nextRun = Calendar.getInstance();
        nextRun.add(Calendar.DAY_OF_YEAR, repeatDays);
        nextRun.set(Calendar.HOUR_OF_DAY, hour);
        nextRun.set(Calendar.MINUTE, minute);
        nextRun.set(Calendar.SECOND, 0);
        nextRun.set(Calendar.MILLISECOND, 0);

        PlantReminder nextReminder = new PlantReminder(reminderId, plantName, hour, minute, repeatDays);
        PlantReminderScheduler.setExactAlarm(context, nextReminder, nextRun.getTimeInMillis());

        // Check global toggle
        boolean isEnabled = prefs.getBoolean(KEY_NOTIFICATIONS, true);
        if (!isEnabled) return;

        // Check quiet hours
        int earliestHour = prefs.getInt("earliest_hour", 8);
        int earliestMin = prefs.getInt("earliest_min", 0);
        int latestHour = prefs.getInt("latest_hour", 21);
        int latestMin = prefs.getInt("latest_min", 0);

        Calendar now = Calendar.getInstance();
        int nowMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
        int startMinutes = earliestHour * 60 + earliestMin;
        int endMinutes = latestHour * 60 + latestMin;

        if (nowMinutes < startMinutes || nowMinutes > endMinutes) {
            return;
        }

        // Step 4: Create a temporary Context using the language chosen in the Spinner
        String langCode = prefs.getString("notif_lang", "en");
        Locale locale = new Locale(langCode);
        Configuration config = new Configuration(context.getResources().getConfiguration());
        config.setLocale(locale);
        Context localizedContext = context.createConfigurationContext(config);

        NotificationManager notificationManager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    localizedContext.getString(R.string.reminder_channel_name),
                    NotificationManager.IMPORTANCE_HIGH
            );
            notificationManager.createNotificationChannel(channel);
        }

        Intent openAppIntent = new Intent(context, MainActivity.class);
        PendingIntent contentIntent = PendingIntent.getActivity(
                context,
                reminderId,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(localizedContext.getString(R.string.reminder_notif_title))
                .setContentText(localizedContext.getString(R.string.reminder_notif_body, plantName))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(contentIntent)
                .setAutoCancel(true);

        notificationManager.notify(reminderId, builder.build());
    }
}