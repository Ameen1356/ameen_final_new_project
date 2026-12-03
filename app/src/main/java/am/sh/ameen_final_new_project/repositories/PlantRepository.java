package am.sh.ameen_final_new_project.repositories;

import android.util.Base64;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

import java.io.File;
import java.io.FileInputStream;

import am.sh.ameen_final_new_project.model.code_for_project.PlantApiService;
import am.sh.ameen_final_new_project.model.code_for_project.PlantIdRequest;
import am.sh.ameen_final_new_project.model.code_for_project.PlantIdResponse;
import am.sh.ameen_final_new_project.model.code_for_project.PlantSearchResponse;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class PlantRepository {
    private static final String BASE_URL = "https://plant.id/";
    private static final String API_KEY = "tuKz0ZxeA3pvQF5SA0yMDNS0bIvZcb3w77ISKNifFpG8mQgHY3";
    private final PlantApiService apiService;

    public PlantRepository() {
        //Retrofit is an open-source library for Android and Java (created by Square)
        // that makes it easy for your app to communicate with web servers and APIs over the internet.
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build();
        apiService = retrofit.create(PlantApiService.class);
    }

    public void identifyPlantImage(File imageFile, OnResultCallback callback) {
        String base64Image = encodeFileToBase64(imageFile);
        if (base64Image == null) {
            callback.onError("Failed to process image file.");
            return;
        }

        PlantIdRequest request = new PlantIdRequest(base64Image);
        String details = "common_names,watering,best_watering,best_light_condition,description,toxicity,image,taxonomy";
        String lang = getCurrentLanguage();

        apiService.identifyAndCheckHealth(API_KEY, details, lang, request).enqueue(new Callback<PlantIdResponse>() {
            @Override
            public void onResponse(Call<PlantIdResponse> call, Response<PlantIdResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().result != null) {
                    callback.onSuccess(response.body().result);
                } else {
                    callback.onError("Could not analyze plant. Code: " + response.code());
                }
            }

            @Override
            public void onFailure(Call<PlantIdResponse> call, Throwable t) {
                callback.onError(t.getMessage());
            }
        });
    }

    // Reads the active app language set by LanguageHelper ("ar" or "en")
    private String getCurrentLanguage() {
        LocaleListCompat locales = AppCompatDelegate.getApplicationLocales();
        if (!locales.isEmpty() && locales.get(0) != null) {
            String tag = locales.get(0).getLanguage();
            if ("ar".equals(tag)) {
                return "ar";
            }
        }
        return "en";
    }

    private String encodeFileToBase64(File file) {
        try {
            FileInputStream fis = new FileInputStream(file);
            byte[] bytes = new byte[(int) file.length()];
            fis.read(bytes);
            fis.close();
            return Base64.encodeToString(bytes, Base64.NO_WRAP);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public interface OnResultCallback {
        void onSuccess(PlantIdResponse.Result result);
        void onError(String message);
    }
    // Searches for a plant by English or Arabic name, then fetches its full care & toxicity details
    // Searches for a plant by English or Arabic name, verifies it is a real match, then fetches full details
    public void searchPlantByName(String plantNameQuery, OnSearchResultCallback callback) {
        String cleanQuery = plantNameQuery.trim();
        if (cleanQuery.length() < 2) {
            callback.onNotFound();
            return;
        }

        String lang = getCurrentLanguage();

        apiService.searchPlantsByName(API_KEY, cleanQuery, lang, 5)
                .enqueue(new Callback<PlantSearchResponse>() {
                    @Override
                    public void onResponse(Call<PlantSearchResponse> call, Response<PlantSearchResponse> response) {
                        if (response.isSuccessful()
                                && response.body() != null
                                && response.body().entities != null
                                && !response.body().entities.isEmpty()) {

                            PlantSearchResponse.PlantEntity bestMatch = findStrictMatch(cleanQuery, response.body().entities);

                            if (bestMatch != null) {
                                fetchDetailsForToken(bestMatch.accessToken, lang, callback);
                            } else {
                                callback.onNotFound();
                            }
                        } else if (response.code() == 429) {
                            callback.onError("API limit reached (Code 429). Check your Plant.id credits.");
                        } else {
                            callback.onNotFound();
                        }
                    }

                    @Override
                    public void onFailure(Call<PlantSearchResponse> call, Throwable t) {
                        callback.onError(t.getMessage());
                    }
                });
    }

    // Ensures the matched plant name actually matches the user's search (not just a random substring inside another word)
    private PlantSearchResponse.PlantEntity findStrictMatch(String query, java.util.List<PlantSearchResponse.PlantEntity> entities) {
        String lowerQuery = query.toLowerCase().trim();

        // Pass 1: Look for an exact match on entity_name or matched_in (e.g., "Rose", "Aloe Vera", "صبار")
        for (PlantSearchResponse.PlantEntity entity : entities) {
            String entityName = entity.entityName != null ? entity.entityName.toLowerCase().trim() : "";
            String matchedIn = entity.matchedIn != null ? entity.matchedIn.toLowerCase().trim() : "";

            if (entityName.equals(lowerQuery) || matchedIn.equals(lowerQuery)) {
                return entity;
            }
        }

        // Pass 2: Allow whole-word or prefix match only if query is at least 3 characters (so "moon" won't match unrelated words, and "lav" matches "Lavender")
        if (lowerQuery.length() >= 3) {
            for (PlantSearchResponse.PlantEntity entity : entities) {
                String entityName = entity.entityName != null ? entity.entityName.toLowerCase().trim() : "";
                String matchedIn = entity.matchedIn != null ? entity.matchedIn.toLowerCase().trim() : "";

                // Check if the query starts the plant name or appears as its own separate word
                if (entityName.startsWith(lowerQuery)
                        || matchedIn.startsWith(lowerQuery)
                        || entityName.matches(".*\\b" + java.util.regex.Pattern.quote(lowerQuery) + "\\b.*")
                        || matchedIn.matches(".*\\b" + java.util.regex.Pattern.quote(lowerQuery) + "\\b.*")) {
                    return entity;
                }
            }
        }

        return null;
    }

    // Fetches the full PlantSuggestion details using the access_token returned by name_search
    // Fetches full encyclopedia details, care guides, taxonomy, and images for the searched plant
    private void fetchDetailsForToken(String accessToken, String lang, OnSearchResultCallback callback) {
        String details = "common_names,watering,best_watering,best_light_condition,best_soil_type,description,toxicity,edible_parts,propagation_methods,taxonomy,image,images";

        apiService.getPlantDetailsByToken(API_KEY, accessToken, details, lang)
                .enqueue(new Callback<PlantIdResponse.PlantSuggestion>() {
                    @Override
                    public void onResponse(Call<PlantIdResponse.PlantSuggestion> call, Response<PlantIdResponse.PlantSuggestion> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            callback.onSuccess(response.body());
                        } else {
                            callback.onError("Could not load plant details. Code: " + response.code());
                        }
                    }

                    @Override
                    public void onFailure(Call<PlantIdResponse.PlantSuggestion> call, Throwable t) {
                        callback.onError(t.getMessage());
                    }
                });
    }

    public interface OnSearchResultCallback {
        void onSuccess(PlantIdResponse.PlantSuggestion plant);
        void onNotFound();
        void onError(String message);
    }
}