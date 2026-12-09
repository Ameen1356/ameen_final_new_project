package am.sh.ameen_final_new_project.model.code_for_project;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import java.util.Calendar;

public class PlantReminderScheduler {

    // Schedules automatic repeating reminders while respecting allowed start/end hours
    public static Calendar scheduleRecurringWithQuietHours(
            Context context,
            String plantName,
            int preferredHour,
            int preferredMinute,
            int repeatEveryDays,
            int earliestHour,
            int earliestMinute,
            int latestHour,
            int latestMinute,
            int requestCode) {

        Calendar now = Calendar.getInstance();
        Calendar target = Calendar.getInstance();
        target.set(Calendar.HOUR_OF_DAY, preferredHour);
        target.set(Calendar.MINUTE, preferredMinute);
        target.set(Calendar.SECOND, 0);
        target.set(Calendar.MILLISECOND, 0);

        int chosenMinutes = preferredHour * 60 + preferredMinute;
        int earliestMinutes = earliestHour * 60 + earliestMinute;
        int latestMinutes = latestHour * 60 + latestMinute;

        if (chosenMinutes < earliestMinutes) {
            // Too early: move forward to earliest allowed hour today
            target.set(Calendar.HOUR_OF_DAY, earliestHour);
            target.set(Calendar.MINUTE, earliestMinute);
        } else if (chosenMinutes > latestMinutes) {
            // Too late: move to earliest allowed hour tomorrow
            target.add(Calendar.DAY_OF_YEAR, 1);
            target.set(Calendar.HOUR_OF_DAY, earliestHour);
            target.set(Calendar.MINUTE, earliestMinute);
        }

        // If the calculated time has already passed today, move to the next cycle
        if (target.before(now)) {
            target.add(Calendar.DAY_OF_YEAR, 1);
        }

        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(context, WateringReminderReceiver.class);
        intent.putExtra("plant_name", plantName);

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        long intervalMillis = repeatEveryDays * AlarmManager.INTERVAL_DAY;

        if (alarmManager != null) {
            alarmManager.setRepeating(
                    AlarmManager.RTC_WAKEUP,
                    target.getTimeInMillis(),
                    intervalMillis,
                    pendingIntent
            );
        }

        return target;
    }

    public static void cancel(Context context, int requestCode) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(context, WateringReminderReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        if (alarmManager != null) {
            alarmManager.cancel(pendingIntent);
        }
    }
}