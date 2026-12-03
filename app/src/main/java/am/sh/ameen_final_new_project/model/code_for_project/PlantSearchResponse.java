package am.sh.ameen_final_new_project.model.code_for_project;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class PlantSearchResponse {
    @SerializedName("entities")
    public List<PlantEntity> entities;

    public static class PlantEntity {
        @SerializedName("matched_in")
        public String matchedIn;

        @SerializedName("matched_in_type")
        public String matchedInType;

        @SerializedName("access_token")
        public String accessToken;

        @SerializedName("match_position")
        public int matchPosition;

        @SerializedName("match_length")
        public int matchLength;

        @SerializedName("entity_name")
        public String entityName;
    }
}