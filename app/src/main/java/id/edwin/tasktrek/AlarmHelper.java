package id.edwin.tasktrek;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.widget.Toast;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class AlarmHelper {

    /**
     * Menjadwalkan alarm SEKALI untuk tugas berdasarkan tanggal penuh.
     *
     * @param context   Context aplikasi
     * @param dateTime  Tanggal & waktu deadline (format: "dd-MM-yyyy HH:mm")
     * @param offsetMin Menit pengingat sebelum deadline (mis: 60 = 1 jam sebelum)
     * @param title     Judul notifikasi
     * @param message   Isi pesan notifikasi
     * @param notifId   ID unik notifikasi
     */
    public static void setTaskAlarm(Context context, String dateTime, int offsetMin,
                                    String title, String message, int notifId) {
        Intent intent = buildIntent(context, title, message, notifId,
                false, null, null, 0);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context, notifId, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        // Support both dd/MM/yyyy dan dd-MM-yyyy format
        String[] formats = {"dd/MM/yyyy HH:mm", "dd-MM-yyyy HH:mm", "dd/MM/yyyy", "dd-MM-yyyy"};
        Date date = null;
        for (String fmt : formats) {
            try {
                date = new SimpleDateFormat(fmt, Locale.getDefault()).parse(dateTime);
                if (date != null) break;
            } catch (ParseException ignored) {}
        }

        if (date == null) {
            Toast.makeText(context, "Format deadline tidak dikenali: " + dateTime, Toast.LENGTH_SHORT).show();
            return;
        }

        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date);
        calendar.add(Calendar.MINUTE, -offsetMin);

        if (calendar.after(Calendar.getInstance())) {
            scheduleExactAlarm(context, calendar, pendingIntent);
        }
    }


    /**
     * Menjadwalkan alarm BERULANG MINGGUAN untuk jadwal kuliah.
     * Setelah alarm berbunyi, NotificationReceiver akan otomatis menjadwalkannya ulang
     * untuk minggu berikutnya.
     *
     * @param context   Context aplikasi
     * @param hariName  Nama hari (mis: "Senin", "Selasa", ... , "Sabtu")
     * @param time      Waktu mulai kelas format "HH:mm"
     * @param offsetMin Menit pengingat sebelum kelas (mis: 10, 20, atau 30)
     * @param title     Judul notifikasi
     * @param message   Isi pesan notifikasi
     * @param notifId   ID unik notifikasi
     */
    public static void setWeeklyScheduleAlarm(Context context, String hariName, String time,
                                              int offsetMin, String title, String message, int notifId) {
        Intent intent = buildIntent(context, title, message, notifId,
                true, hariName, time, offsetMin);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context, notifId, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        Calendar calendar = getNextWeeklyOccurrence(hariName, time, offsetMin);
        if (calendar != null && calendar.after(Calendar.getInstance())) {
            scheduleExactAlarm(context, calendar, pendingIntent);
        }
    }

    /**
     * Menghitung waktu berikutnya alarm harus berbunyi berdasarkan nama hari dan jam.
     * Dipanggil juga dari NotificationReceiver untuk penjadwalan ulang.
     */
    public static Calendar getNextWeeklyOccurrence(String hariName, String time, int offsetMin) {
        int targetDayOfWeek = getDayOfWeekFromName(hariName);
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", Locale.getDefault());
        try {
            Date parsedTime = sdf.parse(time);
            if (parsedTime == null) return null;

            Calendar timeCal = Calendar.getInstance();
            timeCal.setTime(parsedTime);

            // Buat kalender dengan jam kelas yang sudah dikurangi offset
            Calendar alarmCal = Calendar.getInstance();
            alarmCal.set(Calendar.HOUR_OF_DAY, timeCal.get(Calendar.HOUR_OF_DAY));
            alarmCal.set(Calendar.MINUTE, timeCal.get(Calendar.MINUTE));
            alarmCal.set(Calendar.SECOND, 0);
            alarmCal.set(Calendar.MILLISECOND, 0);
            alarmCal.add(Calendar.MINUTE, -offsetMin);

            // Hitung berapa hari lagi ke hari target
            int currentDay = alarmCal.get(Calendar.DAY_OF_WEEK);
            int daysUntilTarget = (targetDayOfWeek - currentDay + 7) % 7;

            // Jika hari ini adalah hari target tapi waktunya sudah lewat, jadwalkan minggu depan
            if (daysUntilTarget == 0 && !alarmCal.after(Calendar.getInstance())) {
                daysUntilTarget = 7;
            }

            alarmCal.add(Calendar.DAY_OF_MONTH, daysUntilTarget);
            return alarmCal;

        } catch (ParseException e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Mapping nama hari Indonesia ke konstanta Calendar.DAY_OF_WEEK.
     */
    public static int getDayOfWeekFromName(String hariName) {
        switch (hariName) {
            case "Senin":  return Calendar.MONDAY;
            case "Selasa": return Calendar.TUESDAY;
            case "Rabu":   return Calendar.WEDNESDAY;
            case "Kamis":  return Calendar.THURSDAY;
            case "Jumat":  return Calendar.FRIDAY;
            case "Sabtu":  return Calendar.SATURDAY;
            default:       return Calendar.MONDAY;
        }
    }

    /**
     * Helper: Membangun Intent dengan semua data yang dibutuhkan NotificationReceiver,
     * termasuk info untuk penjadwalan ulang alarm mingguan.
     */
    private static Intent buildIntent(Context context, String title, String message, int notifId,
                                      boolean isRecurring, String hariName, String time, int offsetMin) {
        Intent intent = new Intent(context, NotificationReceiver.class);
        intent.putExtra("title", title);
        intent.putExtra("message", message);
        intent.putExtra("id", notifId);
        intent.putExtra("isRecurring", isRecurring);
        if (isRecurring) {
            intent.putExtra("hariName", hariName);
            intent.putExtra("time", time);
            intent.putExtra("offsetMin", offsetMin);
        }
        return intent;
    }

    /**
     * Helper: Jadwalkan alarm secara eksak, kompatibel dengan semua versi Android.
     */
    static void scheduleExactAlarm(Context context, Calendar calendar, PendingIntent pendingIntent) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
            } else {
                // Fallback jika izin exact alarm tidak diberikan user
                alarmManager.set(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
            }
        } else {
            alarmManager.setExact(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
        }
    }
}