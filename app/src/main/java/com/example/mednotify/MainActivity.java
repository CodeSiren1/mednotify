package com.example.mednotify;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.widget.SwitchCompat;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private FloatingActionButton fabAdd;
    private SwitchCompat switchTts;
    private DatabaseHelper databaseHelper;
    private MedicineAdapter adapter;
    private List<Medicine> medicineList;
    private SharedPreferences preferences;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Enforce permanent Light Mode to preserve senior accessibility
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        recyclerView = findViewById(R.id.recyclerView);
        fabAdd = findViewById(R.id.fabAdd);
        switchTts = findViewById(R.id.switchTts);

        databaseHelper = new DatabaseHelper(this);
        medicineList = new ArrayList<>();
        preferences = getSharedPreferences("MedNotifyPrefs", Context.MODE_PRIVATE);

        // Configure TTS switch state (default is OFF)
        if (switchTts != null) {
            switchTts.setChecked(preferences.getBoolean("tts_enabled", false));
            switchTts.setOnCheckedChangeListener((buttonView, isChecked) -> {
                preferences.edit().putBoolean("tts_enabled", isChecked).apply();
                String status = isChecked ? "Voice announcements turned ON" : "Voice announcements turned OFF";
                Toast.makeText(MainActivity.this, status, Toast.LENGTH_SHORT).show();
            });
        }

        if (recyclerView != null) {
            recyclerView.setLayoutManager(new LinearLayoutManager(this));
            setupSwipeToDelete();
            loadMedications();
        }

        if (fabAdd != null) {
            fabAdd.setOnClickListener(v -> {
                Intent intent = new Intent(MainActivity.this, AddMedicationActivity.class);
                startActivity(intent);
            });
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadMedications();
    }

    private void loadMedications() {
        try {
            medicineList = databaseHelper.getAllMedicines();
            if (medicineList == null) {
                medicineList = new ArrayList<>();
            }
            adapter = new MedicineAdapter(this, medicineList);
            recyclerView.setAdapter(adapter);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void setupSwipeToDelete() {
        ItemTouchHelper.SimpleCallback simpleCallback = new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, @NonNull RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int position = viewHolder.getAdapterPosition();
                if (position >= 0 && position < medicineList.size()) {
                    Medicine medToDelete = medicineList.get(position);

                    // 1. Cancel system alarm
                    cancelAlarm(medToDelete.getId());

                    // 2. Remove from SQLite
                    databaseHelper.deleteMedicine(medToDelete.getId());

                    // 3. Remove from UI
                    medicineList.remove(position);
                    adapter.notifyItemRemoved(position);

                    Toast.makeText(MainActivity.this, medToDelete.getName() + " removed", Toast.LENGTH_SHORT).show();
                }
            }
        };

        new ItemTouchHelper(simpleCallback).attachToRecyclerView(recyclerView);
    }

    private void cancelAlarm(int reminderId) {
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(this, AlarmReceiver.class);

        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }

        PendingIntent pendingIntent = PendingIntent.getBroadcast(this, reminderId, intent, flags);

        if (alarmManager != null && pendingIntent != null) {
            alarmManager.cancel(pendingIntent);
            pendingIntent.cancel();
        }
    }
}