package am.sh.ameen_final_new_project.viewPkg;

import android.app.AlarmManager;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;

import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import am.sh.ameen_final_new_project.R;
import am.sh.ameen_final_new_project.model.code_for_project.PlantReminder;
import am.sh.ameen_final_new_project.model.code_for_project.PlantReminderScheduler;

public class Notification extends AppCompatActivity {

    private LinearLayout layoutActiveReminders;

    /**
     * Intercepts context creation to apply the saved notification language preference
     * retrieved from SharedPreferences ("PlantCarePrefs").
     */
    @Override
    protected void attachBaseContext(Context newBase) {
        // SharedPreferences stores lightweight key-value pairs persistently across app sessions
        SharedPreferences prefs = newBase.getSharedPreferences("PlantCarePrefs", Context.MODE_PRIVATE);
        String langCode = prefs.getString("notif_lang", "en"); // Default to English if not set

        // Configure locale and layout direction (RTL/LTR) based on saved preference ( in this situation we have Arabic or English)
        java.util.Locale locale = new java.util.Locale(langCode);
        java.util.Locale.setDefault(locale);

        android.content.res.Configuration config = new android.content.res.Configuration(newBase.getResources().getConfiguration());
        config.setLocale(locale);
        config.setLayoutDirection(locale);

        Context localizedContext = newBase.createConfigurationContext(config);
        super.attachBaseContext(localizedContext);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_notification);

