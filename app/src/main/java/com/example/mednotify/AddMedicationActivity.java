package com.example.mednotify;

import android.annotation.SuppressLint;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.util.Calendar;
import java.util.Locale;

public class AddMedicationActivity extends AppCompatActivity {

    private EditText etMedName, etDosage;
    private Button btnSelectTime, btnSave;
    private TextView tvSelectedTime;
    private Calendar reminderCalendar;
    private DatabaseHelper databaseHelper;

    private boolean isEditMode = false;
    private int editMedId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_medication);

        etMedName = findViewById(R.id.etMedName);
        etDosage = findViewById(R.id.etDosage);
        btnSelectTime = findViewById(R.id.btnSelectTime);
        tvSelectedTime = findViewById(R.id.tvSelectedTime);
        btnSave = findViewById(R.id.btnSave);

        databaseHelper = new DatabaseHelper(this);
        reminderCalendar = Calendar.getInstance();

        // 1. Check if opened via card click in Edit Mode
        if (getIntent().getBooleanExtra("is_edit", false)) {
            isEditMode = true;
            editMedId = getIntent().getIntExtra("med_id", -1);
            String existingName = getIntent().getStringExtra("med_name");
            String existingDosage = getIntent().getStringExtra("dosage");
            String existingTime = getIntent().getStringExtra("time");

            etMedName.setText(existingName);
            etDosage.setText(existingDosage);
            tvSelectedTime.setText("Scheduled for: " + existingTime);
            btnSave.setText("Update Medication");

            // Parse existing HH:mm into reminderCalendar so it defaults to the saved time
            if (existingTime != null && existingTime.contains(":")) {
                try {
                    String[] parts = existingTime.split(":");
                    int hour = Integer.parseInt(parts[0].trim());
                    int minute = Integer.parseInt(parts[1].trim());

                    reminderCalendar.set(Calendar.HOUR_OF_DAY, hour);
                    reminderCalendar.set(Calendar.MINUTE, minute);
                    reminderCalendar.set(Calendar.SECOND, 0);
                    reminderCalendar.set(Calendar.MILLISECOND, 0);
                } catch (Exception ignored) {
                }
            }
        }

        btnSelectTime.setOnClickListener(v -> {
            int currentHour = reminderCalendar.get(Calendar.HOUR_OF_DAY);
            int currentMinute = reminderCalendar.get(Calendar.MINUTE);

            TimePickerDialog timePickerDialog = new TimePickerDialog(this, (view, hourOfDay, minute) -> {
                reminderCalendar = Calendar.getInstance();
                reminderCalendar.set(Calendar.HOUR_OF_DAY, hourOfDay);
                reminderCalendar.set(Calendar.MINUTE, minute);
                reminderCalendar.set(Calendar.SECOND, 0);
                reminderCalendar.set(Calendar.MILLISECOND, 0);

                String formattedTime = String.format(Locale.getDefault(), "%02d:%02d", hourOfDay, minute);
                tvSelectedTime.setText("Scheduled for: " + formattedTime);
            }, currentHour, currentMinute, true);
            timePickerDialog.show();
        });

        btnSave.setOnClickListener(v -> saveOrUpdateMedication());
    }

    private void saveOrUpdateMedication() {
        String name = etMedName.getText().toString().trim();
        String dosage = etDosage.getText().toString().trim();
        String time = tvSelectedTime.getText().toString().replace("Scheduled for: ", "").trim();

        if (name.isEmpty() || dosage.isEmpty() || time.equals("No time selected")) {
            Toast.makeText(this, "Please fill in all details and select a time", Toast.LENGTH_SHORT).show();
            return;
        }

        if (isEditMode) {
            // Update existing record in SQLite
            Medicine updatedMedicine = new Medicine(editMedId, name, dosage, time);
            int rowsAffected = databaseHelper.updateMedicine(updatedMedicine);

            if (rowsAffected > 0) {
                // Reschedule alarm under the same ID (overwrites old alarm)
                scheduleAlarm(name, dosage, editMedId);
                Toast.makeText(this, "Medication updated!", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(this, "Failed to update medication", Toast.LENGTH_SHORT).show();
            }
        } else {
            // Create a new record
            Medicine medicine = new Medicine(name, dosage, time);
            long id = databaseHelper.insertMedicine(medicine);

            if (id != -1) {
                scheduleAlarm(name, dosage, (int) id);
                Toast.makeText(this, "Medication saved!", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(this, "Failed to save medication", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @SuppressLint("ScheduleExactAlarm")
    private void scheduleAlarm(String medName, String dosage, int reminderId) {
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(this, AlarmReceiver.class);
        intent.putExtra("med_id", reminderId);
        intent.putExtra("med_name", medName);
        intent.putExtra("dosage", dosage);

        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }

        PendingIntent pendingIntent = PendingIntent.getBroadcast(this, reminderId, intent, flags);

        // Advance to tomorrow if the scheduled time has already passed today
        if (reminderCalendar.getTimeInMillis() <= System.currentTimeMillis()) {
            reminderCalendar.add(Calendar.DAY_OF_YEAR, 1);
        }

        if (alarmManager != null) {
            Intent showAppIntent = new Intent(this, MainActivity.class);
            PendingIntent showPendingIntent = PendingIntent.getActivity(this, reminderId, showAppIntent, flags);

            AlarmManager.AlarmClockInfo clockInfo = new AlarmManager.AlarmClockInfo(
                    reminderCalendar.getTimeInMillis(),
                    showPendingIntent
            );

            // setAlarmClock updates the scheduled time and preserves exact second accuracy
            alarmManager.setAlarmClock(clockInfo, pendingIntent);
        }
    }
}