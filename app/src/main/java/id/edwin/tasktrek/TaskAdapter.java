package id.edwin.tasktrek;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.List;

public class TaskAdapter extends RecyclerView.Adapter<TaskAdapter.ViewHolder> {

    private List<Task> taskList;
    private final Context context;
    private FirebaseFirestore db = FirebaseFirestore.getInstance();
    private String userId = FirebaseAuth.getInstance().getCurrentUser() != null
            ? FirebaseAuth.getInstance().getCurrentUser().getUid() : "";

    public TaskAdapter(Context context, List<Task> taskList) {
        this.context = context;
        this.taskList = taskList;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_task, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Task task = taskList.get(position);
        holder.tvNamaTugas.setText(task.getNamaTugas());
        holder.tvMatkulTugas.setText(task.getMatkul());
        holder.tvDescTugas.setText(task.getDeadline());

        // Deadline badge
        String deadline = task.getDeadline();
        holder.tvDeadline.setText(deadline != null && !deadline.isEmpty() ? deadline : "UPCOMING");

        // Left accent bar color based on priority
        int barColor;
        String prioritas = task.getPrioritas();
        switch (prioritas != null ? prioritas : "") {
            case "Tinggi":
                barColor = Color.parseColor("#FF2D78"); // Hot pink (urgent)
                break;
            case "Rendah":
                barColor = Color.parseColor("#00D4FF"); // Cyan
                break;
            default: // Sedang
                barColor = Color.parseColor("#FFD700"); // Yellow
                break;
        }
        if (holder.viewPriorityBar != null) {
            holder.viewPriorityBar.setBackgroundColor(barColor);
        }

        // Checkbox state
        holder.cbTugas.setOnCheckedChangeListener(null);
        holder.cbTugas.setChecked(task.isSelesai());

        // Click → open EditTaskActivity
        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(context, EditTaskActivity.class);
            intent.putExtra("taskId", task.getId());
            intent.putExtra("namaTugas", task.getNamaTugas());
            intent.putExtra("matkul", task.getMatkul());
            intent.putExtra("deadline", task.getDeadline());
            intent.putExtra("prioritas", task.getPrioritas());
            context.startActivity(intent);
        });

        // Visual: strikethrough teks jika sudah selesai
        holder.tvNamaTugas.setPaintFlags(task.isSelesai()
                ? holder.tvNamaTugas.getPaintFlags() | android.graphics.Paint.STRIKE_THRU_TEXT_FLAG
                : holder.tvNamaTugas.getPaintFlags() & ~android.graphics.Paint.STRIKE_THRU_TEXT_FLAG);
        holder.itemView.setAlpha(task.isSelesai() ? 0.55f : 1f);

        // Update Firestore on checkbox change
        holder.cbTugas.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (!userId.isEmpty()) {
                // Visual langsung berubah
                holder.tvNamaTugas.setPaintFlags(isChecked
                        ? holder.tvNamaTugas.getPaintFlags() | android.graphics.Paint.STRIKE_THRU_TEXT_FLAG
                        : holder.tvNamaTugas.getPaintFlags() & ~android.graphics.Paint.STRIKE_THRU_TEXT_FLAG);
                holder.itemView.animate()
                        .alpha(isChecked ? 0.55f : 1f)
                        .setDuration(250)
                        .start();

                // Simpan ke Firestore dengan field yang BENAR: isSelesai
                db.collection("users").document(userId).collection("tasks")
                        .document(task.getId()).update("isSelesai", isChecked);
            }
        });
    }

    @Override
    public int getItemCount() { return taskList.size(); }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        LinearLayout cardTask;
        View viewPriorityBar;
        TextView tvNamaTugas, tvMatkulTugas, tvDeadline, tvDescTugas;
        LinearLayout tvPrioritas;
        CheckBox cbTugas;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            cardTask       = itemView.findViewById(R.id.cardTask);
            viewPriorityBar= itemView.findViewById(R.id.viewPriorityBar);
            tvNamaTugas    = itemView.findViewById(R.id.tvNamaTugas);
            tvMatkulTugas  = itemView.findViewById(R.id.tvMatkulTugas);
            tvDeadline     = itemView.findViewById(R.id.tvDeadline);
            tvDescTugas    = itemView.findViewById(R.id.tvDescTugas);
            tvPrioritas    = itemView.findViewById(R.id.tvPrioritas);
            cbTugas        = itemView.findViewById(R.id.cbTugas);
        }
    }
}