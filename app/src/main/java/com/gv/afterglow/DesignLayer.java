package com.gv.afterglow;

import org.json.JSONObject;
import org.json.JSONException;
import java.util.UUID;

public final class DesignLayer {
    public String id = UUID.randomUUID().toString();
    public String type, text, font = "sans-serif", align = "center";
    public float x = .5f, y = .45f, size = .09f;
    public float rotation = 0;
    public boolean flipHorizontal = false, flipVertical = false, animateGradient = true;
    public String originalImage = "";
    public int dateScale=100;
    public int color = 0xffeeeeee;
    /** When enabled, text continuously sweeps between these two picked colors. */
    public boolean gradient = false;
    public int gradientStart = 0xffff5b48, gradientEnd = 0xff5b8dff;
    public DesignLayer(String type, String text) { this.type = type; this.text = text; }
    public JSONObject json() throws JSONException {
        return new JSONObject().put("id", id).put("type", type).put("text", text)
            .put("font", font).put("align", align).put("x", x).put("y", y)
            .put("dateScale",dateScale).put("size", size).put("color", color).put("gradient", gradient)
            .put("gradientStart", gradientStart).put("gradientEnd", gradientEnd)
            .put("rotation", rotation).put("flipHorizontal", flipHorizontal).put("flipVertical", flipVertical)
            .put("animateGradient", animateGradient).put("originalImage", originalImage);
    }
    public static DesignLayer from(JSONObject j) {
        DesignLayer l = new DesignLayer(j.optString("type", "text"), j.optString("text", ""));
        l.id = j.optString("id", l.id); l.font = j.optString("font", "sans-serif"); l.align = j.optString("align", "center");
        l.x = clamp((float)j.optDouble("x", .5), .08f, .92f); l.y = clamp((float)j.optDouble("y", .45), .08f, .92f);
        float maxSize=l.type.equals("image")?100f:.65f;
        l.dateScale=Math.max(50,Math.min(200,j.optInt("dateScale",100)));
        l.size = clamp((float)j.optDouble("size", .09), .01f, maxSize); l.color = j.optInt("color", 0xffeeeeee);
        l.gradient = j.optBoolean("gradient", false);
        l.gradientStart = j.optInt("gradientStart", 0xffff5b48);
        l.gradientEnd = j.optInt("gradientEnd", 0xff5b8dff);
        l.rotation = clamp((float)j.optDouble("rotation", 0), -180, 180);
        l.flipHorizontal = j.optBoolean("flipHorizontal", false);
        l.flipVertical = j.optBoolean("flipVertical", false);
        l.animateGradient = j.optBoolean("animateGradient", true);
        l.originalImage = j.optString("originalImage", "");
        return l;
    }
    public static float clamp(float n, float min, float max) { return Float.isNaN(n) ? min : Math.max(min, Math.min(max, n)); }
}
