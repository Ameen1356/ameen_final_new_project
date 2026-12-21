package am.sh.ameen_final_new_project.model.code_for_project;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

/**
 * Helper class to manage app-wide language settings (switching between English and Arabic)
 * and persisting user selections using SharedPreferences.
 */
public class LanguageHelper {

    // Name of the local SharedPreferences file storing app settings
    private static final String PREFS_NAME = "app_settings";
    
    // Key used to store and retrieve the selected language code ("en" or "ar")
    private static final String KEY_LANG = "selected_language";

    /**
     * Saves the chosen language code ("en" or "ar") to SharedPreferences
     * and immediately applies the new locale app-wide using AppCompatDelegate.
     */
    public static void setLanguage(Context context, String langCode) {
        // Initialize SharedPreferences to write the language setting persistently
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString(KEY_LANG, langCode).apply();

        //LocaleListCompat is basically a list of locales
        // Convert language code tag into a LocaleListCompat and update application locales
        LocaleListCompat appLocale = LocaleListCompat.forLanguageTags(langCode);
        AppCompatDelegate.setApplicationLocales(appLocale);
    }

    /**
     * Retrieves the currently saved language code from SharedPreferences.
     * Defaults to "en" (English) if no language has been explicitly selected yet.
     */
    public static String getLanguage(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getString(KEY_LANG, "en");
    }
}
