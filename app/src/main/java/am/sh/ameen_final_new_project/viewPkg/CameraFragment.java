package am.sh.ameen_final_new_project.viewPkg;

import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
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

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

import am.sh.ameen_final_new_project.R;
import am.sh.ameen_final_new_project.model.code_for_project.LanguageHelper;
import am.sh.ameen_final_new_project.model.code_for_project.PlantIdResponse;
import am.sh.ameen_final_new_project.viewkmodel.PlantViewModel;

public class CameraFragment extends Fragment {

    private PlantViewModel plantViewModel;
    private ImageView ivPlantPhoto;
    private TextView tvPlantInfo;
    private ProgressBar progressBar;
    private Button btnCapture;
    private Button btnGallery;

    // Launches the device camera to capture a plant photo and sends it for identification
    private final ActivityResultLauncher<Void> takePhotoLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicturePreview(), bitmap -> {
                if (bitmap != null) {
                    ivPlantPhoto.setImageBitmap(bitmap);
                    File photoFile = saveBitmapToFile(bitmap);
                    if (photoFile != null) {
                        tvPlantInfo.setText(getString(R.string.analyzing_plant));
                        plantViewModel.identifyPlant(photoFile);
                    }
                }
            });

    // Opens the phone gallery so the user can pick an existing plant image for identification
    private final ActivityResultLauncher<String> pickGalleryLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    ivPlantPhoto.setImageURI(uri);
                    File photoFile = saveUriToFile(uri);
                    if (photoFile != null) {
                        tvPlantInfo.setText(getString(R.string.analyzing_plant));
                        plantViewModel.identifyPlant(photoFile);
                    }
                }
            });

    // Initializes the fragment layout, UI views, ViewModel, language toggle button, and click listeners
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_camera, container, false);

        ivPlantPhoto = view.findViewById(R.id.ivPlantPhoto);
        tvPlantInfo = view.findViewById(R.id.tvPlantInfo);
        progressBar = view.findViewById(R.id.progressBar);
        btnCapture = view.findViewById(R.id.btnCapture);
        btnGallery = view.findViewById(R.id.btnGallery);

        Spinner spinnerLanguage = view.findViewById(R.id.spinnerLanguage);

        // Populate the Spinner with English (index 0) and Arabic (index 1)
        String[] languages = {"English", "العربية"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_spinner_item,
                languages
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerLanguage.setAdapter(adapter);

        // Pre-select the active language so the spinner matches the current locale
        String currentLang = LanguageHelper.getLanguage(requireContext());
        spinnerLanguage.setSelection(currentLang.equals("ar") ? 1 : 0, false);

        spinnerLanguage.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String selectedLang = (position == 1) ? "ar" : "en";
                String activeLang = LanguageHelper.getLanguage(requireContext());

                // Only switch locale if the user actually chose a different language
                if (!selectedLang.equals(activeLang)) {
                    LanguageHelper.setLanguage(requireContext(), selectedLang);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        plantViewModel = new ViewModelProvider(this).get(PlantViewModel.class);

        btnCapture.setOnClickListener(v -> takePhotoLauncher.launch(null));
        btnGallery.setOnClickListener(v -> pickGalleryLauncher.launch("image/*"));

        observeViewModel();

        return view;
    }

    // Observes LiveData from PlantViewModel to display loading state, danger alerts, or localized plant info and care steps
    private void observeViewModel() {
        plantViewModel.getIsLoading().observe(getViewLifecycleOwner(), loading -> {
            progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
            btnCapture.setEnabled(!loading);
            btnGallery.setEnabled(!loading);
        });

        plantViewModel.getPlantResult().observe(getViewLifecycleOwner(), response -> {
            if (response != null
                    && response.classification != null
                    && response.classification.suggestions != null
                    && !response.classification.suggestions.isEmpty()) {

                PlantIdResponse.Result result = response;
                boolean isArabic = LanguageHelper.getLanguage(requireContext()).equals("ar");

                // 1. PLANT NAME & MATCH PERCENTAGE
                PlantIdResponse.PlantSuggestion topPlant = result.classification.suggestions.get(0);
                int confidence = (int) (topPlant.probability * 100);
                String plantName = (topPlant.details != null && topPlant.details.commonNames != null && !topPlant.details.commonNames.isEmpty())
                        ? topPlant.details.commonNames.get(0)
                        : topPlant.name;

                String plantHeader = getString(R.string.label_plant, plantName, confidence);

                // 2. CHECK IF PLANT IS DANGEROUS / TOXIC
                String rawToxicity = null;
                if (topPlant.details != null) {
                    if (topPlant.details.toxicity != null && !topPlant.details.toxicity.trim().isEmpty()) {
                        String tox = topPlant.details.toxicity.trim();
                        if (isActuallyToxic(tox)) {
                            rawToxicity = tox;
                        }
                    } else if (topPlant.details.description != null && topPlant.details.description.value != null) {
                        String desc = topPlant.details.description.value;
                        if (isActuallyToxic(desc)) {
                            rawToxicity = desc;
                        }
                    }
                }

                // IF DANGEROUS: Translate only the API toxicity paragraph and keep Arabic headers/newlines intact
                if (rawToxicity != null) {
                    String shortDangerInfo = shortenText(rawToxicity);
                    displayDangerMessage(plantHeader, shortDangerInfo, isArabic);
                    return;
                }

                // 3. SAFE PLANT: Short summary info about the plant
                String rawAbout = "";
                if (topPlant.details != null && topPlant.details.description != null && topPlant.details.description.value != null) {
                    rawAbout = shortenText(topPlant.details.description.value.trim());
                }

                // 4. HOW MANY TIMES TO WATER
                String wateringInfo;
                boolean wateringNeedsTranslation = false;
                if (topPlant.details != null && topPlant.details.bestWatering != null) {
                    wateringInfo = topPlant.details.bestWatering.trim();
                    wateringNeedsTranslation = true;
                } else if (topPlant.details != null && topPlant.details.watering != null) {
                    int level = topPlant.details.watering.max;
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

                // 5. WHERE TO PLACE IT (SUNLIGHT)
                String sunlightInfo;
                boolean sunlightNeedsTranslation = false;
                if (topPlant.details != null && topPlant.details.bestLightCondition != null) {
                    sunlightInfo = topPlant.details.bestLightCondition.trim();
                    sunlightNeedsTranslation = true;
                } else {
                    sunlightInfo = getString(R.string.sunlight_default);
                }

                // 6. HEALTH STATUS, PROBLEM & HOW TO FIX IT
                String healthSection;
                if (result.isHealthy != null && result.isHealthy.binary) {
                    healthSection = getString(R.string.health_healthy, (int) (result.isHealthy.probability * 100));
                } else if (result.disease != null && result.disease.suggestions != null && !result.disease.suggestions.isEmpty()) {
                    PlantIdResponse.DiseaseSuggestion topIssue = result.disease.suggestions.get(0);
                    int issueConfidence = (int) (topIssue.probability * 100);

                    String fixStep = getString(R.string.health_fix_default);
                    if (topIssue.details != null && topIssue.details.treatment != null) {
                        if (topIssue.details.treatment.biological != null && !topIssue.details.treatment.biological.isEmpty()) {
                            fixStep = topIssue.details.treatment.biological.get(0);
                        } else if (topIssue.details.treatment.prevention != null && !topIssue.details.treatment.prevention.isEmpty()) {
                            fixStep = topIssue.details.treatment.prevention.get(0);
                        } else if (topIssue.details.treatment.chemical != null && !topIssue.details.treatment.chemical.isEmpty()) {
                            fixStep = topIssue.details.treatment.chemical.get(0);
                        }
                    } else if (topIssue.details != null && topIssue.details.description != null) {
                        fixStep = topIssue.details.description;
                    }

                    healthSection = getString(R.string.health_problem, topIssue.name, issueConfidence, fixStep);
                } else {
                    healthSection = getString(R.string.health_unclear);
                }

                displaySafeMessage(
                        plantHeader,
                        rawAbout,
                        wateringInfo,
                        wateringNeedsTranslation,
                        sunlightInfo,
                        sunlightNeedsTranslation,
                        healthSection,
                        isArabic
                );
            }
        });

        plantViewModel.getErrorMessage().observe(getViewLifecycleOwner(), error -> {
            if (error != null) {
                tvPlantInfo.setText(getString(R.string.identify_error));
                Toast.makeText(getContext(), error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    // Translates only the API toxicity text (if Arabic is active) while preserving blank lines and Arabic headings
    private void displayDangerMessage(String plantHeader, String shortDangerInfo, boolean isArabic) {
        String initial = buildDangerText(plantHeader, shortDangerInfo);
        tvPlantInfo.setText(initial);

        if (!isArabic || containsArabic(shortDangerInfo)) return;

        Translator translator = createEnToArTranslator();
        translator.downloadModelIfNeeded(new DownloadConditions.Builder().build())
                .addOnSuccessListener(unused -> translator.translate(shortDangerInfo)
                        .addOnSuccessListener(translatedDanger -> {
                            if (isAdded()) {
                                tvPlantInfo.setText(buildDangerText(plantHeader, translatedDanger));
                            }
                            translator.close();
                        })
                        .addOnFailureListener(e -> translator.close()))
                .addOnFailureListener(e -> translator.close());
    }

    // Translates only the dynamic API paragraphs (about, watering, sunlight) so \n\n spacing is never stripped
    private void displaySafeMessage(
            String plantHeader,
            String aboutText,
            String wateringText,
            boolean translateWatering,
            String sunlightText,
            boolean translateSunlight,
            String healthSection,
            boolean isArabic) {

        tvPlantInfo.setText(buildSafeText(plantHeader, aboutText, wateringText, sunlightText, healthSection));

        if (!isArabic) return;

        Translator translator = createEnToArTranslator();
        translator.downloadModelIfNeeded(new DownloadConditions.Builder().build())
                .addOnSuccessListener(unused -> {
                    List<Task<String>> tasks = new ArrayList<>();
                    Task<String> aboutTask = (!aboutText.isEmpty() && !containsArabic(aboutText))
                            ? translator.translate(aboutText) : Tasks.forResult(aboutText);
                    Task<String> waterTask = (translateWatering && !containsArabic(wateringText))
                            ? translator.translate(wateringText) : Tasks.forResult(wateringText);
                    Task<String> lightTask = (translateSunlight && !containsArabic(sunlightText))
                            ? translator.translate(sunlightText) : Tasks.forResult(sunlightText);

                    tasks.add(aboutTask);
                    tasks.add(waterTask);
                    tasks.add(lightTask);

                    Tasks.whenAllComplete(tasks).addOnCompleteListener(all -> {
                        if (isAdded()) {
                            String finalAbout = aboutTask.isSuccessful() ? aboutTask.getResult() : aboutText;
                            String finalWater = waterTask.isSuccessful() ? waterTask.getResult() : wateringText;
                            String finalLight = lightTask.isSuccessful() ? lightTask.getResult() : sunlightText;
                            tvPlantInfo.setText(buildSafeText(plantHeader, finalAbout, finalWater, finalLight, healthSection));
                        }
                        translator.close();
                    });
                })
                .addOnFailureListener(e -> translator.close());
    }

    // Formats the danger alert with consistent blank lines between sections
    private String buildDangerText(String plantHeader, String dangerInfo) {
        return plantHeader + "\n\n" +
                getString(R.string.danger_header) + "\n" +
                dangerInfo + "\n\n" +
                getString(R.string.danger_what_to_do);
    }

    // Formats the safe plant care guide with consistent blank lines between sections
    private String buildSafeText(String plantHeader, String about, String watering, String sunlight, String health) {
        String aboutBlock = about.isEmpty()
                ? ""
                : getString(R.string.label_about) + "\n" + about + "\n\n";

        return plantHeader + "\n\n" +
                aboutBlock +
                getString(R.string.label_watering) + "\n" + watering + "\n\n" +
                getString(R.string.label_place) + "\n" + sunlight + "\n\n" +
                health;
    }

    // Creates an English-to-Arabic ML Kit translator instance
    private Translator createEnToArTranslator() {
        TranslatorOptions options = new TranslatorOptions.Builder()
                .setSourceLanguage(TranslateLanguage.ENGLISH)
                .setTargetLanguage(TranslateLanguage.ARABIC)
                .build();
        return Translation.getClient(options);
    }

    // Checks if a string already contains Arabic characters so we don't re-translate Arabic API responses
    private boolean containsArabic(String text) {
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

    // Trims descriptions to a consistent 2-sentence summary (max ~240 characters) for both toxic and safe plants
    private String shortenText(String text) {
        if (text == null || text.isEmpty()) return "";

        int firstPeriod = text.indexOf('.');
        if (firstPeriod > 0 && firstPeriod < 220) {
            int secondPeriod = text.indexOf('.', firstPeriod + 1);
            if (secondPeriod > 0 && secondPeriod < 260) {
                return text.substring(0, secondPeriod + 1).trim();
            }
            return text.substring(0, firstPeriod + 1).trim();
        }

        if (text.length() > 240) {
            return text.substring(0, 237).trim() + "...";
        }
        return text.trim();
    }

    // Compresses the captured camera Bitmap into a temporary JPEG file in cache so Retrofit can upload it
    private File saveBitmapToFile(Bitmap bitmap) {
        try {
            File file = new File(requireContext().getCacheDir(), "captured_plant.jpg");
            FileOutputStream out = new FileOutputStream(file);
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out);
            out.flush();
            out.close();
            return file;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    // Copies the selected gallery image from its content Uri into a temporary cache file for uploading
    private File saveUriToFile(Uri uri) {
        try {
            File file = new File(requireContext().getCacheDir(), "gallery_plant.jpg");
            InputStream inputStream = requireContext().getContentResolver().openInputStream(uri);
            OutputStream outputStream = new FileOutputStream(file);
            byte[] buffer = new byte[4096];
            int bytesRead;
            while ((bytesRead = inputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, bytesRead);
            }
            outputStream.close();
            inputStream.close();
            return file;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}