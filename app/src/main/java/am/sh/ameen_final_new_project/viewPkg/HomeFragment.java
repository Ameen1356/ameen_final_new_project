package am.sh.ameen_final_new_project.viewPkg;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.common.model.DownloadConditions;
import com.google.mlkit.nl.translate.TranslateLanguage;
import com.google.mlkit.nl.translate.Translation;
import com.google.mlkit.nl.translate.Translator;
import com.google.mlkit.nl.translate.TranslatorOptions;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;

import am.sh.ameen_final_new_project.R;
import am.sh.ameen_final_new_project.model.code_for_project.LanguageHelper;
import am.sh.ameen_final_new_project.model.code_for_project.PlantIdResponse;
import am.sh.ameen_final_new_project.model.code_for_project.SearchHistoryManager;
import am.sh.ameen_final_new_project.viewkmodel.PlantViewModel;

public class HomeFragment extends Fragment {

    private PlantViewModel plantViewModel;
    private EditText etSearchPlant;
    private Button btnSearchPlant;
    private ProgressBar searchProgressBar;
    private ImageView ivSearchedPlant;
    private TextView tvSearchResult;
    private String lastQuery = "";

    // Initializes the language spinner, search bar, photo view, ViewModel, and LiveData observers
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        Spinner spinnerLanguage = view.findViewById(R.id.spinnerHomeLanguage);
        etSearchPlant = view.findViewById(R.id.etSearchPlant);
        btnSearchPlant = view.findViewById(R.id.btnSearchPlant);
        searchProgressBar = view.findViewById(R.id.searchProgressBar);
        ivSearchedPlant = view.findViewById(R.id.ivSearchedPlant);
        tvSearchResult = view.findViewById(R.id.tvSearchResult);

        setupLanguageSpinner(spinnerLanguage);

        plantViewModel = new ViewModelProvider(this).get(PlantViewModel.class);

        btnSearchPlant.setOnClickListener(v -> triggerSearch());

