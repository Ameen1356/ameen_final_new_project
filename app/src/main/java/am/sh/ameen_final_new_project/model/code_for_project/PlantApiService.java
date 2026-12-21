package am.sh.ameen_final_new_project.model.code_for_project;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface PlantApiService {

    //get the info of plants using the help of PlantApiService
    @POST("api/v3/identification")
    Call<PlantIdResponse> identifyAndCheckHealth(
            @Header("Api-Key") String apiKey,
            @Query("details") String details,
            @Query("language") String language,
            @Body PlantIdRequest requestBody
    );

    // search plants by name (supports English and Arabic queries)
    @GET("api/v3/kb/plants/name_search")
    Call<PlantSearchResponse> searchPlantsByName(
            @Header("Api-Key") String apiKey,
            @Query("q") String query,
            @Query("language") String language,
            @Query("limit") int limit
    );

    // fetch full care & toxicity details for the top matched plant
    @GET("api/v3/kb/plants/{access_token}")
    Call<PlantIdResponse.PlantSuggestion> getPlantDetailsByToken(
            @Header("Api-Key") String apiKey,
            @Path("access_token") String accessToken,
            @Query("details") String details,
            @Query("language") String language
    );
}