package com.example.majangrill;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;

/** The opening screen. Creates the database on first run, then opens the login screen. */
public class SplashActivity extends AppCompatActivity {

    private static final long SPLASH_DELAY_MS = 2200;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable openLogin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        // Touching the helper here forces onCreate of the database to run while
        // the logo is on screen instead of during the first login attempt.
        new DatabaseHelper(this).getReadableDatabase();

        openLogin = () -> {
            startActivity(new Intent(SplashActivity.this, LoginActivity.class));
            finish();
        };
        handler.postDelayed(openLogin, SPLASH_DELAY_MS);
    }

    /**
     * Without this the posted task still ran after the screen had gone, so
     * pressing Back during the splash closed it and then opened the login
     * screen a second later anyway.
     */
    @Override
    protected void onDestroy() {
        handler.removeCallbacks(openLogin);
        super.onDestroy();
    }
}
