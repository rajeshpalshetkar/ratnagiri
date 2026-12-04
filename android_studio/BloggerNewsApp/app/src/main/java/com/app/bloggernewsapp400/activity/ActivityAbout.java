package com.app.bloggernewsapp400.activity;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.app.bloggernewsapp400.BuildConfig;
import com.app.bloggernewsapp400.R;
import com.app.bloggernewsapp400.database.prefs.SharedPref;
import com.app.bloggernewsapp400.util.Tools;

public class ActivityAbout extends AppCompatActivity {

    private SharedPref sharedPref;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Tools.getTheme(this);
        setContentView(R.layout.activity_about);
        sharedPref = new SharedPref(this);
        Tools.setNavigation(this);
        Tools.setupAppBarLayout(this);
        Tools.setupToolbar(this, findViewById(R.id.toolbar), getString(R.string.title_settings_about), true);

        android.widget.TextView version = findViewById(R.id.txt_about_version);
        version.setText(getString(R.string.msg_about_version) + " " + BuildConfig.VERSION_NAME);

        findViewById(R.id.btn_about_website).setOnClickListener(v ->
                openUrl("https://www.prasiddhbharat.com"));
        findViewById(R.id.btn_about_email).setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:digitalmotions9@gmail.com"));
            intent.putExtra(Intent.EXTRA_SUBJECT, getString(R.string.app_name) + " - संपर्क");
            startActivity(Intent.createChooser(intent, getString(R.string.title_about_email)));
        });
        findViewById(R.id.btn_about_privacy).setOnClickListener(v ->
                openUrl(sharedPref.getPrivacyPolicyUrl()));
        findViewById(R.id.btn_about_terms).setOnClickListener(v ->
                openUrl(sharedPref.getTermsConditionsUrl()));
    }

    private void openUrl(String url) {
        if (url == null || url.trim().isEmpty()) return;
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception ignored) {
        }
    }
}
