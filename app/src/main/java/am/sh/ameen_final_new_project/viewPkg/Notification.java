package am.sh.ameen_final_new_project.viewPkg;

import android.app.TimePickerDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.Calendar;
import java.util.Locale;

import am.sh.ameen_final_new_project.R;
import am.sh.ameen_final_new_project.model.code_for_project.PlantReminderScheduler;

public class Notification extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_notification);

        if (findViewById(R.id.main) != null) {
            ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });
        }

        SharedPreferences prefs = getSharedPreferences("PlantCarePrefs", Context.MODE_PRIVATE);

        SwitchCompat switchAuto = findViewById(R.id.switchAutoReminders);
        EditText etPlantName = findViewById(R.id.etPlantName);
        Button btnPickTime = findViewById(R.id.btnPickReminderTime);
        Spinner spinnerInterval = findViewById(R.id.spinnerRepeatInterval);
        Button btnStartHour = findViewById(R.id.btnPickStartHour);
        Button btnEndHour = findViewById(R.id.btnPickEndHour);
        Button btnSave = findViewById(R.id.btnSetReminder);

        // Load saved values
        int[] reminderTime = {prefs.getInt("rem_hour", 9), prefs.getInt("rem_min", 0)};
        int[] earliestTime = {prefs.getInt("earliest_hour", 8), prefs.getInt("earliest_min", 0)};
        int[] latestTime = {prefs.getInt("latest_hour", 21), prefs.getInt("latest_min", 0)};

        switchAuto.setChecked(prefs.getBoolean("notifications_enabled", true));
        etPlantName.setText(prefs.getString("rem_plant", ""));
        btnPickTime.setText(String.format(Locale.US, "%02d:%02d", reminderTime[0], reminderTime[1]));
        btnStartHour.setText(String.format(Locale.US, "%02d:%02d", earliestTime[0], earliestTime[1]));
        btnEndHour.setText(String.format(Locale.US, "%02d:%02d", latestTime[0], latestTime[1]));

        // Setup repeat interval options (1, 2, 3, or 7 days)
        String[] intervals = {"1 day", "2 days", "3 days", "7 days"};
        int[] intervalDays = {1, 2, 3, 7};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, intervals);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerInterval.setAdapter(adapter);
        spinnerInterval.setSelection(prefs.getInt("rem_interval_idx", 0));

        // Time pickers
        btnPickTime.setOnClickListener(v -> new TimePickerDialog(this, (tp, h, m) -> {
            reminderTime[0] = h;
            reminderTime[1] = m;
            btnPickTime.setText(String.format(Locale.US, "%02d:%02d", h, m));
        }, reminderTime[0], reminderTime[1], true).show());

        btnStartHour.setOnClickListener(v -> new TimePickerDialog(this, (tp, h, m) -> {
            earliestTime[0] = h;
            earliestTime[1] = m;
            btnStartHour.setText(String.format(Locale.US, "%02d:%02d", h, m));
        }, earliestTime[0], earliestTime[1], true).show());

        btnEndHour.setOnClickListener(v -> new TimePickerDialog(this, (tp, h, m) -> {
            latestTime[0] = h;
            latestTime[1] = m;
            btnEndHour.setText(String.format(Locale.US, "%02d:%02d", h, m));
        }, latestTime[0], latestTime[1], true).show());

        // Save & Schedule
        btnSave.setOnClickListener(v -> {
            boolean enabled = switchAuto.isChecked();
            String plant = etPlantName.getText().toString().trim();
            if (plant.isEmpty()) plant = "My Plant";
            int idx = spinnerInterval.getSelectedItemPosition();

            prefs.edit()
                    .putBoolean("notifications_enabled", enabled)
                    .putString("rem_plant", plant)
                    .putInt("rem_hour", reminderTime[0])
                    .putInt("rem_min", reminderTime[1])
                    .putInt("earliest_hour", earliestTime[0])
                    .putInt("earliest_min", earliestTime[1])
                    .putInt("latest_hour", latestTime[0])
                    .putInt("latest_min", latestTime[1])
                    .putInt("rem_interval_idx", idx)
                    .apply();

            if (!enabled) {
                PlantReminderScheduler.cancel(this, 1);
                Toast.makeText(this, "Notifications disabled", Toast.LENGTH_SHORT).show();
                finish();
                return;
            }

            Calendar scheduled = PlantReminderScheduler.scheduleRecurringWithQuietHours(
                    this,
                    plant,
                    reminderTime[0], reminderTime[1],
                    intervalDays[idx],
                    earliestTime[0], earliestTime[1],
                    latestTime[0], latestTime[1],
                    1
            );

            String finalTimeStr = String.format(Locale.US, "%02d:%02d",
                    scheduled.get(Calendar.HOUR_OF_DAY),
                    scheduled.get(Calendar.MINUTE));

            if (scheduled.get(Calendar.HOUR_OF_DAY) != reminderTime[0]
                    || scheduled.get(Calendar.MINUTE) != reminderTime[1]) {
                Toast.makeText(this, getString(R.string.reminder_adjusted_msg, finalTimeStr), Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(this, R.string.reminder_saved_msg, Toast.LENGTH_SHORT).show();
            }

            finish();
        });
    }
}