        // Handle window insets for edge-to-edge display
        if (findViewById(R.id.main) != null) {
            ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AlarmManager am = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
            //check if the app has permission to schedule exact alarms
            if (am != null && !am.canScheduleExactAlarms()) {
                startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM));
            }
        }

        // Initialize(يجهز) SharedPreferences for reading and writing user reminder settings
        SharedPreferences prefs = getSharedPreferences("PlantCarePrefs", Context.MODE_PRIVATE);

        // Bind UI components from XML layout
        SwitchCompat switchAuto = findViewById(R.id.switchAutoReminders);
        TextInputEditText etPlantName = findViewById(R.id.etPlantName);
        Button btnPickTime = findViewById(R.id.btnPickReminderTime);
        Spinner spinnerInterval = findViewById(R.id.spinnerRepeatInterval);
        Spinner spinnerLanguage = findViewById(R.id.spinnerNotifLanguage);
        
        String[] languages = {"English", "العربية"};
        String[] langCodes = {"en", "ar"};

        // Setup notification language spinner adapter
        ArrayAdapter<String> langAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, languages);
        langAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerLanguage.setAdapter(langAdapter);

        // Load currently saved language selection into the spinner
        String savedLang = prefs.getString("notif_lang", "en");
        int selectedIndex = savedLang.equals("ar") ? 1 : 0;
        spinnerLanguage.setSelection(selectedIndex, false);

        // Listen for user language selection changes
        spinnerLanguage.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, android.view.View view, int position, long id) {
                String newLang = langCodes[position];
                String currentLang = prefs.getString("notif_lang", "en");

                if (!newLang.equals(currentLang)) {
                    // Save new language preference to SharedPreferences and recreate activity
                    prefs.edit().putString("notif_lang", newLang).apply();
                    recreate(); // Reloads activity immediately in the selected language
                }
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {}
        });

        Button btnStartHour = findViewById(R.id.btnPickStartHour);
        Button btnEndHour = findViewById(R.id.btnPickEndHour);
        Button btnSave = findViewById(R.id.btnSetReminder);
        layoutActiveReminders = findViewById(R.id.layoutActiveReminders);

        // Default reminder and quiet hours configuration
        int[] reminderTime = {9, 0};
        int[] earliestTime = {prefs.getInt("earliest_hour", 8), prefs.getInt("earliest_min", 0)};
        int[] latestTime = {prefs.getInt("latest_hour", 21), prefs.getInt("latest_min", 0)};

        // Load saved toggle and time states into views
        switchAuto.setChecked(prefs.getBoolean("notifications_enabled", true));
        btnPickTime.setText(String.format(Locale.US, "%02d:%02d", reminderTime[0], reminderTime[1]));
        btnStartHour.setText(String.format(Locale.US, "%02d:%02d", earliestTime[0], earliestTime[1]));
        btnEndHour.setText(String.format(Locale.US, "%02d:%02d", latestTime[0], latestTime[1]));

        //check if the user said yes to send him notification
        switchAuto.setOnCheckedChangeListener((buttonView, isChecked) ->
                prefs.edit().putBoolean("notifications_enabled", isChecked).apply()
        );

        // Setup repeat interval spinner options
        String[] intervals = {"1 day", "2 days", "3 days", "7 days"};
        int[] intervalDays = {1, 2, 3, 7};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, intervals);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerInterval.setAdapter(adapter);

        // TimePickerDialog for daily reminder time
        btnPickTime.setOnClickListener(v -> new TimePickerDialog(this, (tp, h, m) -> {
            reminderTime[0] = h;
            reminderTime[1] = m;
            btnPickTime.setText(String.format(Locale.US, "%02d:%02d", h, m));
        }, reminderTime[0], reminderTime[1], true).show());

        // TimePickerDialog for earliest quiet hour boundary (persisted in SharedPreferences)
        btnStartHour.setOnClickListener(v -> new TimePickerDialog(this, (tp, h, m) -> {
            earliestTime[0] = h;
            earliestTime[1] = m;
            btnStartHour.setText(String.format(Locale.US, "%02d:%02d", h, m));
            prefs.edit().putInt("earliest_hour", h).putInt("earliest_min", m).apply();
        }, earliestTime[0], earliestTime[1], true).show());

        // TimePickerDialog for latest quiet hour boundary (persisted in SharedPreferences)
        btnEndHour.setOnClickListener(v -> new TimePickerDialog(this, (tp, h, m) -> {
            latestTime[0] = h;
            latestTime[1] = m;
            btnEndHour.setText(String.format(Locale.US, "%02d:%02d", h, m));
            prefs.edit().putInt("latest_hour", h).putInt("latest_min", m).apply();
        }, latestTime[0], latestTime[1], true).show());

        // Save button click listener to create and schedule a plant watering reminder
        btnSave.setOnClickListener(v -> {
            String plant = etPlantName.getText() != null ? etPlantName.getText().toString().trim() : "";
            if (plant.isEmpty()) {
                Toast.makeText(this, "Please enter a plant name", Toast.LENGTH_SHORT).show();
                return;
            }

            //choose after how many days it
            // will send the notification (e.g. 1 day ,2 day)
            int idx = spinnerInterval.getSelectedItemPosition();
            //it updates the time every time it change and make sure
            // it doesn't exceed the limit and also gives it a unique id
            int uniqueId = (int) (System.currentTimeMillis() % Integer.MAX_VALUE);

            // Construct PlantReminder object
            PlantReminder reminder = new PlantReminder(
                    uniqueId,
                    plant,
                    reminderTime[0],
                    reminderTime[1],
                    intervalDays[idx]
            );

            // Schedule the alarm using PlantReminderScheduler respecting quiet hours
            // calendar is a class specifiably for time
            Calendar scheduled = PlantReminderScheduler.scheduleExactWithQuietHours(
                    this,
                    reminder,
                    earliestTime[0], earliestTime[1],
                    latestTime[0], latestTime[1]
            );
            // Locale US makes sure we use western numbers (1...9)
            String finalTimeStr = String.format(Locale.US, "%02d:%02d",
                    scheduled.get(Calendar.HOUR_OF_DAY),
                    scheduled.get(Calendar.MINUTE));

            // Notify user if quiet hours adjusted the scheduled time
            if (scheduled.get(Calendar.HOUR_OF_DAY) != reminderTime[0]
                    || scheduled.get(Calendar.MINUTE) != reminderTime[1]) {
                Toast.makeText(this, getString(R.string.reminder_adjusted_msg, finalTimeStr), Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(this, "Reminder set for " + plant + " at " + finalTimeStr, Toast.LENGTH_SHORT).show();
            }

            etPlantName.setText("");
            refreshRemindersList(); // Refresh active reminders UI list
        });

        refreshRemindersList(); // Initial population of active reminders list
    }

    /**
     * Dynamically loads and renders active plant watering reminders in a Material Card list.
     */
    private void refreshRemindersList() {
        layoutActiveReminders.removeAllViews();
        List<PlantReminder> reminders = PlantReminderScheduler.getAllReminders(this);

        if (reminders.isEmpty()) {
            TextView tvEmpty = new TextView(this);
            tvEmpty.setText("No active plant reminders yet.");
            tvEmpty.setTextColor(Color.parseColor("#5A6B60"));
            tvEmpty.setTextSize(14f);
            layoutActiveReminders.addView(tvEmpty);
            return;
        }

        int dp12 = dpToPx(12);
        int dp16 = dpToPx(16);
        int dp20 = dpToPx(20);

        // Build a card item for each active reminder
        // : the colon means for every... in this case for every reminder
        for (PlantReminder reminder : reminders) {
            MaterialCardView card = new MaterialCardView(this);
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            cardParams.setMargins(0, 0, 0, dp12);
            card.setLayoutParams(cardParams);
            card.setRadius(dp20);
            card.setCardElevation(dpToPx(2));
            card.setStrokeColor(Color.parseColor("#E2E8F0"));
            card.setStrokeWidth(dpToPx(1));
            card.setCardBackgroundColor(Color.WHITE);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp20, dp16, dp16, dp16);

            LinearLayout textCol = new LinearLayout(this);
            textCol.setOrientation(LinearLayout.VERTICAL);
            textCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView tvName = new TextView(this);
            tvName.setText(reminder.plantName);
            tvName.setTextColor(Color.parseColor("#1B3B2B"));
            tvName.setTextSize(16f);
            tvName.setTypeface(null, android.graphics.Typeface.BOLD);

            TextView tvDetails = new TextView(this);
            String timeStr = String.format(Locale.US, "%02d:%02d", reminder.hour, reminder.minute);
            tvDetails.setText(timeStr + " • Every " + reminder.repeatDays + " day(s)");
            tvDetails.setTextColor(Color.parseColor("#5A6B60"));
            tvDetails.setTextSize(14f);

            textCol.addView(tvName);
            textCol.addView(tvDetails);

            // Cancel button to remove/cancel reminder
            MaterialButton btnCancel = new MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
            btnCancel.setText("Cancel");
            btnCancel.setTextColor(Color.parseColor("#C53030"));
            btnCancel.setStrokeColor(android.content.res.ColorStateList.valueOf(Color.parseColor("#C53030")));
            btnCancel.setCornerRadius(dp12);
            btnCancel.setOnClickListener(v -> {
                PlantReminderScheduler.cancelReminder(this, reminder.id);
                Toast.makeText(this, "Canceled " + reminder.plantName, Toast.LENGTH_SHORT).show();
                refreshRemindersList(); // Refresh list after cancellation
            });

            row.addView(textCol);
            row.addView(btnCancel);
            card.addView(row);
            layoutActiveReminders.addView(card);
        }
    }

    /**
     * Utility method to convert Density-Independent Pixels (DP) to actual screen Pixels (PX).
     */
    //MaterialCardView only takes pixels
    // so we transform the dp to pixels
    private int dpToPx(int dp) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, getResources().getDisplayMetrics()));
    }
}
