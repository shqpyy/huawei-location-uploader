package com.shqpyy.locationuploader;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.preference.EditTextPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;

public class SettingsActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.settings_container, new SettingsFragment())
                .commit();
    }

    public static class SettingsFragment extends PreferenceFragmentCompat {
        @Override
        public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
            setPreferencesFromResource(R.xml.root_preferences, rootKey);

            EditTextPreference intervalPref = findPreference("upload_interval_minutes");
            EditTextPreference quietStartPref = findPreference("quiet_start_hour");
            EditTextPreference quietEndPref = findPreference("quiet_end_hour");
            EditTextPreference serverPref = findPreference("server_url");

            Preference.OnPreferenceChangeListener summaryProvider = (pref, value) -> {
                pref.setSummary(String.valueOf(value));
                return true;
            };

            if (intervalPref != null) {
                intervalPref.setOnPreferenceChangeListener(summaryProvider);
                intervalPref.setSummary(intervalPref.getText());
            }
            if (quietStartPref != null) {
                quietStartPref.setOnPreferenceChangeListener(summaryProvider);
                quietStartPref.setSummary(quietStartPref.getText());
            }
            if (quietEndPref != null) {
                quietEndPref.setOnPreferenceChangeListener(summaryProvider);
                quietEndPref.setSummary(quietEndPref.getText());
            }
            if (serverPref != null) {
                serverPref.setOnPreferenceChangeListener((pref, value) -> {
                    pref.setSummary(String.valueOf(value));
                    return true;
                });
                serverPref.setSummary(serverPref.getText());
            }
        }
    }
}
