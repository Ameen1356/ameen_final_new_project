package am.sh.ameen_final_new_project.model.code_for_project;

import org.json.JSONException;
import org.json.JSONObject;

public class PlantReminder {
    public int id;
    public String plantName;
    public int hour;
    public int minute;
    public int repeatDays;

    public PlantReminder(int id, String plantName, int hour, int minute, int repeatDays) {
        this.id = id;
        this.plantName = plantName;
        this.hour = hour;
        this.minute = minute;
        this.repeatDays = repeatDays;
    }

    //takes all the property from plant reminder
    //and puts it in a JSON file
    public JSONObject toJson() throws JSONException {
        JSONObject obj = new JSONObject();
        obj.put("id", id);
        obj.put("plantName", plantName);
        obj.put("hour", hour);
        obj.put("minute", minute);
        obj.put("repeatDays", repeatDays);
        return obj;
    }

    //takes all the property from a JSON file
    //and returns it to plant reminder
    public static PlantReminder fromJson(JSONObject obj) throws JSONException {
        return new PlantReminder(
                obj.getInt("id"),
                obj.getString("plantName"),
                obj.getInt("hour"),
                obj.getInt("minute"),
                obj.getInt("repeatDays")
        );
    }
}