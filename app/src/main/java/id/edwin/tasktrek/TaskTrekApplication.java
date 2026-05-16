package id.edwin.tasktrek;

import android.app.Application;
import androidx.appcompat.app.AppCompatDelegate;

/**
 * Application class — paksa dark mode agar tema Deep Cosmic
 * selalu aktif terlepas dari pengaturan sistem HP.
 */
public class TaskTrekApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
    }
}