        // Trigger search when the user taps Search/Enter on the keyboard
        etSearchPlant.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                triggerSearch();
                return true;
            }
            return false;
        });

        observeViewModel();

        return view;
    }

    // Configures the English/Arabic Spinner and switches app locale without reload loops
    private void setupLanguageSpinner(Spinner spinnerLanguage) {
        String[] languages = {"English", "العربية"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_spinner_item,
                languages
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerLanguage.setAdapter(adapter);

        String currentLang = LanguageHelper.getLanguage(requireContext());
        spinnerLanguage.setSelection(currentLang.equals("ar") ? 1 : 0, false);

        spinnerLanguage.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String selectedLang = (position == 1) ? "ar" : "en";
                String activeLang = LanguageHelper.getLanguage(requireContext());

                if (!selectedLang.equals(activeLang)) {
                    LanguageHelper.setLanguage(requireContext(), selectedLang);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    // Validates the input text, hides the keyboard, resets the image view, and queries PlantViewModel
    // Validates the input text, hides the keyboard, resets the image view, and queries PlantViewModel
    private void triggerSearch() {
        String query = etSearchPlant.getText().toString().trim();
        if (query.isEmpty()) {
            etSearchPlant.setError(getString(R.string.search_plant_hint));
            return;
        }

        hideKeyboard();
        ivSearchedPlant.setVisibility(View.GONE);

        if (query.length() < 2) {
            tvSearchResult.setText(getString(R.string.plant_not_found));
            return;
        }

        lastQuery = query;
        tvSearchResult.setText(getString(R.string.searching_plant));
        plantViewModel.searchPlant(query);
        SearchHistoryManager.addSearch(requireContext(), query);
    }

    // Hides the soft keyboard after submitting a plant search
    private void hideKeyboard() {
        if (getActivity() != null && etSearchPlant != null) {
            InputMethodManager imm = (InputMethodManager) getActivity().getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.hideSoftInputFromWindow(etSearchPlant.getWindowToken(), 0);
            }
        }
    }

    // Observes LiveData from PlantViewModel to load the plant photo, Arabic name, toxicity warning, and full care guide
    private void observeViewModel() {
        plantViewModel.getIsLoading().observe(getViewLifecycleOwner(), loading -> {
            searchProgressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
            btnSearchPlant.setEnabled(!loading);
        });

        plantViewModel.getSearchedPlant().observe(getViewLifecycleOwner(), plant -> {
            if (plant == null) return;

            boolean isArabic = LanguageHelper.getLanguage(requireContext()).equals("ar");

            // 1. LOAD PLANT PHOTO (Check Plant.id image fields first, otherwise fall back to Wikipedia photo)
            String directImageUrl = null;
            if (plant.details != null) {
                if (plant.details.image != null && plant.details.image.value != null && !plant.details.image.value.isEmpty()) {
                    directImageUrl = plant.details.image.value;
                } else if (plant.details.images != null && !plant.details.images.isEmpty() && plant.details.images.get(0).value != null) {
                    directImageUrl = plant.details.images.get(0).value;
                }
            }
            loadPlantPhotoWithFallback(directImageUrl, plant.name);

            // 2. RESOLVE DISPLAY NAME & SCIENTIFIC NAME
            String scientificName = plant.name != null ? plant.name.trim() : "";
            String apiCommonName = (plant.details != null && plant.details.commonNames != null && !plant.details.commonNames.isEmpty())
                    ? plant.details.commonNames.get(0)
                    : scientificName;

            String displayName = (isArabic && containsArabic(lastQuery)) ? lastQuery : apiCommonName;

            // 3. CHECK IF PLANT IS DANGEROUS / TOXIC
            String rawToxicity = null;
            if (plant.details != null) {
                if (plant.details.toxicity != null && !plant.details.toxicity.trim().isEmpty()) {
                    String tox = plant.details.toxicity.trim();
                    if (isActuallyToxic(tox)) {
                        rawToxicity = tox;
                    }
                } else if (plant.details.description != null && plant.details.description.value != null) {
                    String desc = plant.details.description.value;
                    if (isActuallyToxic(desc)) {
                        rawToxicity = desc;
                    }
                }
            }

            if (rawToxicity != null) {
                displayDangerMessage(displayName, rawToxicity, isArabic);
                return;
            }

            // 4. FULL DETAILED DESCRIPTION (Not truncated like CameraFragment!)
            String fullAbout = "";
            if (plant.details != null && plant.details.description != null && plant.details.description.value != null) {
                fullAbout = plant.details.description.value.trim();
            }

            // 5. PLANT FAMILY & GENUS
            String familyInfo = "";
            if (plant.details != null && plant.details.taxonomy != null && plant.details.taxonomy.family != null) {
                familyInfo = plant.details.taxonomy.family.trim();
                if (plant.details.taxonomy.genus != null && !plant.details.taxonomy.genus.isEmpty()) {
                    familyInfo += " (" + plant.details.taxonomy.genus.trim() + ")";
                }
            }

            // 6. WATERING INFO
            String wateringInfo;
            boolean wateringNeedsTranslation = false;
            if (plant.details != null && plant.details.bestWatering != null && !plant.details.bestWatering.trim().isEmpty()) {
                wateringInfo = plant.details.bestWatering.trim();
                wateringNeedsTranslation = true;
            } else if (plant.details != null && plant.details.watering != null) {
                int level = plant.details.watering.max;
                if (level == 1) {
                    wateringInfo = getString(R.string.water_low);
                } else if (level == 3) {
                    wateringInfo = getString(R.string.water_high);
                } else {
                    wateringInfo = getString(R.string.water_medium);
                }
            } else {
                wateringInfo = getString(R.string.water_medium);
            }

            // 7. SUNLIGHT / PLACEMENT INFO
            String sunlightInfo;
            boolean sunlightNeedsTranslation = false;
            if (plant.details != null && plant.details.bestLightCondition != null && !plant.details.bestLightCondition.trim().isEmpty()) {
                sunlightInfo = plant.details.bestLightCondition.trim();
                sunlightNeedsTranslation = true;
            } else {
                sunlightInfo = getString(R.string.sunlight_default);
            }

            // 8. BEST SOIL TYPE
            String soilInfo = (plant.details != null && plant.details.bestSoilType != null)
                    ? plant.details.bestSoilType.trim()
                    : "";

            // 9. PROPAGATION METHODS
            String propagationInfo = (plant.details != null && plant.details.propagationMethods != null && !plant.details.propagationMethods.isEmpty())
                    ? TextUtils.join(", ", plant.details.propagationMethods)
                    : "";

            // 10. EDIBLE PARTS
            String edibleInfo = (plant.details != null && plant.details.edibleParts != null && !plant.details.edibleParts.isEmpty())
                    ? TextUtils.join(", ", plant.details.edibleParts)
                    : "";

            displayDetailedSafeMessage(
                    displayName,
                    scientificName,
                    fullAbout,
                    familyInfo,
                    wateringInfo,
                    wateringNeedsTranslation,
                    sunlightInfo,
                    sunlightNeedsTranslation,
                    soilInfo,
                    propagationInfo,
                    edibleInfo,
                    isArabic
            );
        });

        plantViewModel.getErrorMessage().observe(getViewLifecycleOwner(), error -> {
            if (error != null) {
                ivSearchedPlant.setVisibility(View.GONE);
                if ("NOT_FOUND".equals(error)) {
                    tvSearchResult.setText(getString(R.string.plant_not_found));
                } else {
                    tvSearchResult.setText(error);
                    Toast.makeText(getContext(), error, Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    // Loads the plant image from Plant.id URL, or automatically fetches a photo from Wikipedia if Plant.id has none
    private void loadPlantPhotoWithFallback(@Nullable String directUrl, @Nullable String scientificName) {
        Executors.newSingleThreadExecutor().execute(() -> {
            Bitmap bitmap = null;

            // Attempt 1: Try direct Plant.id image URL if present
            if (directUrl != null && !directUrl.isEmpty()) {
                bitmap = downloadBitmap(directUrl);
            }

            // Attempt 2: Fetch image URL from Wikipedia REST summary API using the plant's scientific name
            if (bitmap == null && scientificName != null && !scientificName.isEmpty()) {
                try {
                    String encodedTitle = URLEncoder.encode(scientificName.replace(" ", "_"), "UTF-8");
                    URL wikiUrl = new URL("https://en.wikipedia.org/api/rest_v1/page/summary/" + encodedTitle);
                    HttpURLConnection conn = (HttpURLConnection) wikiUrl.openConnection();
                    conn.setRequestProperty("User-Agent", "PlantCareAssistantAndroid/1.0");
                    conn.setConnectTimeout(5000);
                    conn.setReadTimeout(5000);

                    if (conn.getResponseCode() == 200) {
                        BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                        StringBuilder jsonBuilder = new StringBuilder();
                        String line;
                        while ((line = reader.readLine()) != null) {
                            jsonBuilder.append(line);
                        }
                        reader.close();

                        JSONObject json = new JSONObject(jsonBuilder.toString());
                        String thumbUrl = null;
                        if (json.has("originalimage")) {
                            thumbUrl = json.getJSONObject("originalimage").optString("source", null);
                        } else if (json.has("thumbnail")) {
                            thumbUrl = json.getJSONObject("thumbnail").optString("source", null);
                        }

                        if (thumbUrl != null) {
                            bitmap = downloadBitmap(thumbUrl);
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }

            Bitmap finalBitmap = bitmap;
            new Handler(Looper.getMainLooper()).post(() -> {
                if (isAdded() && finalBitmap != null) {
                    ivSearchedPlant.setImageBitmap(finalBitmap);
                    ivSearchedPlant.setVisibility(View.VISIBLE);
                } else if (isAdded()) {
                    ivSearchedPlant.setVisibility(View.GONE);
                }
            });
        });
    }

    // Downloads and decodes a Bitmap from an HTTP/HTTPS URL
    @Nullable
    private Bitmap downloadBitmap(String urlString) {
        try {
            URL url = new URL(urlString);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestProperty("User-Agent", "PlantCareAssistantAndroid/1.0");
            connection.setDoInput(true);
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(5000);
            connection.connect();
            InputStream input = connection.getInputStream();
            Bitmap bmp = BitmapFactory.decodeStream(input);
            input.close();
            return bmp;
        } catch (Exception e) {
             Toast.makeText(getContext(),R.string.loading_error+e.getMessage(),Toast.LENGTH_SHORT).show();
             return null;
        }
    }

    // Translates the plant name and full toxicity info into Arabic when Arabic mode is active
    private void displayDangerMessage(String rawName, String dangerInfo, boolean isArabic) {
        tvSearchResult.setText(buildDangerText(rawName, dangerInfo));

        if (!isArabic) return;

        Translator translator = createEnToArTranslator();
        translator.downloadModelIfNeeded(new DownloadConditions.Builder().build())
                .addOnSuccessListener(unused -> {
                    Task<String> nameTask = !containsArabic(rawName)
                            ? translator.translate(rawName) : Tasks.forResult(rawName);
                    Task<String> dangerTask = !containsArabic(dangerInfo)
                            ? translator.translate(dangerInfo) : Tasks.forResult(dangerInfo);

                    Tasks.whenAllComplete(nameTask, dangerTask).addOnCompleteListener(all -> {
                        if (isAdded()) {
                            String finalName = nameTask.isSuccessful() ? nameTask.getResult() : rawName;
                            String finalDanger = dangerTask.isSuccessful() ? dangerTask.getResult() : dangerInfo;
                            tvSearchResult.setText(buildDangerText(finalName, finalDanger));
                        }
                        translator.close();
                    });
                })
                .addOnFailureListener(e -> translator.close());
    }

    // Translates the plant name and every detailed API section individually so blank lines stay intact
    private void displayDetailedSafeMessage(
            String rawName,
            String scientificName,
            String aboutText,
            String familyText,
            String wateringText,
            boolean translateWatering,
            String sunlightText,
            boolean translateSunlight,
            String soilText,
            String propagationText,
            String edibleText,
            boolean isArabic) {

        tvSearchResult.setText(buildDetailedSafeText(
                rawName, scientificName, aboutText, familyText, wateringText, sunlightText, soilText, propagationText, edibleText));

        if (!isArabic) return;

        Translator translator = createEnToArTranslator();
        translator.downloadModelIfNeeded(new DownloadConditions.Builder().build())
                .addOnSuccessListener(unused -> {
                    List<Task<String>> tasks = new ArrayList<>();
                    Task<String> nameTask = translateIfNeeded(translator, rawName, true);
                    Task<String> aboutTask = translateIfNeeded(translator, aboutText, true);
                    Task<String> waterTask = translateIfNeeded(translator, wateringText, translateWatering);
                    Task<String> lightTask = translateIfNeeded(translator, sunlightText, translateSunlight);
                    Task<String> soilTask = translateIfNeeded(translator, soilText, true);
                    Task<String> propTask = translateIfNeeded(translator, propagationText, true);
                    Task<String> edibleTask = translateIfNeeded(translator, edibleText, true);

                    tasks.add(nameTask);
                    tasks.add(aboutTask);
                    tasks.add(waterTask);
                    tasks.add(lightTask);
                    tasks.add(soilTask);
                    tasks.add(propTask);
                    tasks.add(edibleTask);

                    Tasks.whenAllComplete(tasks).addOnCompleteListener(all -> {
                        if (isAdded()) {
                            tvSearchResult.setText(buildDetailedSafeText(
                                    getTaskValue(nameTask, rawName),
                                    scientificName,
                                    getTaskValue(aboutTask, aboutText),
                                    familyText,
                                    getTaskValue(waterTask, wateringText),
                                    getTaskValue(lightTask, sunlightText),
                                    getTaskValue(soilTask, soilText),
                                    getTaskValue(propTask, propagationText),
                                    getTaskValue(edibleTask, edibleText)
                            ));
                        }
                        translator.close();
                    });
                })
                .addOnFailureListener(e -> translator.close());
    }

    // Helper that queues an ML Kit translation task only if the text is non-empty and not already Arabic
    private Task<String> translateIfNeeded(Translator translator, String text, boolean shouldTranslate) {
        if (shouldTranslate && text != null && !text.isEmpty() && !containsArabic(text)) {
            return translator.translate(text);
        }
        return Tasks.forResult(text != null ? text : "");
    }

    // Safely extracts the translated string or falls back to the original text on failure
    private String getTaskValue(Task<String> task, String fallback) {
        return (task.isSuccessful() && task.getResult() != null) ? task.getResult() : fallback;
    }

    // Formats the danger alert with consistent blank lines between sections
    private String buildDangerText(String plantName, String dangerInfo) {
        String plantHeader = getString(R.string.search_label_plant, plantName);
        return plantHeader + "\n\n" +
                getString(R.string.danger_header) + "\n" +
                dangerInfo + "\n\n" +
                getString(R.string.danger_what_to_do);
    }

    // Formats the comprehensive encyclopedia plant guide with consistent blank lines between every section
    private String buildDetailedSafeText(
            String plantName,
            String scientificName,
            String about,
            String family,
            String watering,
            String sunlight,
            String soil,
            String propagation,
            String edible) {

        StringBuilder sb = new StringBuilder();
        sb.append(getString(R.string.search_label_plant, plantName)).append("\n\n");

        if (!scientificName.isEmpty() && !scientificName.equalsIgnoreCase(plantName)) {
            sb.append(getString(R.string.label_scientific_name)).append(" ").append(scientificName).append("\n\n");
        }

        if (!about.isEmpty()) {
            sb.append(getString(R.string.label_about)).append("\n").append(about).append("\n\n");
        }

        if (!family.isEmpty()) {
            sb.append(getString(R.string.label_family)).append(" ").append(family).append("\n\n");
        }

        sb.append(getString(R.string.label_watering)).append("\n").append(watering).append("\n\n");
        sb.append(getString(R.string.label_place)).append("\n").append(sunlight);

        if (!soil.isEmpty()) {
            sb.append("\n\n").append(getString(R.string.label_soil)).append("\n").append(soil);
        }

        if (!propagation.isEmpty()) {
            sb.append("\n\n").append(getString(R.string.label_propagation)).append(" ").append(propagation);
        }

        if (!edible.isEmpty()) {
            sb.append("\n\n").append(getString(R.string.label_edible)).append(" ").append(edible);
        }

        return sb.toString();
    }

    // Creates an English-to-Arabic ML Kit translator instance
    private Translator createEnToArTranslator() {
        TranslatorOptions options = new TranslatorOptions.Builder()
                .setSourceLanguage(TranslateLanguage.ENGLISH)
                .setTargetLanguage(TranslateLanguage.ARABIC)
                .build();
        return Translation.getClient(options);
    }

    // Checks if a string already contains Arabic characters
    private boolean containsArabic(String text) {
        if (text == null) return false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c >= 0x0600 && c <= 0x06FF) {
                return true;
            }
        }
        return false;
    }

    // Returns true only if the text describes actual toxicity and does not say "not toxic" or "safe"
    private boolean isActuallyToxic(String text) {
        if (text == null || text.trim().isEmpty()) return false;
        String lower = text.toLowerCase();

        if (lower.contains("not toxic")
                || lower.contains("non-toxic")
                || lower.contains("non toxic")
                || lower.contains("not poisonous")
                || lower.contains("non-poisonous")
                || lower.contains("harmless")
                || text.contains("غير سام")
                || text.contains("غير سامة")
                || text.contains("ليست سامة")
                || text.contains("ليس سام")) {
            return false;
        }

        return lower.contains("toxic")
                || lower.contains("poison")
                || lower.contains("venomous")
                || text.contains("سام")
                || text.contains("سامة");
    }
}