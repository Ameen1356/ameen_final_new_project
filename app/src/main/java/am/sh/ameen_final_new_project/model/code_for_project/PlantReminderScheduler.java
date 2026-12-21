package am.sh.ameen_final_new_project.model.code_for_project;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * Helper class responsible for scheduling, setting, canceling,
 * and persisting plant reminders using AlarmManager and SharedPreferences.
 */
public class PlantReminderScheduler {

    private static final String PREFS_NAME = "PlantCarePrefs";
    private static final String KEY_REMINDERS_LIST = "saved_reminders_json";

    public static Calendar scheduleExactWithQuietHours(
            Context context,
            PlantReminder reminder,
            int earliestHour,
            int earliestMinute,
            int latestHour,
            int latestMinute) {

        Calendar now = Calendar.getInstance();
        Calendar target = Calendar.getInstance();
        target.set(Calendar.HOUR_OF_DAY, reminder.hour);
        target.set(Calendar.MINUTE, reminder.minute);
        target.set(Calendar.SECOND, 0);
        target.set(Calendar.MILLISECOND, 0);

        int chosenMinutes = reminder.hour * 60 + reminder.minute;
        int earliestMinutes = earliestHour * 60 + earliestMinute;
        int latestMinutes = latestHour * 60 + latestMinute;

        if (chosenMinutes < earliestMinutes) {
            target.set(Calendar.HOUR_OF_DAY, earliestHour);
            target.set(Calendar.MINUTE, earliestMinute);
        } else if (chosenMinutes > latestMinutes) {
            //the day after the day
            //the reminder has been chosen (tomorrow)
            target.add(Calendar.DAY_OF_YEAR, 1);
            //it automatically chooses the earliest hour
            target.set(Calendar.HOUR_OF_DAY, earliestHour);
            //it automatically chooses the earliest minute
            target.set(Calendar.MINUTE, earliestMinute);
        }

        //if the reminder is made after
        //the chosen time it automatically moves to tomorrow
        if (target.before(now)) {
            target.add(Calendar.DAY_OF_YEAR, 1);
        }

        // Update reminder's actual scheduled hour/minute if quiet hours shifted it
        reminder.hour = target.get(Calendar.HOUR_OF_DAY);
        reminder.minute = target.get(Calendar.MINUTE);

        setExactAlarm(context, reminder, target.getTimeInMillis());
        saveOrUpdateReminder(context, reminder);

        return target;
    }

    public static void setExactAlarm(Context context, PlantReminder reminder, long triggerAtMillis) {
        //AlarmManager is an android system that
        //is basically an alarm for the project
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);

        // Create an intent pointing to WateringReminderReceiver
        // to handle the alarm when it triggers
        Intent intent = new Intent(context, WateringReminderReceiver.class);
        // Attach plant name data to the intent message
        intent.putExtra("plant_name", reminder.plantName);
        // Attach unique reminder ID data to the intent message
        intent.putExtra("reminder_id", reminder.id);
        // Attach reminder hour data to the intent message
        intent.putExtra("hour", reminder.hour);
        // Attach reminder minute data to the intent message
        intent.putExtra("minute", reminder.minute);
        // Attach repeat frequency (in days) data to the intent message
        intent.putExtra("repeat_days", reminder.repeatDays);

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                reminder.id,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        if (alarmManager != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
            }
        }
    }

    public static void cancelReminder(Context context, int reminderId) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(context, WateringReminderReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                reminderId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        if (alarmManager != null) {
            alarmManager.cancel(pendingIntent);
        }
        removeReminderFromStorage(context, reminderId);
    }

    public static List<PlantReminder> getAllReminders(Context context) {
        List<PlantReminder> list = new ArrayList<>();
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String jsonStr = prefs.getString(KEY_REMINDERS_LIST, "[]");
        try {
            JSONArray array = new JSONArray(jsonStr);
            for (int i = 0; i < array.length(); i++) {
                list.add(PlantReminder.fromJson(array.getJSONObject(i)));
            }
        } catch (JSONException e) {
            e.printStackTrace();
        }
        return list;
    }

    private static void saveOrUpdateReminder(Context context, PlantReminder newReminder) {
        List<PlantReminder> list = getAllReminders(context);
        boolean found = false;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id == newReminder.id) {
                list.set(i, newReminder);
                found = true;
                break;
            }
        }
        if (!found) {
            list.add(newReminder);
        }
        saveList(context, list);
    }

    private static void removeReminderFromStorage(Context context, int reminderId) {
        List<PlantReminder> list = getAllReminders(context);
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id == reminderId) {
                list.remove(i);
                break;
            }
        }
        saveList(context, list);
    }

    private static void saveList(Context context, List<PlantReminder> list) {
        JSONArray array = new JSONArray();
        try {
            for (PlantReminder r : list) {
                array.put(r.toJson());
            }
        } catch (JSONException e) {
            e.printStackTrace();
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_REMINDERS_LIST, array.toString())
                .apply();
    }
}
