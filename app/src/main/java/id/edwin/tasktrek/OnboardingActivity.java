package id.edwin.tasktrek;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager2.widget.ViewPager2;

public class OnboardingActivity extends AppCompatActivity {

    private ViewPager2 viewPager;
    private Button btnNext;
    private TextView btnSkip;
    private LinearLayout dotsContainer;
    private ImageView[] dots;
    private static final int TOTAL = 3;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_onboarding);

        viewPager = findViewById(R.id.viewPager);
        btnNext = findViewById(R.id.btnNext);
        btnSkip = findViewById(R.id.btnSkip);
        dotsContainer = findViewById(R.id.dotsContainer);

        viewPager.setAdapter(new OnboardingAdapter(this));

        setupDots(0);

        viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                setupDots(position);
                if (position == TOTAL - 1) {
                    btnNext.setText("Mulai Sekarang! 🚀");
                    btnSkip.setVisibility(View.GONE);
                } else {
                    btnNext.setText("Selanjutnya →");
                    btnSkip.setVisibility(View.VISIBLE);
                }
            }
        });

        LoginActivity.applyClayAnimation(btnNext);

        btnNext.setOnClickListener(v -> {
            int current = viewPager.getCurrentItem();
            if (current < TOTAL - 1) {
                viewPager.setCurrentItem(current + 1);
            } else {
                finishOnboarding();
            }
        });

        btnSkip.setOnClickListener(v -> finishOnboarding());
    }

    private void setupDots(int activeIndex) {
        dotsContainer.removeAllViews();
        dots = new ImageView[TOTAL];
        for (int i = 0; i < TOTAL; i++) {
            dots[i] = new ImageView(this);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    i == activeIndex ? 32 : 16, 16);
            params.setMargins(6, 0, 6, 0);
            dots[i].setLayoutParams(params);
            dots[i].setBackgroundColor(i == activeIndex ?
                    Color.parseColor("#7C5CBF") : Color.parseColor("#D1C5F0"));
            dotsContainer.addView(dots[i]);
        }
    }

    private void finishOnboarding() {
        SharedPreferences prefs = getSharedPreferences("tasktrek_prefs", MODE_PRIVATE);
        prefs.edit().putBoolean("onboarding_done", true).apply();
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }
}
