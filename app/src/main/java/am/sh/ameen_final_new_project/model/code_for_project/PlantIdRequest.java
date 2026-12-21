package am.sh.ameen_final_new_project.model.code_for_project;
import java.util.Collections;
import java.util.List;

public class PlantIdRequest {
    public List<String> images;
    public String health = "all";

    public PlantIdRequest(String base64Image) {
        //makes a read only list that
        //only contains one single item
        //it's a shortcut instead of writing new array
        //and use add
        this.images = Collections.singletonList(base64Image);
    }
}