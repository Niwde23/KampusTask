package id.edwin.tasktrek;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

public class OnboardingAdapter extends RecyclerView.Adapter<OnboardingAdapter.SlideViewHolder> {

    private final String[] emojis    = {"🎯", "📅", "🔔"};
    private final String[] titles    = {"Kelola Tugas Kuliah", "Jadwal Mingguan", "Notifikasi Cerdas"};
    private final String[] descs     = {
            "Catat semua tugas kuliah, beri prioritas, tandai selesai, dan dapat pengingat sebelum deadline!",
            "Atur jadwal kuliah per hari dari Senin sampai Sabtu, lengkap dengan alarm tepat waktu!",
            "Dapatkan notifikasi otomatis sebelum kelas dimulai atau deadline tugas tiba. Tidak ada yang terlewat!"
    };

    private final Context context;

    public OnboardingAdapter(Context context) {
        this.context = context;
    }

    @NonNull
    @Override
    public SlideViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_onboarding_slide, parent, false);
        return new SlideViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SlideViewHolder holder, int position) {
        holder.tvEmoji.setText(emojis[position]);
        holder.tvTitle.setText(titles[position]);
        holder.tvDesc.setText(descs[position]);
    }

    @Override
    public int getItemCount() { return 3; }

    static class SlideViewHolder extends RecyclerView.ViewHolder {
        TextView tvEmoji, tvTitle, tvDesc;

        SlideViewHolder(@NonNull View itemView) {
            super(itemView);
            tvEmoji = itemView.findViewById(R.id.tvSlideEmoji);
            tvTitle = itemView.findViewById(R.id.tvSlideTitle);
            tvDesc  = itemView.findViewById(R.id.tvSlideDesc);
        }
    }
}
