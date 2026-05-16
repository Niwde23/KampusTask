package id.edwin.tasktrek;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import androidx.core.app.NotificationCompat;
import java.util.Calendar;

public class NotificationReceiver extends BroadcastReceiver {

    public static final String CHANNEL_ID = "tasktrek_channel_alarm_keras";

    @Override
    public void onReceive(Context context, Intent intent) {
        String title = intent.getStringExtra("title");
        String message = intent.getStringExtra("message");
        int notificationId = intent.getIntExtra("id", 1);

        // --- 1. Tampilkan Notifikasi ---
        NotificationManager notificationManager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Alarm Jadwal dan Tugas",
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Channel untuk alarm notifikasi KampusTask");
            channel.enableVibration(true);
            channel.setVibrationPattern(new long[]{0, 500, 200, 500}); // getar dua kali
            // Suara default notifikasi — pendek, berhenti otomatis
            channel.setSound(
                android.provider.Settings.System.DEFAULT_NOTIFICATION_URI,
                new android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION)
                    .build()
            );
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
            }
        }

        Intent mainIntent = new Intent(context, MainActivity.class);
        mainIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context, notificationId, mainIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(message)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setDefaults(NotificationCompat.DEFAULT_ALL) // suara + getar bawaan, berhenti otomatis
                .setContentIntent(pendingIntent);

        if (notificationManager != null) {
            notificationManager.notify(notificationId, builder.build());
        }

        // Catatan: Suara sudah dihandle oleh NotificationChannel (berhenti otomatis).
        // Tidak perlu Ringtone.play() manual yang menyebabkan alarm loop tanpa bisa dihentikan.

        // --- 3. Jadwalkan Ulang jika Alarm Mingguan (Jadwal Kuliah) ---
        boolean isRecurring = intent.getBooleanExtra("isRecurring", false);
        if (isRecurring) {
            String hariName = intent.getStringExtra("hariName");
            String time = intent.getStringExtra("time");
            int offsetMin = intent.getIntExtra("offsetMin", 10);

            if (hariName != null && time != null) {
                // Hitung waktu alarm minggu depan (7 hari ke depan dari sekarang)
                Calendar nextWeek = AlarmHelper.getNextWeeklyOccurrence(hariName, time, offsetMin);
                if (nextWeek != null) {
                    Intent nextIntent = new Intent(context, NotificationReceiver.class);
                    nextIntent.putExtra("title", title);
                    nextIntent.putExtra("message", message);
                    nextIntent.putExtra("id", notificationId);
                    nextIntent.putExtra("isRecurring", true);
                    nextIntent.putExtra("hariName", hariName);
                    nextIntent.putExtra("time", time);
                    nextIntent.putExtra("offsetMin", offsetMin);

                    PendingIntent nextPending = PendingIntent.getBroadcast(
                            context, notificationId, nextIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                    );
                    AlarmHelper.scheduleExactAlarm(context, nextWeek, nextPending);
                }
            }
        }
    }
}