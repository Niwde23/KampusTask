package id.edwin.tasktrek;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class ScheduleAdapter extends RecyclerView.Adapter<ScheduleAdapter.ViewHolder> {

    private List<Schedule> list;
    private final Context context;

    public ScheduleAdapter(Context context, List<Schedule> list) {
        this.context = context;
        this.list = list;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_schedule, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Schedule schedule = list.get(position);
        holder.tvMatkul.setText(schedule.getMataKuliah());
        // BUG FIX: null-safe check untuk ruangan
        String ruangan = schedule.getRuangan();
        holder.tvRuangan.setText(ruangan != null && !ruangan.isEmpty() ? ruangan : "-");
        holder.tvWaktu.setText(schedule.getWaktuMulai());
        holder.tvWaktuSelesai.setText(schedule.getWaktuSelesai());

        // Klik → buka EditScheduleActivity
        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(context, EditScheduleActivity.class);
            intent.putExtra("scheduleId", schedule.getId());
            intent.putExtra("mataKuliah", schedule.getMataKuliah());
            intent.putExtra("ruangan", schedule.getRuangan());
            intent.putExtra("waktuMulai", schedule.getWaktuMulai());
            intent.putExtra("waktuSelesai", schedule.getWaktuSelesai());
            intent.putExtra("hari", schedule.getHari());
            context.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() { return list.size(); }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvMatkul, tvRuangan, tvWaktu, tvWaktuSelesai;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvMatkul      = itemView.findViewById(R.id.tvMatkul);
            tvRuangan     = itemView.findViewById(R.id.tvRuangan);
            tvWaktu       = itemView.findViewById(R.id.tvWaktu);
            tvWaktuSelesai = itemView.findViewById(R.id.tvWaktuSelesai);
        }
    }
}