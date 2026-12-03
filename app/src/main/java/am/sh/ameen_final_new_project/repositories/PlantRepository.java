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
    public void searchPlantByName(String plantNameQuery, OnSearchResultCallback callback) {
        String lang = getCurrentLanguage();

        apiService.searchPlantsByName(API_KEY, plantNameQuery, lang, 1)
                .enqueue(new Callback<PlantSearchResponse>() {
                    @Override
                    public void onResponse(Call<PlantSearchResponse> call, Response<PlantSearchResponse> response) {
                        if (response.isSuccessful()
                                && response.body() != null
                                && response.body().entities != null
                                && !response.body().entities.isEmpty()) {

                            String accessToken = response.body().entities.get(0).accessToken;
                            fetchDetailsForToken(accessToken, lang, callback);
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