package com.example.mednotify;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class MedicineAdapter extends RecyclerView.Adapter<MedicineAdapter.ViewHolder> {
    private Context context;
    private List<Medicine> medicineList;

    public MedicineAdapter(Context context, List<Medicine> medicineList) {
        this.context = context;
        this.medicineList = medicineList;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_medicine, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Medicine medicine = medicineList.get(position);
        holder.tvName.setText(medicine.getName());
        holder.tvDosage.setText(medicine.getDosage());
        holder.tvTime.setText("Reminder: " + medicine.getTime());

        // Open AddMedicationActivity with prefilled data when the card is tapped
        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(context, AddMedicationActivity.class);
            intent.putExtra("is_edit", true);
            intent.putExtra("med_id", medicine.getId());
            intent.putExtra("med_name", medicine.getName());
            intent.putExtra("dosage", medicine.getDosage());
            intent.putExtra("time", medicine.getTime());
            context.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return medicineList != null ? medicineList.size() : 0;
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvDosage, tvTime;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvMedName);
            tvDosage = itemView.findViewById(R.id.tvMedDosage);
            tvTime = itemView.findViewById(R.id.tvMedTime);
        }
    }
}