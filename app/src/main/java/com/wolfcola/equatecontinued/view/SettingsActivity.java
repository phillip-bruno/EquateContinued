package com.wolfcola.equatecontinued.view;


import static com.wolfcola.equatecontinued.ResourceArrayParser.getUnitTypeKeyArray;
import static com.wolfcola.equatecontinued.ResourceArrayParser.getUnitTypeNameArray;

import android.os.Bundle;

import androidx.core.view.WindowCompat;
import androidx.preference.MultiSelectListPreference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceScreen;

import androidx.appcompat.app.AppCompatActivity;

import com.wolfcola.equatecontinued.R;
import com.wolfcola.equatecontinued.databinding.ActivitySettingsBinding;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Settings screen using AndroidX Preference.
 */
public class SettingsActivity extends AppCompatActivity {
    public final static String UNIT_TYPE_PREF_KEY = "unit_type_prefs";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Enable edge-to-edge display -- must be called before setContentView
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);

        super.onCreate(savedInstanceState);
        ActivitySettingsBinding binding = ActivitySettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewUtils.padForSystemBars(binding.getRoot());
        binding.settingsToolbar.setNavigationOnClickListener(v -> finish());

        //after a rotation the fragment manager restores the fragment, and an open
        //dialog keeps a reference to it, so don't replace it
        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.settings_container, new PrefsFragment()).commit();
        }
    }

    public static class PrefsFragment extends PreferenceFragmentCompat {
        @Override
        public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
            setPreferencesFromResource(R.xml.preferences, rootKey);

            setUpUnitTypePrefs();
        }

        /**
         * Helper Class to setup the default Unit Type preference list in code
         */
        private void setUpUnitTypePrefs() {
            PreferenceScreen screen = getPreferenceScreen();
            MultiSelectListPreference listPref = new MultiSelectListPreference(requireContext());
            listPref.setOrder(0);
            listPref.setDialogTitle(R.string.unit_select_title);
            listPref.setKey(UNIT_TYPE_PREF_KEY);
            listPref.setSummary(R.string.unit_select_summary);
            listPref.setTitle(R.string.unit_select_title);
            listPref.setEntries(getUnitTypeNameArray(getResources()));

            String[] keyArray = getUnitTypeKeyArray(getResources());
            listPref.setEntryValues(keyArray);

            final Set<String> result = new HashSet<>();
            Collections.addAll(result, keyArray);

            listPref.setDefaultValue(result);

            screen.addPreference(listPref);
        }
    }
}
