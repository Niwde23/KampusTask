package id.edwin.tasktrek;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import androidx.core.app.NotificationCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * Mengecek tugas dari Firestore dan menampilkan notifikasi sistem
 * untuk tugas yang deadline-nya ≤ 3 hari ke depan.
 * Dipanggil setiap kali DashboardFragment di-resume.
 */
public class DeadlineChecker {

    private static final String CHANNEL_ID  = "deadline_reminder";
    private static final String CHANNEL_NAME = "Pengingat Deadline";
    private static final String[] DATE_FORMATS = {
            "dd/MM/yyyy HH:mm", "dd-MM-yyyy HH:mm",
            "dd/MM/yyyy",       "dd-MM-yyyy"
    };

    public static void check(Context context) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;

        createChannel(context);

        FirebaseFirestore.getInstance()
                .collection("users").document(user.getUid()).collection("tasks")
                .whereEqualTo("isSelesai", false)
                .get()
                .addOnSuccessListener(snap -> {
                    int notifId = 9000; // Base ID untuk notif deadline
                    for (QueryDocumentSnapshot doc : snap) {
                        String deadline  = doc.getString("deadline");
                        String namaTugas = doc.getString("namaTugas");
                        if (deadline == null || namaTugas == null) continue;

                        Date deadlineDate = parseDate(deadline);
                        if (deadlineDate == null) continue;

                        long diff = deadlineDate.getTime() - System.currentTimeMillis();
                        long diffDays = TimeUnit.MILLISECONDS.toDays(diff);

                        if (diff > 0 && diffDays <= 3) {
                            String label = diffDays == 0 ? "HARI INI!"
                                    : diffDays == 1 ? "besok!"
                                    : diffDays + " hari lagi";

                            showNotification(context, notifId++,
                                    "⏰ Deadline Mendekat!",
                                    "\"" + namaTugas + "\" deadline " + label);
                        }
                    }
                });
    }

    private static Date parseDate(String raw) {
        for (String fmt : DATE_FORMATS) {
            try {
                Date d = new SimpleDateFormat(fmt, Locale.getDefault()).parse(raw);
                if (d != null) return d;
            } catch (ParseException ignored) {}
        }
        return null;
    }

    private static void createChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription("Notifikasi pengingat deadline tugas kuliah");
            NotificationManager nm = context.getSystemService(NotificationManager.class);
            if (nm != null) nm.createNotificationChannel(ch);
        }
    }

    private static void showNotification(Context context, int id, String title, String message) {
        Intent intent = new Intent(context, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent pi = PendingIntent.getActivity(context, id, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pi);

        NotificationManager nm = (NotificationManager)
                context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.notify(id, builder.build());
    }
}
