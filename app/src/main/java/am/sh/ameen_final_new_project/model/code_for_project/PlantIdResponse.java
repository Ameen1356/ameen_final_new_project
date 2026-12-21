package am.sh.ameen_final_new_project.model.code_for_project;

import com.google.gson.annotations.SerializedName;
import java.util.List;

/**
 * Root data model (DTO) representing the complete JSON response returned by the Plant.id API
 * when identifying plants or checking plant health. Gson parses raw JSON into these nested classes.
 */
public class PlantIdResponse {

    @SerializedName("result")
    public Result result;

    //the main analysis outcomes: classification (identification),
    //health status, and disease detection.
    public static class Result {
        @SerializedName("classification")
        public Classification classification;

        @SerializedName("is_healthy")
        public IsHealthy isHealthy;

        @SerializedName("disease")
        public Disease disease;
    }

    // try to find the plant (suggestion of multiple plants)
    public static class Classification {
        @SerializedName("suggestions")
        public List<PlantSuggestion> suggestions;
    }

   //the most similar plant from the suggestions
    public static class PlantSuggestion {
        @SerializedName("name")
        public String name;

        @SerializedName("probability")
        public double probability;

        @SerializedName("details")
        public PlantDetails details;
    }

     //The encyclopedia(موسوعة) / dictionary of care guides, taxonomy, watering,
     //soil, and toxicity details for a plant.
    public static class PlantDetails {
        @SerializedName("common_names")
        public List<String> commonNames;

        @SerializedName("description")
        public Description description;

        @SerializedName("watering")
        public Watering watering;

        @SerializedName("best_watering")
        public String bestWatering;

        @SerializedName("best_light_condition")
        public String bestLightCondition;

        @SerializedName("best_soil_type")
        public String bestSoilType;

        @SerializedName("toxicity")
        public String toxicity;

        @SerializedName("edible_parts")
        public List<String> edibleParts;

        @SerializedName("propagation_methods")
        public List<String> propagationMethods;

        @SerializedName("taxonomy")
        public Taxonomy taxonomy;

        @SerializedName("image")
        public ImageInfo image;

        @SerializedName("images")
        public List<ImageInfo> images;

        //Holds image URL(webpage) information.
        public static class ImageInfo {
            @SerializedName("value")
            public String value;
        }

       //Holds scientific family for toxic plants and genus classification
        public static class Taxonomy {
            @SerializedName("family")
            public String family;

            @SerializedName("genus")
            public String genus;
        }
    }

   //the description of the plant
    public static class Description {
        @SerializedName("value")
        public String value;
    }


     //Holds watering frequency parameters (min and max).
    public static class Watering {
        @SerializedName("max")
        public int max;

        @SerializedName("min")
        public int min;
    }


     //Indicates whether the plant is healthy (binary boolean and confidence probability).

    public static class IsHealthy {
        @SerializedName("binary")
        public boolean binary;

        @SerializedName("probability")
        public double probability;
    }

    // try to find the plant disease (suggestion of multiple plant diseases)
    public static class Disease {
        @SerializedName("suggestions")
        public List<DiseaseSuggestion> suggestions;
    }

    //the most similar plant disease from the suggestions of diseases
    public static class DiseaseSuggestion {
        @SerializedName("name")
        public String name;

        @SerializedName("probability")
        public double probability;

        @SerializedName("details")
        public DiseaseDetails details;
    }


     //Holds description and treatment information for a plant disease.

    public static class DiseaseDetails {
        @SerializedName("description")
        public String description;

        @SerializedName("treatment")
        public Treatment treatment;
    }


     //Holds biological, chemical, and preventative treatment steps for plant diseases.
    public static class Treatment {
        @SerializedName("biological")
        public List<String> biological;

        @SerializedName("chemical")
        public List<String> chemical;

        @SerializedName("prevention")
        public List<String> prevention;
    }
}
