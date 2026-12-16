package am.sh.ameen_final_new_project.model.code_for_project;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.List;

public class SearchHistoryManager {

    private static final String PREFS_NAME = "PlantCarePrefs";
    private static final String KEY_SEARCH_HISTORY = "recent_plant_searches";
    private static final int MAX_HISTORY_SIZE = 10;

    public static void addSearch(Context context, String query) {
        if (query == null) return;
        String trimmed = query.trim();
        if (trimmed.isEmpty()) return;

        List<String> history = getHistory(context);

        // Remove if already exists (case-insensitive) so it moves to the top without duplicates
        for (int i = 0; i < history.size(); i++) {
            if (history.get(i).equalsIgnoreCase(trimmed)) {
                history.remove(i);
                break;
            }
        }

        // Insert newest search at index 0
        history.add(0, trimmed);

        // Trim list to the last 10 items
        while (history.size() > MAX_HISTORY_SIZE) {
            history.remove(history.size() - 1);
        }

        saveHistory(context, history);
    }

    public static List<String> getHistory(Context context) {
        List<String> history = new ArrayList<>();
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String jsonStr = prefs.getString(KEY_SEARCH_HISTORY, "[]");
        try {
            JSONArray array = new JSONArray(jsonStr);
            for (int i = 0; i < array.length(); i++) {
                history.add(array.getString(i));
            }
        } catch (JSONException e) {
            e.printStackTrace();
        }
        return history;
    }

    public static void clearHistory(Context context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_SEARCH_HISTORY)
                .apply();
    }

    private static void saveHistory(Context context, List<String> history) {
        JSONArray array = new JSONArray();
        for (String item : history) {
            array.put(item);
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_SEARCH_HISTORY, array.toString())
                .apply();
    }
}