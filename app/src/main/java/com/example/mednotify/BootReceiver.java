package com.example.mednotify;

import android.annotation.SuppressLint;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import java.util.Calendar;
import java.util.List;

public class BootReceiver extends BroadcastReceiver {

    @SuppressLint("ScheduleExactAlarm")
    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())
                || "android.intent.action.QUICKBOOT_POWERON".equals(intent.getAction())) {

            DatabaseHelper dbHelper = new DatabaseHelper(context);
            List<Medicine> medicineList = dbHelper.getAllMedicines();

            if (medicineList == null || medicineList.isEmpty()) {
                return;
            }

            AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);

            for (Medicine med : medicineList) {
                try {
                    String[] parts = med.getTime().split(":");
                    int hour = Integer.parseInt(parts[0].trim());
                    int minute = Integer.parseInt(parts[1].trim());

                    Calendar targetTime = Calendar.getInstance();
                    targetTime.set(Calendar.HOUR_OF_DAY, hour);
                    targetTime.set(Calendar.MINUTE, minute);
                    targetTime.set(Calendar.SECOND, 0);

                    if (targetTime.getTimeInMillis() <= System.currentTimeMillis()) {
                        targetTime.add(Calendar.DAY_OF_YEAR, 1);
                    }

                    Intent alarmIntent = new Intent(context, AlarmReceiver.class);
                    alarmIntent.putExtra("med_id", med.getId());
                    alarmIntent.putExtra("med_name", med.getName());
                    alarmIntent.putExtra("dosage", med.getDosage());

                    int flags = PendingIntent.FLAG_UPDATE_CURRENT;
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        flags |= PendingIntent.FLAG_IMMUTABLE;
                    }

                    PendingIntent pendingIntent = PendingIntent.getBroadcast(
                            context,
                            med.getId(),
                            alarmIntent,
                            flags
                    );

                    if (alarmManager != null) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                            alarmManager.setExactAndAllowWhileIdle(
                                    AlarmManager.RTC_WAKEUP,
                                    targetTime.getTimeInMillis(),
                                    pendingIntent
                            );
                        } else {
                            alarmManager.setExact(
                                    AlarmManager.RTC_WAKEUP,
                                    targetTime.getTimeInMillis(),
                                    pendingIntent
                            );
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }
    }
}