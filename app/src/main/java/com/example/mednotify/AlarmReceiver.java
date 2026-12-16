package com.example.mednotify;

import android.annotation.SuppressLint;
import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.os.Build;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.widget.Toast;
import androidx.core.app.NotificationCompat;
import java.util.Locale;

public class AlarmReceiver extends BroadcastReceiver {

    public static final String CHANNEL_ID = "med_notify_channel";
    public static final String ACTION_TAKEN = "com.example.mednotify.ACTION_TAKEN";
    public static final String ACTION_SNOOZE = "com.example.mednotify.ACTION_SNOOZE";

    private TextToSpeech tts;

    @SuppressLint("ScheduleExactAlarm")
    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        int medId = intent.getIntExtra("med_id", 1001);
        String medName = intent.getStringExtra("med_name");
        String dosage = intent.getStringExtra("dosage");

        NotificationManager notificationManager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

        // 1. Handle "Taken" action
        if (ACTION_TAKEN.equals(action)) {
            if (notificationManager != null) {
                notificationManager.cancel(medId);
            }
            String name = (medName != null) ? medName : "Medication";
            Toast.makeText(context, name + " marked as taken!", Toast.LENGTH_SHORT).show();
            return;
        }

        // 2. Handle "Snooze" action (reschedule for 10 minutes)
        if (ACTION_SNOOZE.equals(action)) {
            if (notificationManager != null) {
                notificationManager.cancel(medId);
            }

            AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
            Intent snoozeIntent = new Intent(context, AlarmReceiver.class);
            snoozeIntent.putExtra("med_id", medId);
            snoozeIntent.putExtra("med_name", medName);
            snoozeIntent.putExtra("dosage", dosage);

            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                flags |= PendingIntent.FLAG_IMMUTABLE;
            }

            PendingIntent pendingIntent = PendingIntent.getBroadcast(
                    context,
                    medId,
                    snoozeIntent,
                    flags
            );

            long snoozeTimeMillis = System.currentTimeMillis() + (10 * 60 * 1000);

            if (alarmManager != null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            snoozeTimeMillis,
                            pendingIntent
                    );
                } else {
                    alarmManager.setExact(
                            AlarmManager.RTC_WAKEUP,
                            snoozeTimeMillis,
                            pendingIntent
                    );
                }
            }

            Toast.makeText(context, "Snoozed for 10 minutes", Toast.LENGTH_SHORT).show();
            return;
        }

        // 3. Show notification with action buttons
        createNotificationChannel(context);
        showNotification(context, medId, medName, dosage);

        // 4. Check user preference before speaking
        SharedPreferences prefs = context.getSharedPreferences("MedNotifyPrefs", Context.MODE_PRIVATE);
        boolean isTtsEnabled = prefs.getBoolean("tts_enabled", false);

        if (isTtsEnabled) {
            speakMedication(context, medName, dosage);
        }
    }

    private void speakMedication(Context context, String medName, String dosage) {
        final PendingResult pendingResult = goAsync();

        String name = (medName != null && !medName.isEmpty()) ? medName : "your medication";
        String dose = (dosage != null && !dosage.isEmpty()) ? dosage : "prescribed dose";
        final String speechText = "Time to take " + name + ". Dose: " + dose;

        tts = new TextToSpeech(context.getApplicationContext(), status -> {
            if (status == TextToSpeech.SUCCESS) {
                tts.setLanguage(Locale.US);

                AudioAttributes audioAttributes = new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build();
                tts.setAudioAttributes(audioAttributes);

                tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                    @Override
                    public void onStart(String utteranceId) {}

                    @Override
                    public void onDone(String utteranceId) {
                        cleanupTts(pendingResult);
                    }

                    @Override
                    public void onError(String utteranceId) {
                        cleanupTts(pendingResult);
                    }
                });

                tts.speak(speechText, TextToSpeech.QUEUE_FLUSH, null, "MED_ALERT_UTTERANCE");
            } else {
                pendingResult.finish();
            }
        });
    }

    private void cleanupTts(PendingResult pendingResult) {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        pendingResult.finish();
    }

    private void showNotification(Context context, int medId, String medName, String dosage) {
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }

        Intent openAppIntent = new Intent(context, MainActivity.class);
        PendingIntent openAppPendingIntent = PendingIntent.getActivity(
                context,
                medId,
                openAppIntent,
                flags
        );

        // "Taken" Action
        Intent takenIntent = new Intent(context, AlarmReceiver.class);
        takenIntent.setAction(ACTION_TAKEN);
        takenIntent.putExtra("med_id", medId);
        takenIntent.putExtra("med_name", medName);
        PendingIntent takenPendingIntent = PendingIntent.getBroadcast(
                context,
                medId * 10 + 1,
                takenIntent,
                flags
        );

        // "Snooze" Action
        Intent snoozeIntent = new Intent(context, AlarmReceiver.class);
        snoozeIntent.setAction(ACTION_SNOOZE);
        snoozeIntent.putExtra("med_id", medId);
        snoozeIntent.putExtra("med_name", medName);
        snoozeIntent.putExtra("dosage", dosage);
        PendingIntent snoozePendingIntent = PendingIntent.getBroadcast(
                context,
                medId * 10 + 2,
                snoozeIntent,
                flags
        );

        String title = (medName != null && !medName.isEmpty()) ? "Time to take " + medName : "Medication Reminder";
        String text = (dosage != null && !dosage.isEmpty()) ? "Dose: " + dosage : "Please take your scheduled dose.";

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(title)
                .setContentText(text)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setContentIntent(openAppPendingIntent)
                .setAutoCancel(true)
                .addAction(android.R.drawable.checkbox_on_background, "Taken", takenPendingIntent)
                .addAction(android.R.drawable.ic_popup_sync, "Snooze (10m)", snoozePendingIntent);

        NotificationManager notificationManager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (notificationManager != null) {
            notificationManager.notify(medId, builder.build());
        }
    }

    private void createNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Medication Reminders",
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("High-priority medication alerts with voice readout");
            channel.enableVibration(true);

            NotificationManager notificationManager = context.getSystemService(NotificationManager.class);
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
            }
        }
    }
}